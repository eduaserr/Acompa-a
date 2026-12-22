package es.acompanha.feature.family

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class FamilyHomeViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<FamilyHomeUiState> = _uiState.asStateFlow()

    private fun buildInitialState(): FamilyHomeUiState {
        val locale = Locale.forLanguageTag("es-ES")
        val today = LocalDate.now()
        val dateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", locale)
        val formatted = today.format(dateFormatter).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
        return FamilyHomeUiState(
            title = "Panel familiar",
            summary = "Resumen de hoy · $formatted",
            pendingCountLabel = "Sin datos todavía",
        )
    }
}
