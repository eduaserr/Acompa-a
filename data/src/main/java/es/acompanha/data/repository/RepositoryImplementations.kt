package es.acompanha.data.repository

import es.acompanha.data.local.dao.EventDao
import es.acompanha.data.local.dao.AutonomyDao
import es.acompanha.data.local.dao.FamilyDao
import es.acompanha.data.local.dao.HistoryDao
import es.acompanha.data.local.dao.MedicationDao
import es.acompanha.data.local.dao.OccurrenceDao
import es.acompanha.data.local.dao.ReminderDao
import es.acompanha.data.local.dao.SyncQueueDao
import es.acompanha.data.local.dao.UserDao
import es.acompanha.data.mapper.toDomain
import es.acompanha.data.mapper.toEntity
import es.acompanha.domain.model.Event
import es.acompanha.domain.model.SelfManagementPermissions
import es.acompanha.domain.model.FamilyGroup
import es.acompanha.domain.model.GroupMember
import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.MedicationSchedule
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.Reminder
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.model.SyncQueueItem
import es.acompanha.domain.model.User
import es.acompanha.domain.repository.EventRepository
import es.acompanha.domain.repository.AutonomyRepository
import es.acompanha.domain.repository.FamilyRepository
import es.acompanha.domain.repository.HistoryRepository
import es.acompanha.domain.repository.MedicationRepository
import es.acompanha.domain.repository.OccurrenceRepository
import es.acompanha.domain.repository.ReminderRepository
import es.acompanha.domain.repository.SyncQueueRepository
import es.acompanha.domain.repository.UserRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val userDao: UserDao,
) : UserRepository {
    override fun observeUsers(): Flow<List<User>> =
        userDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getUser(id: String): User? = userDao.getById(id)?.toDomain()

    override suspend fun upsert(user: User) = userDao.upsert(user.toEntity())
}

@Singleton
class FamilyRepositoryImpl @Inject constructor(
    private val familyDao: FamilyDao,
) : FamilyRepository {
    override suspend fun upsertGroup(group: FamilyGroup) = familyDao.upsertGroup(group.toEntity())

    override suspend fun upsertMember(member: GroupMember) = familyDao.upsertMember(member.toEntity())

    override suspend fun getMembers(groupId: String): List<GroupMember> =
        familyDao.getMembers(groupId).map { it.toDomain() }
}

@Singleton
class AutonomyRepositoryImpl @Inject constructor(
    private val autonomyDao: AutonomyDao,
) : AutonomyRepository {
    override fun observe(ownerUserId: String): Flow<SelfManagementPermissions> =
        autonomyDao.observe(ownerUserId).map { entity ->
            entity?.toDomain() ?: SelfManagementPermissions(ownerUserId)
        }

    override suspend fun update(permissions: SelfManagementPermissions) =
        autonomyDao.upsert(permissions.toEntity())
}

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    private val reminderDao: ReminderDao,
) : ReminderRepository {
    override fun observeReminders(ownerUserId: String): Flow<List<Reminder>> =
        reminderDao.observeByOwner(ownerUserId).map { list -> list.map { it.toDomain() } }

    override suspend fun getReminder(id: String): Reminder? = reminderDao.getById(id)?.toDomain()

    override suspend fun getActiveReminders(): List<Reminder> =
        reminderDao.getActive().map { it.toDomain() }

    override suspend fun upsert(reminder: Reminder) = reminderDao.upsert(reminder.toEntity())

    override suspend fun delete(id: String) = reminderDao.delete(id)
}

@Singleton
class MedicationRepositoryImpl @Inject constructor(
    private val medicationDao: MedicationDao,
) : MedicationRepository {
    override fun observeMedications(ownerUserId: String): Flow<List<Medication>> =
        medicationDao.observeByOwner(ownerUserId).map { list -> list.map { it.toDomain() } }

    override suspend fun getMedication(id: String): Medication? = medicationDao.getById(id)?.toDomain()

    override suspend fun getActiveMedications(): List<Medication> =
        medicationDao.getActive().map { it.toDomain() }

    override suspend fun upsertMedication(medication: Medication) =
        medicationDao.upsert(medication.toEntity())

    override suspend fun deleteMedication(id: String) = medicationDao.delete(id)

    override suspend fun replaceSchedules(medicationId: String, schedules: List<MedicationSchedule>) {
        medicationDao.deleteSchedules(medicationId)
        medicationDao.upsertSchedules(schedules.map { it.toEntity() })
    }

    override suspend fun getSchedules(medicationId: String): List<MedicationSchedule> =
        medicationDao.getSchedules(medicationId).map { it.toDomain() }

}

