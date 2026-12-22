package es.acompanha.domain.usecase

import es.acompanha.domain.model.HistoryAction
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.repository.HistoryRepository
import es.acompanha.domain.repository.OccurrenceRepository
import java.util.UUID

class MarkOccurrenceDueUseCase(
    private val occurrenceRepository: OccurrenceRepository,
    private val historyRepository: HistoryRepository,
) {
    suspend operator fun invoke(occurrenceId: String): Boolean {
        val occurrence = occurrenceRepository.getOccurrence(occurrenceId) ?: return false
        if (occurrence.status !in setOf(OccurrenceStatus.PENDING, OccurrenceStatus.SNOOZED)) return false

        occurrenceRepository.updateStatus(
            id = occurrenceId,
            status = OccurrenceStatus.DUE,
            completedAtEpochMillis = null,
        )
        historyRepository.append(
            ReminderHistoryEntry(
                id = UUID.randomUUID().toString(),
                occurrenceId = occurrenceId,
                sourceType = occurrence.sourceType,
                sourceId = occurrence.sourceId,
                action = HistoryAction.NOTIFIED,
                actorUserId = null,
                detail = occurrence.title,
                createdAtEpochMillis = System.currentTimeMillis(),
            ),
        )
        return true
    }
}
