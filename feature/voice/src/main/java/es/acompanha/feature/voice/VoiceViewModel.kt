package es.acompanha.feature.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.acompanha.core.common.UserRole
import es.acompanha.core.voice.VoiceRecognizer
import es.acompanha.core.voice.VoiceSpeaker
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceSourceType
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.usecase.ConfirmOccurrenceUseCase
import es.acompanha.domain.usecase.EnsureLocalUserUseCase
import es.acompanha.domain.usecase.ObserveNextOccurrenceUseCase
import es.acompanha.domain.usecase.ObserveTodayOccurrencesUseCase
import es.acompanha.domain.usecase.SnoozeOccurrenceUseCase
import es.acompanha.domain.usecase.UpsertEventUseCase
import es.acompanha.domain.usecase.UpsertMedicationUseCase
import es.acompanha.domain.voice.VoiceCommand
import es.acompanha.domain.voice.VoiceCommandParser
import es.acompanha.domain.model.Event
import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.MedicationSchedule
import es.acompanha.domain.model.RecurrenceType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

data class VoiceUiState(
    val listening: Boolean = false,
    val transcript: String = "",
    val response: String = "Pulsa el botón y dime qué necesitas.",
    val error: String? = null,
)

@HiltViewModel
class VoiceViewModel @Inject constructor(
    private val ensureLocalUser: EnsureLocalUserUseCase,
    private val observeTodayOccurrences: ObserveTodayOccurrencesUseCase,
    private val observeNextOccurrence: ObserveNextOccurrenceUseCase,
    private val confirmOccurrence: ConfirmOccurrenceUseCase,
    private val snoozeOccurrence: SnoozeOccurrenceUseCase,
    private val upsertEvent: UpsertEventUseCase,
    private val upsertMedication: UpsertMedicationUseCase,
    private val voiceRecognizer: VoiceRecognizer,
    private val voiceSpeaker: VoiceSpeaker,
) : ViewModel() {
    private val parser = VoiceCommandParser()
    private val zone = ZoneId.systemDefault()
    private val locale = Locale.forLanguageTag("es-ES")
    private var todayOccurrences = emptyList<Occurrence>()
    private var nextOccurrence: Occurrence? = null
    private var elderId: String? = null
    private var familyId: String? = null
    private var pendingCommand: VoiceCommand? = null

    private val _uiState = MutableStateFlow(VoiceUiState())
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            elderId = ensureLocalUser(UserRole.ELDER, "Usuario").id
            familyId = ensureLocalUser(UserRole.FAMILY, "Familiar").id
            val today = LocalDate.now(zone)
            val dayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            launch {
                observeTodayOccurrences(elderId!!, dayStart, dayEnd).collect {
                    todayOccurrences = it
                }
            }
            launch {
                observeNextOccurrence(elderId!!, System.currentTimeMillis()).collect {
                    nextOccurrence = it
                }
            }
        }
    }

    fun startListening() {
        if (!voiceRecognizer.isAvailable()) {
            val response = "El reconocimiento de voz no está disponible en este dispositivo."
            showResponse(response, error = response)
            return
        }
        _uiState.value = _uiState.value.copy(listening = true, transcript = "", error = null)
        voiceRecognizer.start { result ->
            when (result) {
                VoiceRecognizer.Result.ReadyForSpeech -> {
                    _uiState.value = _uiState.value.copy(listening = true, response = "Te escucho…")
                }
                VoiceRecognizer.Result.Ended -> {
                    _uiState.value = _uiState.value.copy(listening = false)
                }
                is VoiceRecognizer.Result.Transcript -> {
                    _uiState.value = _uiState.value.copy(listening = false, transcript = result.text)
                    execute(result.text)
                }
                is VoiceRecognizer.Result.Error -> showResponse(result.message, error = result.message)
            }
        }
    }

    fun stopListening() {
        voiceRecognizer.stop()
        _uiState.value = _uiState.value.copy(listening = false)
    }

    fun stopSpeaking() = voiceSpeaker.stop()

    private fun execute(transcript: String) {
        viewModelScope.launch {
            val response = when (val command = parser.parse(transcript)) {
                VoiceCommand.ListToday -> listToday()
                VoiceCommand.NextActivity -> nextActivity()
                VoiceCommand.ConfirmMedication -> confirmMedication()
                is VoiceCommand.Snooze -> snooze(command.minutes)
                is VoiceCommand.CreateEvent -> prepareCreateEvent(command.title)
                is VoiceCommand.CreateMedication -> prepareCreateMedication(command.name)
                VoiceCommand.ConfirmPending -> confirmPending()
                is VoiceCommand.Unknown -> "No entendí una orden segura. Puedes decir: qué tengo que hacer hoy, qué me toca ahora, o ya he tomado la medicación."
            }
            showResponse(response)
        }
    }

    private fun listToday(): String {
        val open = todayOccurrences.filter {
            it.status == OccurrenceStatus.PENDING || it.status == OccurrenceStatus.DUE || it.status == OccurrenceStatus.SNOOZED
        }
        if (open.isEmpty()) return "Hoy no tienes actividades pendientes."
        val formatter = DateTimeFormatter.ofPattern("HH:mm", locale)
        val details = open.take(5).joinToString(". ") { occurrence ->
            val time = Instant.ofEpochMilli(occurrence.scheduledAtEpochMillis).atZone(zone).format(formatter)
            "$time, ${occurrence.title}"
        }
        val extra = if (open.size > 5) ". Hay ${open.size - 5} actividades más." else "."
        return "Hoy tienes $details$extra"
    }

    private fun nextActivity(): String {
        val occurrence = nextOccurrence
            ?: return "No tienes una actividad pendiente próxima."
        val formatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM, HH:mm", locale)
        val time = Instant.ofEpochMilli(occurrence.scheduledAtEpochMillis)
            .atZone(zone)
            .format(formatter)
        return "La siguiente actividad es ${occurrence.title}, el $time."
    }

    private suspend fun confirmMedication(): String {
        val medications = todayOccurrences.filter {
            it.sourceType == OccurrenceSourceType.MEDICATION &&
                (it.status == OccurrenceStatus.PENDING || it.status == OccurrenceStatus.DUE)
        }
        if (medications.isEmpty()) return "No hay una toma pendiente que pueda confirmar."
        if (medications.size > 1) {
            return "Hay varias tomas pendientes. Confirma cuál toca desde el botón de medicamentos para evitar una acción ambigua."
        }
        val confirmed = confirmOccurrence(medications.first().id, elderId)
        return if (confirmed) "He confirmado la toma pendiente." else "Esa toma ya no está pendiente."
    }

    private fun prepareCreateEvent(title: String): String {
        pendingCommand = VoiceCommand.CreateEvent(title)
        return "He entendido que quieres crear el evento $title mañana a las diez. Di confirmar para guardarlo."
    }

    private fun prepareCreateMedication(name: String): String {
        pendingCommand = VoiceCommand.CreateMedication(name)
        return "He entendido que quieres añadir el medicamento $name mañana a las nueve. Di confirmar para guardarlo."
    }

    private suspend fun confirmPending(): String {
        val command = pendingCommand ?: return "No hay ninguna acción pendiente de confirmar."
        pendingCommand = null
        val ownerId = elderId ?: return "El perfil local todavía no está listo."
        val now = System.currentTimeMillis()
        return when (command) {
            is VoiceCommand.CreateEvent -> {
                val start = LocalDate.now(zone).plusDays(1).atTime(10, 0)
                    .atZone(zone).toInstant().toEpochMilli()
                upsertEvent(
                    Event(
                        id = UUID.randomUUID().toString(),
                        ownerUserId = ownerId,
                        groupId = null,
                        title = command.title,
                        description = "Creado mediante voz",
                        startAtEpochMillis = start,
                        endAtEpochMillis = null,
                        recurrence = RecurrenceType.ONCE,
                        weekDaysMask = 0,
                        advanceNoticeMinutes = 30,
                        isActive = true,
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                        version = 1,
                    ),
                    elderId,
                )
                "He creado el evento ${command.title} mañana a las diez."
            }
            is VoiceCommand.CreateMedication -> {
                val medicationId = UUID.randomUUID().toString()
                upsertMedication(
                    Medication(
                        id = medicationId,
                        ownerUserId = ownerId,
                        groupId = null,
                        name = command.name,
                        description = null,
                        instructions = "Pauta creada mediante voz; revisa la hora y las instrucciones.",
                        startDateEpochDay = LocalDate.now(zone).plusDays(1).toEpochDay(),
                        endDateEpochDay = null,
                        isActive = true,
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                        version = 1,
                    ),
                    listOf(MedicationSchedule("$medicationId-540", medicationId, 540, 127, true)),
                    elderId,
                )
                "He añadido el medicamento ${command.name} para mañana a las nueve. Revisa la pauta antes de tomarla."
            }
            else -> "No hay una creación pendiente."
        }
    }

    private suspend fun snooze(minutes: Int): String {
        val occurrence = nextOccurrence
            ?: return "No hay una actividad pendiente que pueda posponer."
        val accepted = snoozeOccurrence(occurrence.id, minutes.toLong(), elderId)
        return if (accepted) "He pospuesto ${occurrence.title} $minutes minutos." else "Esa actividad ya no puede posponerse."
    }

    private fun showResponse(response: String, error: String? = null) {
        _uiState.value = _uiState.value.copy(response = response, error = error)
        voiceSpeaker.speak(response)
    }

    override fun onCleared() {
        voiceRecognizer.stop()
        voiceSpeaker.stop()
        super.onCleared()
    }
}
