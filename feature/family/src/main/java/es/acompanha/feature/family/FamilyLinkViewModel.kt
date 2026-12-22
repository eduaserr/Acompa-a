package es.acompanha.feature.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.acompanha.core.common.UserRole
import es.acompanha.domain.model.FamilyLink
import es.acompanha.domain.usecase.AcceptFamilyLinkUseCase
import es.acompanha.domain.usecase.CreateFamilyLinkUseCase
import es.acompanha.domain.usecase.EnsureLocalUserUseCase
import es.acompanha.domain.usecase.ObserveFamilyLinkUseCase
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FamilyLinkUiState(
    val link: FamilyLink? = null,
    val message: String? = null,
)

@HiltViewModel
class FamilyLinkViewModel @Inject constructor(
    private val ensureLocalUser: EnsureLocalUserUseCase,
    private val observeFamilyLink: ObserveFamilyLinkUseCase,
    private val createFamilyLink: CreateFamilyLinkUseCase,
    private val acceptFamilyLink: AcceptFamilyLinkUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FamilyLinkUiState())
    val uiState: StateFlow<FamilyLinkUiState> = _uiState.asStateFlow()
    private var elderId: String? = null
    private var familyId: String? = null

    init {
        viewModelScope.launch {
            elderId = ensureLocalUser(UserRole.ELDER, "Usuario").id
            familyId = ensureLocalUser(UserRole.FAMILY, "Familiar").id
            val ownerId = if (familyId != null) elderId!! else elderId!!
            observeFamilyLink(ownerId).collect { link ->
                _uiState.value = _uiState.value.copy(link = link)
            }
        }
    }

    fun createLink() {
        viewModelScope.launch {
            val link = createFamilyLink(elderId!!, familyId!!)
            _uiState.value = _uiState.value.copy(
                link = link,
                message = "Código generado: ${link.inviteCode}",
            )
        }
    }

    fun acceptLink(code: String) {
        if (code.length != 6) {
            _uiState.value = _uiState.value.copy(message = "Introduce el código completo de 6 dígitos.")
            return
        }
        viewModelScope.launch {
            val accepted = acceptFamilyLink(code, familyId!!)
            _uiState.value = _uiState.value.copy(
                link = accepted ?: _uiState.value.link,
                message = if (accepted == null) "El código no existe o ya fue utilizado." else "Vínculo aceptado.",
            )
        }
    }
}
