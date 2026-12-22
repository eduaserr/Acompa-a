package es.acompanha.domain.usecase

import es.acompanha.domain.model.Contact
import es.acompanha.domain.repository.ContactRepository
import kotlinx.coroutines.flow.Flow

class ObserveContactsUseCase(private val repository: ContactRepository) {
    operator fun invoke(): Flow<List<Contact>> = repository.observeContacts()
}

class UpsertContactUseCase(private val repository: ContactRepository) {
    suspend operator fun invoke(contact: Contact) = repository.upsert(contact)
}

class DeleteContactUseCase(private val repository: ContactRepository) {
    suspend operator fun invoke(id: String) = repository.delete(id)
}
