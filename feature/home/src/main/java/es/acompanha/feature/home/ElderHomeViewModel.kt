package es.acompanha.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.acompanha.core.common.UserRole
import es.acompanha.domain.usecase.EnsureLocalUserUseCase
import es.acompanha.domain.usecase.ObserveNextOccurrenceUseCase
import es.acompanha.domain.usecase.ObserveTodayOccurrencesUseCase
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@HiltViewModel
class ElderHomeViewModel @Inject constructor(
    private val ensureLocalUser: EnsureLocalUserUseCase,
    private val observeTodayOccurrences: ObserveTodayOccurrencesUseCase,
    private val observeNextOccurrence: ObserveNextOccurrenceUseCase,
) : ViewModel() {

    private val locale = Locale.forLanguageTag("es-ES")
    private val zone = ZoneId.systemDefault()

    private val _uiState = MutableStateFlow(buildShellState())
    val uiState: StateFlow<ElderHomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val user = ensureLocalUser(UserRole.ELDER, "Usuario")
            val today = LocalDate.now(zone)
            val dayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val now = System.currentTimeMillis()

            combine(
                observeTodayOccurrences(user.id, dayStart, dayEnd),
                observeNextOccurrence(user.id, now),
            ) { todayList, next ->
                val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", locale)
                val activities = todayList.map { occurrence ->
                    val time = Instant.ofEpochMilli(occurrence.scheduledAtEpochMillis)
                        .atZone(zone)
                        .format(timeFormatter)
                    "$time · ${occurrence.title}"
                }
                val nextTitle = next?.title ?: "Sin recordatorios todavía"
                val nextTime = next?.let {
                    Instant.ofEpochMilli(it.scheduledAtEpochMillis)
                        .atZone(zone)
                        .format(DateTimeFormatter.ofPattern("EEEE HH:mm", locale))
                        .replaceFirstChar { c -> if (c.isLowerCase()) c.titlecase(locale) else c.toString() }
                } ?: "Cuando configures uno, aparecerá aquí"

                _uiState.value.copy(
                    greeting = greetingForNow(),
                    formattedDate = formattedToday(),
                    nextReminderTitle = nextTitle,
                    nextReminderTime = nextTime,
                    todayActivities = activities,
                )
            }.collect { state -> _uiState.value = state }
        }
    }

    private fun buildShellState(): ElderHomeUiState =
        ElderHomeUiState(
            greeting = greetingForNow(),
            formattedDate = formattedToday(),
            nextReminderTitle = "Sin recordatorios todavía",
            nextReminderTime = "Cuando configures uno, aparecerá aquí",
            todayActivities = emptyList(),
        )

    private fun greetingForNow(): String {
        val hour = LocalTime.now(zone).hour
        return when {
            hour < 12 -> "Buenos días"
            hour < 20 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }

    private fun formattedToday(): String {
        val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", locale)
        return LocalDate.now(zone).format(dateFormatter).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
    }
}
