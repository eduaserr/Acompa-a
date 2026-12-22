package es.acompanha.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import es.acompanha.domain.repository.SyncQueueRepository
import es.acompanha.domain.repository.SyncTransport
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val queue: SyncQueueRepository,
    private val transport: SyncTransport,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val pending = queue.getPending()
        if (pending.isEmpty()) return Result.success()

        var failed = false
        pending.forEach { item ->
            val pushed = transport.push(
                entityType = item.entityType,
                entityId = item.entityId,
                operation = item.operation,
                payloadJson = item.payloadJson,
            )
            if (pushed.isSuccess) {
                queue.remove(item.id)
            } else {
                queue.incrementAttempts(item.id, pushed.exceptionOrNull()?.message)
                failed = true
            }
        }
        return if (failed) Result.retry() else Result.success()
    }

    companion object {
        const val UNIQUE_NAME = "acompanha-sync"

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
