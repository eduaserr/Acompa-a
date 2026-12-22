package es.acompanha.data.repository

import androidx.room.withTransaction
import es.acompanha.data.local.AcompanhaDatabase
import es.acompanha.data.local.dao.EventDao
import es.acompanha.data.local.dao.AutonomyDao
import es.acompanha.data.local.dao.ContactDao
import es.acompanha.data.local.dao.FamilyLinkDao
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
import es.acompanha.domain.model.Contact
import es.acompanha.domain.model.FamilyLink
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
import es.acompanha.domain.model.SyncOperation
import es.acompanha.domain.repository.EventRepository
import es.acompanha.domain.repository.AutonomyRepository
import es.acompanha.domain.repository.ContactRepository
import es.acompanha.domain.repository.FamilyLinkRepository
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
import kotlinx.coroutines.flow.first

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
    private val database: AcompanhaDatabase,
    private val syncQueueDao: SyncQueueDao,
) : AutonomyRepository {
    override fun observe(ownerUserId: String): Flow<SelfManagementPermissions> =
        autonomyDao.observe(ownerUserId).map { entity ->
            entity?.toDomain() ?: SelfManagementPermissions(ownerUserId)
        }

    override suspend fun update(permissions: SelfManagementPermissions) {
        database.withTransaction {
            autonomyDao.upsert(permissions.toEntity())
            syncQueueDao.enqueueChange(
                "autonomy_permissions",
                permissions.ownerUserId,
                SyncOperation.UPSERT,
                permissions.toSyncJson(),
            )
        }
    }
}

@Singleton
class FamilyLinkRepositoryImpl @Inject constructor(
    private val familyLinkDao: FamilyLinkDao,
    private val database: AcompanhaDatabase,
    private val syncQueueDao: SyncQueueDao,
) : FamilyLinkRepository {
    override fun observeLinkForUser(ownerUserId: String): Flow<FamilyLink?> =
        familyLinkDao.observeForUser(ownerUserId).map { it?.toDomain() }

    override suspend fun getByInviteCode(code: String): FamilyLink? =
        familyLinkDao.getByInviteCode(code)?.toDomain()

    override suspend fun upsert(link: FamilyLink) {
        database.withTransaction {
            familyLinkDao.upsert(link.toEntity())
            syncQueueDao.enqueueChange(
                "family_links",
                link.id,
                SyncOperation.UPSERT,
                org.json.JSONObject()
                    .put("id", link.id)
                    .put("elderUserId", link.elderUserId)
                    .put("familyUserId", link.familyUserId)
                    .put("inviteCode", link.inviteCode)
                    .put("status", link.status.name)
                    .put("createdAtEpochMillis", link.createdAtEpochMillis),
            )
        }
    }

    override suspend fun revoke(linkId: String) {
        database.withTransaction {
            familyLinkDao.revoke(linkId)
            syncQueueDao.enqueueChange(
                "family_links",
                linkId,
                SyncOperation.DELETE,
                deletedPayload(linkId),
            )
        }
    }
}

@Singleton
class ContactRepositoryImpl @Inject constructor(
    private val contactDao: ContactDao,
) : ContactRepository {
    override fun observeContacts(): Flow<List<Contact>> =
        contactDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun upsert(contact: Contact) = contactDao.upsert(contact.toEntity())

    override suspend fun delete(id: String) = contactDao.delete(id)
}

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    private val reminderDao: ReminderDao,
    private val database: AcompanhaDatabase,
    private val syncQueueDao: SyncQueueDao,
) : ReminderRepository {
    override fun observeReminders(ownerUserId: String): Flow<List<Reminder>> =
        reminderDao.observeByOwner(ownerUserId).map { list -> list.map { it.toDomain() } }

    override suspend fun getReminder(id: String): Reminder? = reminderDao.getById(id)?.toDomain()

    override suspend fun getActiveReminders(): List<Reminder> =
        reminderDao.getActive().map { it.toDomain() }

    override suspend fun upsert(reminder: Reminder) {
        database.withTransaction {
            reminderDao.upsert(reminder.toEntity())
            syncQueueDao.enqueueChange("reminders", reminder.id, SyncOperation.UPSERT, reminder.toSyncJson())
        }
    }

    override suspend fun delete(id: String) {
        database.withTransaction {
            reminderDao.delete(id)
            syncQueueDao.enqueueChange("reminders", id, SyncOperation.DELETE, deletedPayload(id))
        }
    }
}

