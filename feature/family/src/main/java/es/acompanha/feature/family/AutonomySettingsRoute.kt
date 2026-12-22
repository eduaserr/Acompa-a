package es.acompanha.feature.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.acompanha.core.common.UserRole
import es.acompanha.domain.model.SelfManagementPermissions
import es.acompanha.domain.usecase.EnsureLocalUserUseCase
import es.acompanha.domain.usecase.ObserveSelfManagementPermissionsUseCase
import es.acompanha.domain.usecase.UpdateSelfManagementPermissionsUseCase
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AutonomySettingsUiState(
    val permissions: SelfManagementPermissions = SelfManagementPermissions(""),
    val ready: Boolean = false,
)

@HiltViewModel
class AutonomySettingsViewModel @Inject constructor(
    private val ensureLocalUser: EnsureLocalUserUseCase,
    private val observePermissions: ObserveSelfManagementPermissionsUseCase,
    private val updatePermissions: UpdateSelfManagementPermissionsUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AutonomySettingsUiState())
    val uiState: StateFlow<AutonomySettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val elder = ensureLocalUser(UserRole.ELDER, "Usuario")
            ensureLocalUser(UserRole.FAMILY, "Familiar")
            observePermissions(elder.id).collect { permissions ->
                _uiState.value = AutonomySettingsUiState(permissions, ready = true)
            }
        }
    }

    fun setReminders(enabled: Boolean) = update { copy(reminders = enabled) }
    fun setMedications(enabled: Boolean) = update { copy(medications = enabled) }
    fun setCalendar(enabled: Boolean) = update { copy(calendar = enabled) }

    private fun update(change: SelfManagementPermissions.() -> SelfManagementPermissions) {
        val current = _uiState.value.permissions
        viewModelScope.launch { updatePermissions(current.change()) }
    }
}