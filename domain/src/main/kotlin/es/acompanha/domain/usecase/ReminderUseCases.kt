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
import es.acompanha.domain.scheduler.OccurrenceGenerator
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class ObserveRemindersUseCase(
    private val reminderRepository: ReminderRepository,
) {
    operator fun invoke(ownerUserId: String): Flow<List<Reminder>> =
        reminderRepository.observeReminders(ownerUserId)
}

class GetReminderUseCase(
    private val reminderRepository: ReminderRepository,
) {
    suspend operator fun invoke(id: String): Reminder? = reminderRepository.getReminder(id)
}

class UpsertReminderUseCase(
    private val reminderRepository: ReminderRepository,
    private val occurrenceRepository: OccurrenceRepository,
    private val historyRepository: HistoryRepository,
    private val occurrenceGenerator: OccurrenceGenerator = OccurrenceGenerator(),
) {
    /**
     * Persiste el recordatorio, regenera ocurrencias abiertas y deja listo el
     * repositorio para que ReminderScheduler programe alarmas.
     */
    suspend operator fun invoke(reminder: Reminder, actorUserId: String?): List<Occurrence> {
        val existing = reminderRepository.getReminder(reminder.id)
        reminderRepository.upsert(reminder)

        occurrenceRepository.deleteOpenBySource(reminder.id, System.currentTimeMillis())
        val generated = occurrenceGenerator.generate(reminder)
        if (generated.isNotEmpty()) {
            occurrenceRepository.upsertAll(generated)
        }

        historyRepository.append(
            ReminderHistoryEntry(
                id = UUID.randomUUID().toString(),
                occurrenceId = generated.firstOrNull()?.id,
                sourceType = OccurrenceSourceType.REMINDER,
                sourceId = reminder.id,
                action = if (existing == null) HistoryAction.CREATED else HistoryAction.UPDATED,
                actorUserId = actorUserId,
                detail = reminder.title,
                createdAtEpochMillis = System.currentTimeMillis(),
            ),
        )
        return generated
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
        occurrenceRepository.deleteOpenBySource(reminderId, System.currentTimeMillis())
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

class ObserveUpcomingOccurrencesUseCase(
    private val occurrenceRepository: OccurrenceRepository,
) {
    operator fun invoke(ownerUserId: String, fromEpochMillis: Long): Flow<List<Occurrence>> =
        occurrenceRepository.observeUpcoming(ownerUserId, fromEpochMillis)
}

class SetOccurrenceNotificationUseCase(
    private val occurrenceRepository: OccurrenceRepository,
) {
    suspend operator fun invoke(occurrenceId: String, enabled: Boolean) {
        occurrenceRepository.setNotificationEnabled(occurrenceId, enabled)
    }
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
    suspend operator fun invoke(occurrenceId: String, actorUserId: String?): Boolean {
        val occurrence = occurrenceRepository.getOccurrence(occurrenceId) ?: return false
        if (occurrence.status !in setOf(OccurrenceStatus.PENDING, OccurrenceStatus.DUE, OccurrenceStatus.SNOOZED)) {
            return false
        }
        val now = System.currentTimeMillis()
        occurrenceRepository.updateStatus(
            id = occurrenceId,
            status = OccurrenceStatus.COMPLETED,
            completedAtEpochMillis = now,
        )
        historyRepository.append(
            ReminderHistoryEntry(
                id = UUID.randomUUID().toString(),
                occurrenceId = occurrenceId,
                sourceType = occurrence.sourceType,
                sourceId = occurrence.sourceId,
                action = HistoryAction.CONFIRMED,
                actorUserId = actorUserId,
                detail = occurrence.title,
                createdAtEpochMillis = now,
            ),
        )
        return true
    }
}

class RescheduleAllRemindersUseCase(
    private val reminderRepository: ReminderRepository,
    private val occurrenceRepository: OccurrenceRepository,
    private val occurrenceGenerator: OccurrenceGenerator = OccurrenceGenerator(),
) {
    /**
     * Regenera ocurrencias futuras de todos los recordatorios activos
     * (p. ej. tras reinicio o cambio de zona horaria).
     */
    suspend operator fun invoke(): List<Occurrence> {
        val now = System.currentTimeMillis()
        val allGenerated = mutableListOf<Occurrence>()
        reminderRepository.getActiveReminders().forEach { reminder ->
            occurrenceRepository.deleteOpenBySource(reminder.id, now)
            val generated = occurrenceGenerator.generate(reminder, now)
            if (generated.isNotEmpty()) {
                occurrenceRepository.upsertAll(generated)
                allGenerated += generated
            }
        }
        return allGenerated
    }
}
