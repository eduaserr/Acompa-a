package es.acompanha.feature.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.acompanha.core.common.UserRole
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.usecase.EnsureLocalUserUseCase
import es.acompanha.domain.usecase.ObserveRemindersUseCase
import es.acompanha.domain.usecase.ObserveTodayOccurrencesUseCase
import java.time.LocalDate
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
class FamilyHomeViewModel @Inject constructor(
    private val ensureLocalUser: EnsureLocalUserUseCase,
    private val observeReminders: ObserveRemindersUseCase,
    private val observeTodayOccurrences: ObserveTodayOccurrencesUseCase,
) : ViewModel() {

    private val locale = Locale.forLanguageTag("es-ES")
    private val zone = ZoneId.systemDefault()

    private val _uiState = MutableStateFlow(buildShellState())
    val uiState: StateFlow<FamilyHomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // El familiar administra al usuario local elder hasta que exista vinculación remota.
            val familyUser = ensureLocalUser(UserRole.FAMILY, "Familiar")
            val elderUser = ensureLocalUser(UserRole.ELDER, "Usuario")
            val today = LocalDate.now(zone)
            val dayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

            combine(
                observeReminders(elderUser.id),
                observeTodayOccurrences(elderUser.id, dayStart, dayEnd),
            ) { reminders, todayOccurrences ->
                val pendingToday = todayOccurrences.count {
                    it.status == OccurrenceStatus.PENDING ||
                        it.status == OccurrenceStatus.DUE ||
                        it.status == OccurrenceStatus.SNOOZED
                }
                _uiState.value.copy(
                    title = "Panel familiar",
                    summary = "Resumen de hoy · ${formattedToday()} · ${familyUser.displayName}",
                    pendingCountLabel = when {
                        pendingToday > 0 -> "$pendingToday pendientes hoy · ${reminders.size} recordatorios"
                        reminders.isEmpty() -> "Sin datos todavía"
                        else -> "Ningún pendiente hoy · ${reminders.size} recordatorios"
                    },
                )
            }.collect { state -> _uiState.value = state }
        }
    }

    private fun buildShellState(): FamilyHomeUiState =
        FamilyHomeUiState(
            title = "Panel familiar",
            summary = "Resumen de hoy · ${formattedToday()}",
            pendingCountLabel = "Sin datos todavía",
        )

    private fun formattedToday(): String {
        val dateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", locale)
        return LocalDate.now(zone).format(dateFormatter).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
    }
}
