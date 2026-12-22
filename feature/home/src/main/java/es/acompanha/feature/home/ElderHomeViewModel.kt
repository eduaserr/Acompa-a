package es.acompanha.feature.home

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class ElderHomeViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<ElderHomeUiState> = _uiState.asStateFlow()

    private fun buildInitialState(): ElderHomeUiState {
        val locale = Locale.forLanguageTag("es-ES")
        val today = LocalDate.now()
        val hour = LocalTime.now().hour
        val greeting = when {
            hour < 12 -> "Buenos días"
            hour < 20 -> "Buenas tardes"
            else -> "Buenas noches"
        }
        val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", locale)
        return ElderHomeUiState(
            greeting = greeting,
            formattedDate = today.format(dateFormatter).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(locale) else it.toString()
            },
            nextReminderTitle = "Sin recordatorios todavía",
            nextReminderTime = "Cuando configures uno, aparecerá aquí",
            todayActivities = emptyList(),
        )
    }
}