@Singleton
class MedicationRepositoryImpl @Inject constructor(
    private val medicationDao: MedicationDao,
    private val database: AcompanhaDatabase,
    private val syncQueueDao: SyncQueueDao,
) : MedicationRepository {
    override fun observeMedications(ownerUserId: String): Flow<List<Medication>> =
        medicationDao.observeByOwner(ownerUserId).map { list -> list.map { it.toDomain() } }

    override suspend fun getMedication(id: String): Medication? = medicationDao.getById(id)?.toDomain()

    override suspend fun getActiveMedications(): List<Medication> =
        medicationDao.getActive().map { it.toDomain() }

    override suspend fun upsertMedication(medication: Medication) {
        database.withTransaction {
            medicationDao.upsert(medication.toEntity())
        }
    }

    override suspend fun deleteMedication(id: String) {
        database.withTransaction {
            medicationDao.delete(id)
            syncQueueDao.enqueueChange("medications", id, SyncOperation.DELETE, deletedPayload(id))
        }
    }

    override suspend fun replaceSchedules(medicationId: String, schedules: List<MedicationSchedule>) {
        database.withTransaction {
            medicationDao.deleteSchedules(medicationId)
            medicationDao.upsertSchedules(schedules.map { it.toEntity() })
            medicationDao.getById(medicationId)?.toDomain()?.let { medication ->
                syncQueueDao.enqueueChange(
                    "medications",
                    medicationId,
                    SyncOperation.UPSERT,
                    medication.toSyncJson(schedules),
                )
            }
        }
    }

    override suspend fun getSchedules(medicationId: String): List<MedicationSchedule> =
        medicationDao.getSchedules(medicationId).map { it.toDomain() }

}

@Singleton
class EventRepositoryImpl @Inject constructor(
    private val eventDao: EventDao,
    private val database: AcompanhaDatabase,
    private val syncQueueDao: SyncQueueDao,
) : EventRepository {
    override fun observeEvents(ownerUserId: String): Flow<List<Event>> =
        eventDao.observeByOwner(ownerUserId).map { list -> list.map { it.toDomain() } }

    override suspend fun getEvent(id: String): Event? = eventDao.getById(id)?.toDomain()

    override suspend fun getActiveEvents(): List<Event> = eventDao.getActive().map { it.toDomain() }

    override suspend fun upsert(event: Event) {
        database.withTransaction {
            eventDao.upsert(event.toEntity())
            syncQueueDao.enqueueChange("events", event.id, SyncOperation.UPSERT, event.toSyncJson())
        }
    }

    override suspend fun delete(id: String) {
        database.withTransaction {
            eventDao.delete(id)
            syncQueueDao.enqueueChange("events", id, SyncOperation.DELETE, deletedPayload(id))
        }
    }
}

