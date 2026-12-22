package es.acompanha.feature.reminders

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.acompanha.core.common.UserRole
import es.acompanha.core.scheduler.ReminderScheduler
import es.acompanha.domain.model.RecurrenceType
import es.acompanha.domain.model.Reminder
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.usecase.ObserveSelfManagementPermissionsUseCase
import es.acompanha.domain.usecase.ObserveUpcomingOccurrencesUseCase
import es.acompanha.domain.usecase.SetOccurrenceNotificationUseCase
import es.acompanha.domain.scheduler.OccurrenceGenerator
import es.acompanha.domain.usecase.DeleteReminderUseCase
import es.acompanha.domain.usecase.EnsureLocalUserUseCase
import es.acompanha.domain.usecase.ObserveRemindersUseCase
import es.acompanha.domain.usecase.UpsertReminderUseCase
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ReminderEditorState(
    val id: String? = null,
    val title: String = "",
    val description: String = "",
    val date: String = LocalDate.now().plusDays(1).toString(),
    val time: String = "09:00",
    val recurrence: RecurrenceType = RecurrenceType.ONCE,
    val weekDaysMask: Int = OccurrenceGenerator.DEFAULT_WEEKDAYS_MASK,
)

data class ReminderUiState(
    val reminders: List<Reminder> = emptyList(),
    val occurrences: List<Occurrence> = emptyList(),
    val loaded: Boolean = false,
    val canSelfManage: Boolean = false,
    val editor: ReminderEditorState? = null,
    val error: String? = null,
    val isSaving: Boolean = false,
)

@HiltViewModel
class ReminderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ensureLocalUser: EnsureLocalUserUseCase,
    private val observeReminders: ObserveRemindersUseCase,
    private val observePermissions: ObserveSelfManagementPermissionsUseCase,
    private val observeUpcoming: ObserveUpcomingOccurrencesUseCase,
    private val setOccurrenceNotification: SetOccurrenceNotificationUseCase,
    private val upsertReminder: UpsertReminderUseCase,
    private val deleteReminder: DeleteReminderUseCase,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReminderUiState())
    val uiState: StateFlow<ReminderUiState> = _uiState.asStateFlow()

    private var ownerUserId: String? = null
    private var actorUserId: String? = null

    private val familyMode = savedStateHandle.get<Boolean>("familyMode") ?: false

    init {
        viewModelScope.launch {
            ownerUserId = ensureLocalUser(UserRole.ELDER, "Usuario").id
            actorUserId = ensureLocalUser(
                if (familyMode) UserRole.FAMILY else UserRole.ELDER,
                if (familyMode) "Familiar" else "Usuario",
            ).id
            launch {
                observeReminders(ownerUserId!!).collect { reminders ->
                    _uiState.value = _uiState.value.copy(reminders = reminders, loaded = true)
                }
            }
            launch {
                observeUpcoming(ownerUserId!!, System.currentTimeMillis()).collect { occurrences ->
                    _uiState.value = _uiState.value.copy(occurrences = occurrences)
                }
            }
            launch {
                observePermissions(ownerUserId!!).collect { permissions ->
                    _uiState.value = _uiState.value.copy(canSelfManage = permissions.reminders)
                }
            }
        }
    }

    fun createReminder() {
        _uiState.value = _uiState.value.copy(editor = ReminderEditorState(), error = null)
    }

    fun editReminder(reminder: Reminder) {
        val localDateTime = LocalDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(reminder.scheduledAtEpochMillis),
            ZoneId.systemDefault(),
        )
        _uiState.value = _uiState.value.copy(
            editor = ReminderEditorState(
                id = reminder.id,
                title = reminder.title,
                description = reminder.description.orEmpty(),
                date = localDateTime.toLocalDate().toString(),
                time = localDateTime.toLocalTime().withSecond(0).withNano(0).toString().take(5),
                recurrence = reminder.recurrence,
                weekDaysMask = reminder.weekDaysMask,
            ),
            error = null,
        )
    }

    fun updateEditor(editor: ReminderEditorState) {
        _uiState.value = _uiState.value.copy(editor = editor, error = null)
    }

    fun setAlarm(occurrence: Occurrence, enabled: Boolean) {
        viewModelScope.launch { setOccurrenceNotification(occurrence.id, enabled) }
    }

    fun dismissEditor() {
        _uiState.value = _uiState.value.copy(editor = null, error = null)
    }

    fun saveReminder() {
        val editor = _uiState.value.editor ?: return
        val title = editor.title.trim()
        if (title.isEmpty()) {
            _uiState.value = _uiState.value.copy(error = "Escribe un nombre para el recordatorio.")
            return
        }
        val scheduledAt = runCatching {
            LocalDateTime.of(LocalDate.parse(editor.date), LocalTime.parse(editor.time))
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
        if (scheduledAt == null) {
            _uiState.value = _uiState.value.copy(error = "Revisa la fecha (AAAA-MM-DD) y la hora (HH:MM).")
            return
        }
        if (scheduledAt <= System.currentTimeMillis()) {
            _uiState.value = _uiState.value.copy(error = "Elige una fecha y hora futuras.")
            return
        }
        if (editor.recurrence == RecurrenceType.WEEKDAYS && editor.weekDaysMask == 0) {
            _uiState.value = _uiState.value.copy(error = "Selecciona al menos un día de la semana.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, error = null)
            try {
                val existing = editor.id?.let { id ->
                    _uiState.value.reminders.firstOrNull { it.id == id }
                }
                if (existing != null) reminderScheduler.cancelForSource(existing.id)
                val now = System.currentTimeMillis()
                val reminder = Reminder(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    ownerUserId = ownerUserId ?: error("El usuario local aún no está listo"),
                    groupId = existing?.groupId,
                    title = title,
                    description = editor.description.trim().ifEmpty { null },
                    scheduledAtEpochMillis = scheduledAt,
                    recurrence = editor.recurrence,
                    weekDaysMask = editor.weekDaysMask,
                    soundKey = existing?.soundKey,
                    isActive = true,
                    createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
                    updatedAtEpochMillis = now,
                    version = (existing?.version ?: 0) + 1,
                )
                upsertReminder(reminder, actorUserId)
                reminderScheduler.schedulePendingFromNow()
                _uiState.value = _uiState.value.copy(editor = null, isSaving = false)
            } catch (error: Exception) {
                runCatching { reminderScheduler.schedulePendingFromNow() }
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = error.message ?: "No se pudo guardar el recordatorio.",
                )
            }
        }
    }

    fun removeReminder(reminder: Reminder) {
        viewModelScope.launch {
            try {
                reminderScheduler.cancelForSource(reminder.id)
                deleteReminder(reminder.id, actorUserId)
                reminderScheduler.schedulePendingFromNow()
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = error.message ?: "No se pudo eliminar el recordatorio.",
                )
                runCatching { reminderScheduler.schedulePendingFromNow() }
            }
        }
    }
}