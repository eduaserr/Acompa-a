package es.acompanha.domain.usecase

import es.acompanha.domain.model.HistoryAction
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.repository.HistoryRepository
import es.acompanha.domain.repository.OccurrenceRepository
import java.util.UUID

class SnoozeOccurrenceUseCase(
    private val occurrenceRepository: OccurrenceRepository,
    private val historyRepository: HistoryRepository,
) {
    suspend operator fun invoke(
        occurrenceId: String,
        snoozeMinutes: Long = 10,
        actorUserId: String?,
    ): Boolean {
        if (snoozeMinutes <= 0) return false
        val occurrence = occurrenceRepository.getOccurrence(occurrenceId) ?: return false
        if (occurrence.status != OccurrenceStatus.DUE) return false
        val until = System.currentTimeMillis() + snoozeMinutes * 60_000
        occurrenceRepository.upsert(
            occurrence.copy(
                status = OccurrenceStatus.SNOOZED,
                snoozedUntilEpochMillis = until,
                scheduledAtEpochMillis = until,
            ),
        )
        historyRepository.append(
            ReminderHistoryEntry(
                id = UUID.randomUUID().toString(),
                occurrenceId = occurrenceId,
                sourceType = occurrence.sourceType,
                sourceId = occurrence.sourceId,
                action = HistoryAction.SNOOZED,
                actorUserId = actorUserId,
                detail = "${occurrence.title} (+$snoozeMinutes min)",
                createdAtEpochMillis = System.currentTimeMillis(),
            ),
        )
        return true
    }
}
