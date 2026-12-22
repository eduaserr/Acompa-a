package es.acompanha.domain.usecase

import es.acompanha.domain.model.HistoryAction
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceSourceType
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.Reminder
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.repository.HistoryRepository
import es.acompanha.domain.repository.OccurrenceRepository
import es.acompanha.domain.repository.ReminderRepository
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class ObserveRemindersUseCase(
    private val reminderRepository: ReminderRepository,
) {
    operator fun invoke(ownerUserId: String): Flow<List<Reminder>> =
        reminderRepository.observeReminders(ownerUserId)
}

class UpsertReminderUseCase(
    private val reminderRepository: ReminderRepository,
    private val occurrenceRepository: OccurrenceRepository,
    private val historyRepository: HistoryRepository,
) {
    suspend operator fun invoke(reminder: Reminder, actorUserId: String?) {
        val existing = reminderRepository.getReminder(reminder.id)
        reminderRepository.upsert(reminder)

        // Sprint 2: for ONCE reminders, keep a single occurrence aligned with the schedule.
        // Recurrence expansion belongs to Sprint 3 (OccurrenceGenerator).
        val occurrenceId = "occ-${reminder.id}"
        occurrenceRepository.upsert(
            Occurrence(
                id = occurrenceId,
                sourceType = OccurrenceSourceType.REMINDER,
                sourceId = reminder.id,
                ownerUserId = reminder.ownerUserId,
                title = reminder.title,
                scheduledAtEpochMillis = reminder.scheduledAtEpochMillis,
                status = OccurrenceStatus.PENDING,
                snoozedUntilEpochMillis = null,
                completedAtEpochMillis = null,
                notes = reminder.description,
            ),
        )

        historyRepository.append(
            ReminderHistoryEntry(
                id = UUID.randomUUID().toString(),
                occurrenceId = occurrenceId,
                sourceType = OccurrenceSourceType.REMINDER,
                sourceId = reminder.id,
                action = if (existing == null) HistoryAction.CREATED else HistoryAction.UPDATED,
                actorUserId = actorUserId,
                detail = reminder.title,
                createdAtEpochMillis = System.currentTimeMillis(),
            ),
        )
    }
}

class DeleteReminderUseCase(
    private val reminderRepository: ReminderRepository,
    private val occurrenceRepository: OccurrenceRepository,
    private val historyRepository: HistoryRepository,
) {
    suspend operator fun invoke(reminderId: String, actorUserId: String?) {
        val existing = reminderRepository.getReminder(reminderId)
        reminderRepository.delete(reminderId)
        occurrenceRepository.deleteBySource(reminderId)
        historyRepository.append(
            ReminderHistoryEntry(
                id = UUID.randomUUID().toString(),
                occurrenceId = null,
                sourceType = OccurrenceSourceType.REMINDER,
                sourceId = reminderId,
                action = HistoryAction.DELETED,
                actorUserId = actorUserId,
                detail = existing?.title,
                createdAtEpochMillis = System.currentTimeMillis(),
            ),
        )
    }
}

class ObserveTodayOccurrencesUseCase(
    private val occurrenceRepository: OccurrenceRepository,
) {
    operator fun invoke(
        ownerUserId: String,
        dayStartMillis: Long,
        dayEndMillis: Long,
    ): Flow<List<Occurrence>> =
        occurrenceRepository.observeForDay(ownerUserId, dayStartMillis, dayEndMillis)
}

class ObserveNextOccurrenceUseCase(
    private val occurrenceRepository: OccurrenceRepository,
) {
    operator fun invoke(ownerUserId: String, fromEpochMillis: Long): Flow<Occurrence?> =
        occurrenceRepository.observeNext(ownerUserId, fromEpochMillis)
}

class ConfirmOccurrenceUseCase(
    private val occurrenceRepository: OccurrenceRepository,
    private val historyRepository: HistoryRepository,
) {
    suspend operator fun invoke(occurrenceId: String, actorUserId: String?) {
        val now = System.currentTimeMillis()
        occurrenceRepository.updateStatus(
            id = occurrenceId,
            status = OccurrenceStatus.COMPLETED,
            completedAtEpochMillis = now,
        )
        val occurrence = occurrenceRepository.getOccurrence(occurrenceId)
        historyRepository.append(
            ReminderHistoryEntry(
                id = UUID.randomUUID().toString(),
                occurrenceId = occurrenceId,
                sourceType = occurrence?.sourceType,
                sourceId = occurrence?.sourceId,
                action = HistoryAction.CONFIRMED,
                actorUserId = actorUserId,
                detail = occurrence?.title,
                createdAtEpochMillis = now,
            ),
        )
    }
}
