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
import es.acompanha.domain.voice.VoiceCommand
import es.acompanha.domain.voice.VoiceCommandParser
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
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
        val confirmed = confirmOccurrence(medications.first().id, familyId)
        return if (confirmed) "He confirmado la toma pendiente." else "Esa toma ya no está pendiente."
    }

    private suspend fun snooze(minutes: Int): String {
        val occurrence = nextOccurrence
            ?: return "No hay una actividad pendiente que pueda posponer."
        val accepted = snoozeOccurrence(occurrence.id, minutes.toLong(), familyId)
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
