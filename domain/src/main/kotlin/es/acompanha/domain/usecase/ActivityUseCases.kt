package es.acompanha.domain.usecase

import es.acompanha.domain.model.Event
import es.acompanha.domain.model.HistoryAction
import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.MedicationSchedule
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceSourceType
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.repository.EventRepository
import es.acompanha.domain.repository.HistoryRepository
import es.acompanha.domain.repository.MedicationRepository
import es.acompanha.domain.repository.OccurrenceRepository
import es.acompanha.domain.scheduler.EventOccurrenceGenerator
import es.acompanha.domain.scheduler.MedicationOccurrenceGenerator
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class ObserveMedicationsUseCase(private val repository: MedicationRepository) {
    operator fun invoke(ownerUserId: String): Flow<List<Medication>> =
        repository.observeMedications(ownerUserId)
}

class ObserveEventsUseCase(private val repository: EventRepository) {
    operator fun invoke(ownerUserId: String): Flow<List<Event>> = repository.observeEvents(ownerUserId)
}

class UpsertMedicationUseCase(
    private val medicationRepository: MedicationRepository,
    private val occurrenceRepository: OccurrenceRepository,
    private val historyRepository: HistoryRepository,
    private val occurrenceGenerator: MedicationOccurrenceGenerator = MedicationOccurrenceGenerator(),
) {
    suspend fun schedules(medicationId: String): List<MedicationSchedule> =
        medicationRepository.getSchedules(medicationId)

    suspend operator fun invoke(
        medication: Medication,
        schedules: List<MedicationSchedule>,
        actorUserId: String?,
    ): List<Occurrence> {
        require(schedules.all { it.medicationId == medication.id })
        require(schedules.all { it.timeMinutesFromMidnight in 0..1439 })
        val existing = medicationRepository.getMedication(medication.id)
        medicationRepository.upsertMedication(medication)
        medicationRepository.replaceSchedules(medication.id, schedules)
        val now = System.currentTimeMillis()
        occurrenceRepository.deleteOpenBySource(medication.id, now)
        val generated = occurrenceGenerator.generate(medication, schedules, now)
        if (generated.isNotEmpty()) occurrenceRepository.upsertAll(generated)
        historyRepository.append(
            historyEntry(
                sourceId = medication.id,
                sourceType = OccurrenceSourceType.MEDICATION,
                action = if (existing == null) HistoryAction.CREATED else HistoryAction.UPDATED,
                actorUserId = actorUserId,
                detail = medication.name,
                occurrenceId = generated.firstOrNull()?.id,
            ),
        )
        return generated
    }
}

class DeleteMedicationUseCase(
    private val medicationRepository: MedicationRepository,
    private val occurrenceRepository: OccurrenceRepository,
    private val historyRepository: HistoryRepository,
) {
    suspend operator fun invoke(medicationId: String, actorUserId: String?) {
        val existing = medicationRepository.getMedication(medicationId)
        medicationRepository.deleteMedication(medicationId)
        occurrenceRepository.deleteOpenBySource(medicationId, System.currentTimeMillis())
        historyRepository.append(
            historyEntry(
                sourceId = medicationId,
                sourceType = OccurrenceSourceType.MEDICATION,
                action = HistoryAction.DELETED,
                actorUserId = actorUserId,
                detail = existing?.name,
            ),
        )
    }
}

class UpsertEventUseCase(
    private val eventRepository: EventRepository,
    private val occurrenceRepository: OccurrenceRepository,
    private val historyRepository: HistoryRepository,
    private val occurrenceGenerator: EventOccurrenceGenerator = EventOccurrenceGenerator(),
) {
    suspend operator fun invoke(event: Event, actorUserId: String?): List<Occurrence> {
        val existing = eventRepository.getEvent(event.id)
        eventRepository.upsert(event)
        val now = System.currentTimeMillis()
        occurrenceRepository.deleteOpenBySource(event.id, now)
        val generated = occurrenceGenerator.generate(event, now)
        if (generated.isNotEmpty()) occurrenceRepository.upsertAll(generated)
        historyRepository.append(
            historyEntry(
                sourceId = event.id,
                sourceType = OccurrenceSourceType.EVENT,
                action = if (existing == null) HistoryAction.CREATED else HistoryAction.UPDATED,
                actorUserId = actorUserId,
                detail = event.title,
                occurrenceId = generated.firstOrNull()?.id,
            ),
        )
        return generated
    }
}

class DeleteEventUseCase(
    private val eventRepository: EventRepository,
    private val occurrenceRepository: OccurrenceRepository,
    private val historyRepository: HistoryRepository,
) {
    suspend operator fun invoke(eventId: String, actorUserId: String?) {
        val existing = eventRepository.getEvent(eventId)
        eventRepository.delete(eventId)
        occurrenceRepository.deleteOpenBySource(eventId, System.currentTimeMillis())
        historyRepository.append(
            historyEntry(
                sourceId = eventId,
                sourceType = OccurrenceSourceType.EVENT,
                action = HistoryAction.DELETED,
                actorUserId = actorUserId,
                detail = existing?.title,
            ),
        )
    }
}

class RescheduleAllActivitiesUseCase(
    private val rescheduleReminders: RescheduleAllRemindersUseCase,
    private val medicationRepository: MedicationRepository,
    private val eventRepository: EventRepository,
    private val occurrenceRepository: OccurrenceRepository,
    private val medicationGenerator: MedicationOccurrenceGenerator = MedicationOccurrenceGenerator(),
    private val eventGenerator: EventOccurrenceGenerator = EventOccurrenceGenerator(),
) {
    suspend operator fun invoke(): List<Occurrence> {
        val now = System.currentTimeMillis()
        val generated = rescheduleReminders().toMutableList()
        medicationRepository.getActiveMedications().forEach { medication ->
            occurrenceRepository.deleteOpenBySource(medication.id, now)
            val doses = medicationGenerator.generate(
                medication,
                medicationRepository.getSchedules(medication.id),
                now,
            )
            if (doses.isNotEmpty()) occurrenceRepository.upsertAll(doses)
            generated += doses
        }
        eventRepository.getActiveEvents().forEach { event ->
            occurrenceRepository.deleteOpenBySource(event.id, now)
            val events = eventGenerator.generate(event, now)
            if (events.isNotEmpty()) occurrenceRepository.upsertAll(events)
            generated += events
        }
        return generated
    }
}

private fun historyEntry(
    sourceId: String,
    sourceType: OccurrenceSourceType,
    action: HistoryAction,
    actorUserId: String?,
    detail: String?,
    occurrenceId: String? = null,
) = ReminderHistoryEntry(
    id = UUID.randomUUID().toString(),
    occurrenceId = occurrenceId,
    sourceType = sourceType,
    sourceId = sourceId,
    action = action,
    actorUserId = actorUserId,
    detail = detail,
    createdAtEpochMillis = System.currentTimeMillis(),
)