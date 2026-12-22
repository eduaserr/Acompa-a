package es.acompanha.domain.usecase

import es.acompanha.domain.model.SelfManagementPermissions
import es.acompanha.domain.repository.AutonomyRepository
import kotlinx.coroutines.flow.Flow

class ObserveSelfManagementPermissionsUseCase(private val repository: AutonomyRepository) {
    operator fun invoke(ownerUserId: String): Flow<SelfManagementPermissions> = repository.observe(ownerUserId)
}

class UpdateSelfManagementPermissionsUseCase(private val repository: AutonomyRepository) {
    suspend operator fun invoke(permissions: SelfManagementPermissions) = repository.update(permissions)
}