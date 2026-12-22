package es.acompanha.core.sync

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import es.acompanha.domain.model.SyncOperation
import es.acompanha.domain.repository.SyncTransport
import javax.inject.Inject
import javax.inject.Singleton

class PendingFirebaseSyncTransport @Inject constructor() : SyncTransport {
    override suspend fun push(
        entityType: String,
        entityId: String,
        operation: SyncOperation,
        payloadJson: String,
    ): Result<Unit> = Result.failure(
        IllegalStateException("Firebase no está configurado. Conecta un proyecto antes de sincronizar."),
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncTransportModule {
    @Binds
    @Singleton
    abstract fun bindPendingSyncTransport(impl: PendingFirebaseSyncTransport): SyncTransport
}
