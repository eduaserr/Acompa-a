package es.acompanha.domain.usecase

import es.acompanha.core.common.UserRole
import es.acompanha.domain.model.User
import es.acompanha.domain.repository.UserRepository
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class ObserveUsersUseCase(
    private val userRepository: UserRepository,
) {
    operator fun invoke(): Flow<List<User>> = userRepository.observeUsers()
}

class EnsureLocalUserUseCase(
    private val userRepository: UserRepository,
) {
    /**
     * Garantiza un usuario local para el rol elegido.
     * Sustituirá a autenticación Firebase en Sprint 6.
     */
    suspend operator fun invoke(role: UserRole, displayName: String): User {
        val stableId = when (role) {
            UserRole.ELDER -> "local-user-elder"
            UserRole.FAMILY -> "local-user-family"
        }
        val current = userRepository.getUser(stableId)
        if (current != null) {
            val updated = current.copy(displayName = displayName, role = role)
            userRepository.upsert(updated)
            return updated
        }
        val created = User(
            id = stableId,
            displayName = displayName,
            role = role,
            createdAtEpochMillis = System.currentTimeMillis(),
        )
        userRepository.upsert(created)
        return created
    }
}

class CreateUserUseCase(
    private val userRepository: UserRepository,
) {
    suspend operator fun invoke(displayName: String, role: UserRole): User {
        val user = User(
            id = UUID.randomUUID().toString(),
            displayName = displayName,
            role = role,
            createdAtEpochMillis = System.currentTimeMillis(),
        )
        userRepository.upsert(user)
        return user
    }
}
