package es.acompanha.feature.activities

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.acompanha.core.common.UserRole
import es.acompanha.core.scheduler.ReminderScheduler
import es.acompanha.domain.model.Event
import es.acompanha.domain.model.HistoryAction
import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.MedicationSchedule
import es.acompanha.domain.model.RecurrenceType
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.OccurrenceSourceType
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.usecase.DeleteEventUseCase
import es.acompanha.domain.usecase.DeleteMedicationUseCase
import es.acompanha.domain.usecase.EnsureLocalUserUseCase
import es.acompanha.domain.usecase.ObserveEventsUseCase
import es.acompanha.domain.usecase.ObserveMedicationsUseCase
import es.acompanha.domain.usecase.ObserveTodayOccurrencesUseCase
import es.acompanha.domain.usecase.ConfirmOccurrenceUseCase
import es.acompanha.domain.usecase.ObserveSelfManagementPermissionsUseCase
import es.acompanha.domain.usecase.UpsertEventUseCase
import es.acompanha.domain.usecase.UpsertMedicationUseCase
import es.acompanha.domain.repository.HistoryRepository
import es.acompanha.domain.usecase.ObserveUsersUseCase
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class MedicationEditor(
    val id: String? = null,
    val name: String = "",
    val description: String = "",
    val instructions: String = "",
    val startDate: String = LocalDate.now().toString(),
    val endDate: String = "",
    val times: String = "09:00",
    val weekDaysMask: Int = 127,
)

data class MedicationItem(val medication: Medication, val schedules: List<MedicationSchedule>)

data class MedicationUiState(
    val items: List<MedicationItem> = emptyList(),
    val loaded: Boolean = false,
    val todayOccurrences: List<Occurrence> = emptyList(),
    val canSelfManage: Boolean = false,
    val editor: MedicationEditor? = null,
    val error: String? = null,
    val saving: Boolean = false,
)