@Singleton
class EventRepositoryImpl @Inject constructor(
    private val eventDao: EventDao,
) : EventRepository {
    override fun observeEvents(ownerUserId: String): Flow<List<Event>> =
        eventDao.observeByOwner(ownerUserId).map { list -> list.map { it.toDomain() } }

    override suspend fun getEvent(id: String): Event? = eventDao.getById(id)?.toDomain()

    override suspend fun getActiveEvents(): List<Event> = eventDao.getActive().map { it.toDomain() }

    override suspend fun upsert(event: Event) = eventDao.upsert(event.toEntity())

    override suspend fun delete(id: String) = eventDao.delete(id)
}

@Singleton
class OccurrenceRepositoryImpl @Inject constructor(
    private val occurrenceDao: OccurrenceDao,
) : OccurrenceRepository {
    override fun observeForDay(
        ownerUserId: String,
        dayStartMillis: Long,
        dayEndMillis: Long,
    ): Flow<List<Occurrence>> =
        occurrenceDao.observeForDay(ownerUserId, dayStartMillis, dayEndMillis)
            .map { list -> list.map { it.toDomain() } }

    override fun observeNext(ownerUserId: String, fromEpochMillis: Long): Flow<Occurrence?> =
        occurrenceDao.observeNext(ownerUserId, fromEpochMillis).map { it?.toDomain() }

    override suspend fun getOccurrence(id: String): Occurrence? = occurrenceDao.getById(id)?.toDomain()

    override suspend fun getSchedulable(fromEpochMillis: Long): List<Occurrence> =
        occurrenceDao.getSchedulable(fromEpochMillis).map { it.toDomain() }

    override suspend fun getOpenBySource(sourceId: String): List<Occurrence> =
        occurrenceDao.getOpenBySource(sourceId).map { it.toDomain() }

    override suspend fun upsert(occurrence: Occurrence) = occurrenceDao.upsert(occurrence.toEntity())

    override suspend fun upsertAll(occurrences: List<Occurrence>) =
        occurrenceDao.upsertAll(occurrences.map { it.toEntity() })

    override suspend fun updateStatus(
        id: String,
        status: OccurrenceStatus,
        completedAtEpochMillis: Long?,
    ) = occurrenceDao.updateStatus(id, status.name, completedAtEpochMillis)

    override suspend fun deleteBySource(sourceId: String) = occurrenceDao.deleteBySource(sourceId)

    override suspend fun deleteOpenBySource(sourceId: String, fromEpochMillis: Long) =
        occurrenceDao.deleteOpenBySource(sourceId, fromEpochMillis)
}

@Singleton
class HistoryRepositoryImpl @Inject constructor(
    private val historyDao: HistoryDao,
) : HistoryRepository {
    override fun observeHistory(limit: Int): Flow<List<ReminderHistoryEntry>> =
        historyDao.observe(limit).map { list -> list.map { it.toDomain() } }

    override suspend fun append(entry: ReminderHistoryEntry) = historyDao.insert(entry.toEntity())
}

@Singleton
class SyncQueueRepositoryImpl @Inject constructor(
    private val syncQueueDao: SyncQueueDao,
) : SyncQueueRepository {
    override fun observePending(): Flow<List<SyncQueueItem>> =
        syncQueueDao.observePending().map { list -> list.map { it.toDomain() } }

    override suspend fun enqueue(item: SyncQueueItem) = syncQueueDao.enqueue(item.toEntity())

    override suspend fun remove(id: String) = syncQueueDao.remove(id)

    override suspend fun incrementAttempts(id: String, error: String?) =
        syncQueueDao.incrementAttempts(id, error)
}