@Singleton
class OccurrenceRepositoryImpl @Inject constructor(
    private val occurrenceDao: OccurrenceDao,
    private val database: AcompanhaDatabase,
    private val syncQueueDao: SyncQueueDao,
) : OccurrenceRepository {
    override fun observeForDay(
        ownerUserId: String,
        dayStartMillis: Long,
        dayEndMillis: Long,
    ): Flow<List<Occurrence>> =
        occurrenceDao.observeForDay(ownerUserId, dayStartMillis, dayEndMillis)
            .map { list -> list.map { it.toDomain() } }

    override fun observeUpcoming(ownerUserId: String, fromEpochMillis: Long): Flow<List<Occurrence>> =
        occurrenceDao.observeUpcoming(ownerUserId, fromEpochMillis).map { list -> list.map { it.toDomain() } }

    override fun observeNext(ownerUserId: String, fromEpochMillis: Long): Flow<Occurrence?> =
        occurrenceDao.observeNext(ownerUserId, fromEpochMillis).map { it?.toDomain() }

    override suspend fun getOccurrence(id: String): Occurrence? = occurrenceDao.getById(id)?.toDomain()

    override suspend fun getSchedulable(fromEpochMillis: Long): List<Occurrence> =
        occurrenceDao.getSchedulable(fromEpochMillis).map { it.toDomain() }

    override suspend fun getOpenBySource(sourceId: String): List<Occurrence> =
        occurrenceDao.getOpenBySource(sourceId).map { it.toDomain() }

    override suspend fun upsert(occurrence: Occurrence) {
        database.withTransaction {
            occurrenceDao.upsert(occurrence.toEntity())
            syncQueueDao.enqueueChange(
                "occurrences",
                occurrence.id,
                SyncOperation.UPSERT,
                occurrence.toSyncJson(),
            )
        }
    }

    override suspend fun upsertAll(occurrences: List<Occurrence>) =
        occurrenceDao.upsertAll(occurrences.map { it.toEntity() })

    override suspend fun setNotificationEnabled(id: String, enabled: Boolean) =
        occurrenceDao.setNotificationEnabled(id, enabled)

    override suspend fun updateStatus(
        id: String,
        status: OccurrenceStatus,
        completedAtEpochMillis: Long?,
    ) {
        database.withTransaction {
            occurrenceDao.updateStatus(id, status.name, completedAtEpochMillis)
            occurrenceDao.getById(id)?.toDomain()?.let { occurrence ->
                syncQueueDao.enqueueChange(
                    "occurrences",
                    id,
                    SyncOperation.UPSERT,
                    occurrence.toSyncJson(),
                )
            }
        }
    }

    override suspend fun deleteBySource(sourceId: String) = occurrenceDao.deleteBySource(sourceId)

    override suspend fun deleteOpenBySource(sourceId: String, fromEpochMillis: Long) =
        occurrenceDao.deleteOpenBySource(sourceId, fromEpochMillis)
}

@Singleton
class HistoryRepositoryImpl @Inject constructor(
    private val historyDao: HistoryDao,
    private val database: AcompanhaDatabase,
    private val syncQueueDao: SyncQueueDao,
) : HistoryRepository {
    override fun observeHistory(limit: Int): Flow<List<ReminderHistoryEntry>> =
        historyDao.observe(limit).map { list -> list.map { it.toDomain() } }

    override suspend fun append(entry: ReminderHistoryEntry) {
        database.withTransaction {
            historyDao.insert(entry.toEntity())
            syncQueueDao.enqueueChange("history", entry.id, SyncOperation.UPSERT, entry.toSyncJson())
        }
    }
}

@Singleton
class SyncQueueRepositoryImpl @Inject constructor(
    private val syncQueueDao: SyncQueueDao,
) : SyncQueueRepository {
    override fun observePending(): Flow<List<SyncQueueItem>> =
        syncQueueDao.observePending().map { list -> list.map { it.toDomain() } }

    override suspend fun getPending(): List<SyncQueueItem> =
        syncQueueDao.observePending().map { list -> list.map { it.toDomain() } }.first().toList()

    override suspend fun enqueue(item: SyncQueueItem) = syncQueueDao.enqueue(item.toEntity())

    override suspend fun remove(id: String) = syncQueueDao.remove(id)

    override suspend fun incrementAttempts(id: String, error: String?) =
        syncQueueDao.incrementAttempts(id, error)
}