@HiltViewModel
class MedicationViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ensureLocalUser: EnsureLocalUserUseCase,
    private val observeMedications: ObserveMedicationsUseCase,
    private val observePermissions: ObserveSelfManagementPermissionsUseCase,
    private val upsertMedication: UpsertMedicationUseCase,
    private val deleteMedication: DeleteMedicationUseCase,
    private val observeTodayOccurrences: ObserveTodayOccurrencesUseCase,
    private val confirmOccurrence: ConfirmOccurrenceUseCase,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {
    private val editable = savedStateHandle.get<Boolean>("editable") ?: false
    private val _uiState = MutableStateFlow(MedicationUiState())
    val uiState: StateFlow<MedicationUiState> = _uiState.asStateFlow()
    private var ownerId: String? = null
    private var actorId: String? = null

    init {
        viewModelScope.launch {
            ownerId = ensureLocalUser(UserRole.ELDER, "Usuario").id
            actorId = ensureLocalUser(
                if (editable) UserRole.FAMILY else UserRole.ELDER,
                if (editable) "Familiar" else "Usuario",
            ).id
            launch {
                observeMedications(ownerId!!).collect { medications ->
                    val items = medications.map { medication ->
                        MedicationItem(medication, upsertMedication.schedules(medication.id))
                    }
                    _uiState.value = _uiState.value.copy(items = items, loaded = true)
                }
            }
            launch {
                val today = LocalDate.now()
                val zone = ZoneId.systemDefault()
                observeTodayOccurrences(
                    ownerId!!,
                    today.atStartOfDay(zone).toInstant().toEpochMilli(),
                    today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
                ).collect { occurrences ->
                    _uiState.value = _uiState.value.copy(todayOccurrences = occurrences)
                }
            }
            launch {
                observePermissions(ownerId!!).collect { permissions ->
                    _uiState.value = _uiState.value.copy(canSelfManage = permissions.medications)
                }
            }
        }
    }

    fun create() { _uiState.value = _uiState.value.copy(editor = MedicationEditor(), error = null) }

    fun edit(item: MedicationItem) {
        val times = item.schedules.joinToString(", ") {
            LocalTime.of(it.timeMinutesFromMidnight / 60, it.timeMinutesFromMidnight % 60).toString().take(5)
        }
        _uiState.value = _uiState.value.copy(
            editor = MedicationEditor(
                id = item.medication.id,
                name = item.medication.name,
                description = item.medication.description.orEmpty(),
                instructions = item.medication.instructions.orEmpty(),
                startDate = LocalDate.ofEpochDay(item.medication.startDateEpochDay).toString(),
                endDate = item.medication.endDateEpochDay?.let(LocalDate::ofEpochDay)?.toString().orEmpty(),
                times = times.ifBlank { "09:00" },
                weekDaysMask = item.schedules.firstOrNull()?.weekDaysMask ?: 0,
            ),
            error = null,
        )
    }

    fun change(editor: MedicationEditor) { _uiState.value = _uiState.value.copy(editor = editor, error = null) }
    fun dismiss() { _uiState.value = _uiState.value.copy(editor = null, error = null) }

    fun save() {
        val editor = _uiState.value.editor ?: return
        val name = editor.name.trim()
        val start = runCatching { LocalDate.parse(editor.startDate) }.getOrNull()
        val end = editor.endDate.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val times = editor.times.split(',').map { runCatching { LocalTime.parse(it.trim()) }.getOrNull() }
        when {
            name.isBlank() -> return fail("Escribe el nombre del medicamento.")
            start == null || (editor.endDate.isNotBlank() && end == null) -> return fail("Revisa las fechas con formato AAAA-MM-DD.")
            end != null && end.isBefore(start) -> return fail("La fecha final debe ser posterior al inicio.")
            times.isEmpty() || times.any { it == null } -> return fail("Escribe las horas con formato HH:MM, separadas por comas.")
            editor.weekDaysMask == 0 -> return fail("Selecciona al menos un día de administración.")
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(saving = true, error = null)
            try {
                val existingItem = editor.id?.let { id -> _uiState.value.items.firstOrNull { it.medication.id == id } }
                val id = editor.id ?: UUID.randomUUID().toString()
                val now = System.currentTimeMillis()
                val medication = Medication(
                    id = id,
                    ownerUserId = ownerId ?: error("El perfil local aún no está listo"),
                    groupId = existingItem?.medication?.groupId,
                    name = name,
                    description = editor.description.trim().ifBlank { null },
                    instructions = editor.instructions.trim().ifBlank { null },
                    startDateEpochDay = start!!.toEpochDay(),
                    endDateEpochDay = end?.toEpochDay(),
                    isActive = true,
                    createdAtEpochMillis = existingItem?.medication?.createdAtEpochMillis ?: now,
                    updatedAtEpochMillis = now,
                    version = (existingItem?.medication?.version ?: 0) + 1,
                )
                val schedules = times.filterNotNull().distinct().map { time ->
                    val minute = time.hour * 60 + time.minute
                    MedicationSchedule("$id-$minute", id, minute, editor.weekDaysMask, true)
                }
                if (editor.id != null) reminderScheduler.cancelForSource(id)
                upsertMedication(medication, schedules, actorId)
                reminderScheduler.refreshAll()
                _uiState.value = _uiState.value.copy(editor = null, saving = false)
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    saving = false,
                    error = error.message ?: "No se pudo guardar el medicamento.",
                )
            }
        }
    }

    fun confirmDose(occurrence: Occurrence) {
        viewModelScope.launch {
            if (confirmOccurrence(occurrence.id, actorId)) {
                _uiState.value = _uiState.value.copy(error = null)
            } else {
                _uiState.value = _uiState.value.copy(error = "Esta toma ya no está pendiente.")
            }
        }
    }

    fun delete(item: MedicationItem) {
        viewModelScope.launch {
            try {
                reminderScheduler.cancelForSource(item.medication.id)
                deleteMedication(item.medication.id, actorId)
                reminderScheduler.refreshAll()
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(error = error.message ?: "No se pudo eliminar.")
            }
        }
    }

    private fun fail(message: String) { _uiState.value = _uiState.value.copy(error = message) }
}

data class EventEditor(
    val id: String? = null,
    val title: String = "",
    val description: String = "",
    val date: String = LocalDate.now().plusDays(1).toString(),
    val time: String = "10:00",
    val recurrence: RecurrenceType = RecurrenceType.ONCE,
    val weekDaysMask: Int = 0,
    val advanceNoticeMinutes: String = "30",
)

