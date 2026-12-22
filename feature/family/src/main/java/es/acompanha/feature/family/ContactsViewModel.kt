package es.acompanha.feature.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.acompanha.domain.model.Contact
import es.acompanha.domain.usecase.DeleteContactUseCase
import es.acompanha.domain.usecase.ObserveContactsUseCase
import es.acompanha.domain.usecase.UpsertContactUseCase
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ContactsUiState(
    val contacts: List<Contact> = emptyList(),
    val loaded: Boolean = false,
    val editor: ContactEditor? = null,
    val error: String? = null,
)

data class ContactEditor(
    val id: String? = null,
    val name: String = "",
    val phoneNumber: String = "",
    val notes: String = "",
)

@HiltViewModel
class ContactsViewModel @Inject constructor(
    observeContacts: ObserveContactsUseCase,
    private val upsertContact: UpsertContactUseCase,
    private val deleteContact: DeleteContactUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ContactsUiState())
    val uiState: StateFlow<ContactsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeContacts().collect { contacts ->
                _uiState.value = _uiState.value.copy(contacts = contacts, loaded = true)
            }
        }
    }

    fun create() {
        _uiState.value = _uiState.value.copy(editor = ContactEditor(), error = null)
    }

    fun edit(contact: Contact) {
        _uiState.value = _uiState.value.copy(
            editor = ContactEditor(contact.id, contact.name, contact.phoneNumber, contact.notes.orEmpty()),
            error = null,
        )
    }

    fun change(editor: ContactEditor) {
        _uiState.value = _uiState.value.copy(editor = editor, error = null)
    }

    fun dismiss() {
        _uiState.value = _uiState.value.copy(editor = null, error = null)
    }

    fun save() {
        val editor = _uiState.value.editor ?: return
        val name = editor.name.trim()
        val phone = editor.phoneNumber.filter { it.isDigit() || it == '+' }
        if (name.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Escribe el nombre del contacto.")
            return
        }
        if (phone.length < 9) {
            _uiState.value = _uiState.value.copy(error = "Escribe un número de teléfono válido.")
            return
        }
        viewModelScope.launch {
            val existing = _uiState.value.contacts.firstOrNull { it.id == editor.id }
            upsertContact(
                Contact(
                    id = editor.id ?: UUID.randomUUID().toString(),
                    name = name,
                    phoneNumber = phone,
                    notes = editor.notes.trim().ifBlank { null },
                    createdAtEpochMillis = existing?.createdAtEpochMillis ?: System.currentTimeMillis(),
                ),
            )
            _uiState.value = _uiState.value.copy(editor = null, error = null)
        }
    }

    fun delete(contact: Contact) {
        viewModelScope.launch { deleteContact(contact.id) }
    }
}