data class CalendarUiState(
    val events: List<Event> = emptyList(),
    val loaded: Boolean = false,
    val canSelfManage: Boolean = false,
    val editor: EventEditor? = null,
    val error: String? = null,
    val saving: Boolean = false,
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ensureLocalUser: EnsureLocalUserUseCase,
    private val observeEvents: ObserveEventsUseCase,
    private val observePermissions: ObserveSelfManagementPermissionsUseCase,
    private val upsertEvent: UpsertEventUseCase,
    private val deleteEvent: DeleteEventUseCase,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {
    private val editable = savedStateHandle.get<Boolean>("editable") ?: false
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()
    private var ownerId: String? = null
    private var actorId: String? = null

    init {
        viewModelScope.launch {
            ownerId = ensureLocalUser(UserRole.ELDER, "Usuario").id
            actorId = ensureLocalUser(
                if (editable) UserRole.FAMILY else UserRole.ELDER,
                if (editable) "Familiar" else "Usuario",
            ).id
            launch {
                observeEvents(ownerId!!).collect { events ->
                    _uiState.value = _uiState.value.copy(events = events.sortedBy { it.startAtEpochMillis }, loaded = true)
                }
            }
            launch {
                observePermissions(ownerId!!).collect { permissions ->
                    _uiState.value = _uiState.value.copy(canSelfManage = permissions.calendar)
                }
            }
        }
    }

    fun create() { _uiState.value = _uiState.value.copy(editor = EventEditor(), error = null) }

    fun edit(event: Event) {
        val dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(event.startAtEpochMillis), ZoneId.systemDefault())
        _uiState.value = _uiState.value.copy(
            editor = EventEditor(
                id = event.id,
                title = event.title,
                description = event.description.orEmpty(),
                date = dateTime.toLocalDate().toString(),
                time = dateTime.toLocalTime().toString().take(5),
                recurrence = event.recurrence,
                weekDaysMask = event.weekDaysMask,
                advanceNoticeMinutes = event.advanceNoticeMinutes?.toString() ?: "0",
            ),
            error = null,
        )
    }

    fun change(editor: EventEditor) { _uiState.value = _uiState.value.copy(editor = editor, error = null) }
    fun dismiss() { _uiState.value = _uiState.value.copy(editor = null, error = null) }

    fun save() {
        val editor = _uiState.value.editor ?: return
        val title = editor.title.trim()
        val start = runCatching {
            LocalDateTime.of(LocalDate.parse(editor.date), LocalTime.parse(editor.time))
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrNull()
        val advance = editor.advanceNoticeMinutes.toIntOrNull()
        when {
            title.isBlank() -> return fail("Escribe el nombre del evento.")
            start == null || start <= System.currentTimeMillis() -> return fail("Elige una fecha y hora futuras válidas.")
            advance == null || advance !in 0..10080 -> return fail("El aviso anticipado debe estar entre 0 y 10080 minutos.")
            editor.recurrence == RecurrenceType.WEEKDAYS && editor.weekDaysMask == 0 -> return fail("Selecciona al menos un día.")
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(saving = true, error = null)
            try {
                val existing = editor.id?.let { id -> _uiState.value.events.firstOrNull { it.id == id } }
                val now = System.currentTimeMillis()
                val event = Event(
                    id = editor.id ?: UUID.randomUUID().toString(),
                    ownerUserId = ownerId ?: error("El perfil local aún no está listo"),
                    groupId = existing?.groupId,
                    title = title,
                    description = editor.description.trim().ifBlank { null },
                    startAtEpochMillis = start!!,
                    endAtEpochMillis = null,
                    recurrence = editor.recurrence,
                    weekDaysMask = editor.weekDaysMask,
                    advanceNoticeMinutes = advance,
                    isActive = true,
                    createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
                    updatedAtEpochMillis = now,
                    version = (existing?.version ?: 0) + 1,
                )
                if (editor.id != null) reminderScheduler.cancelForSource(event.id)
                upsertEvent(event, actorId)
                reminderScheduler.refreshAll()
                _uiState.value = _uiState.value.copy(editor = null, saving = false)
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(saving = false, error = error.message ?: "No se pudo guardar el evento.")
            }
        }
    }

    fun delete(event: Event) {
        viewModelScope.launch {
            try {
                reminderScheduler.cancelForSource(event.id)
                deleteEvent(event.id, actorId)
                reminderScheduler.refreshAll()
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(error = error.message ?: "No se pudo eliminar el evento.")
            }
        }
    }

    private fun fail(message: String) { _uiState.value = _uiState.value.copy(error = message) }
}

data class HistoryEntryUi(
    val entry: ReminderHistoryEntry,
    val actorName: String,
)

data class HistoryUiState(val entries: List<HistoryEntryUi> = emptyList())

@HiltViewModel
class HistoryViewModel @Inject constructor(
    repository: HistoryRepository,
    observeUsers: ObserveUsersUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.observeHistory(), observeUsers()) { entries, users ->
                entries.map { entry ->
                    val actorName = users.firstOrNull { it.id == entry.actorUserId }?.displayName
                    HistoryEntryUi(entry, actorName ?: entry.actorUserId ?: "Sistema")
                }
            }.collect { _uiState.value = HistoryUiState(it) }
        }
    }
}

fun HistoryAction.displayLabel(): String = when (this) {
    HistoryAction.SCHEDULED -> "Programado"
    HistoryAction.NOTIFIED -> "Aviso emitido"
    HistoryAction.CONFIRMED -> "Confirmado"
    HistoryAction.SNOOZED -> "Pospuesto"
    HistoryAction.MISSED -> "No confirmado"
    HistoryAction.MODIFIED_BY_FAMILY -> "Modificado por familiar"
    HistoryAction.CREATED -> "Creado"
    HistoryAction.UPDATED -> "Actualizado"
    HistoryAction.DELETED -> "Eliminado"
}