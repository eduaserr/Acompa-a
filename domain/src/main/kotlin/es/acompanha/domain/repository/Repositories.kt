package es.acompanha.domain.repository

import es.acompanha.domain.model.Event
import es.acompanha.domain.model.FamilyLink
import es.acompanha.domain.model.FamilyGroup
import es.acompanha.domain.model.GroupMember
import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.MedicationSchedule
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.Reminder
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.model.SelfManagementPermissions
import es.acompanha.domain.model.SyncOperation
import es.acompanha.domain.model.SyncQueueItem
import es.acompanha.domain.model.User
import es.acompanha.domain.model.Contact
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun observeUsers(): Flow<List<User>>
    suspend fun getUser(id: String): User?
    suspend fun upsert(user: User)
}

interface FamilyRepository {
    suspend fun upsertGroup(group: FamilyGroup)
    suspend fun upsertMember(member: GroupMember)
    suspend fun getMembers(groupId: String): List<GroupMember>
}

interface AutonomyRepository {
    fun observe(ownerUserId: String): Flow<SelfManagementPermissions>
    suspend fun update(permissions: SelfManagementPermissions)
}

interface ReminderRepository {
    fun observeReminders(ownerUserId: String): Flow<List<Reminder>>
    suspend fun getReminder(id: String): Reminder?
    suspend fun getActiveReminders(): List<Reminder>
    suspend fun upsert(reminder: Reminder)
    suspend fun delete(id: String)
}

interface MedicationRepository {
    fun observeMedications(ownerUserId: String): Flow<List<Medication>>
    suspend fun getMedication(id: String): Medication?
    suspend fun getActiveMedications(): List<Medication>
    suspend fun upsertMedication(medication: Medication)
    suspend fun deleteMedication(id: String)
    suspend fun replaceSchedules(medicationId: String, schedules: List<MedicationSchedule>)
    suspend fun getSchedules(medicationId: String): List<MedicationSchedule>
}

interface EventRepository {
    fun observeEvents(ownerUserId: String): Flow<List<Event>>
    suspend fun getEvent(id: String): Event?
    suspend fun getActiveEvents(): List<Event>
    suspend fun upsert(event: Event)
    suspend fun delete(id: String)
}

interface OccurrenceRepository {
    fun observeForDay(ownerUserId: String, dayStartMillis: Long, dayEndMillis: Long): Flow<List<Occurrence>>
    fun observeNext(ownerUserId: String, fromEpochMillis: Long): Flow<Occurrence?>
    fun observeUpcoming(ownerUserId: String, fromEpochMillis: Long): Flow<List<Occurrence>>
    suspend fun getOccurrence(id: String): Occurrence?
    suspend fun getSchedulable(fromEpochMillis: Long): List<Occurrence>
    suspend fun getOpenBySource(sourceId: String): List<Occurrence>
    suspend fun upsert(occurrence: Occurrence)
    suspend fun upsertAll(occurrences: List<Occurrence>)
    suspend fun updateStatus(id: String, status: OccurrenceStatus, completedAtEpochMillis: Long? = null)
    suspend fun setNotificationEnabled(id: String, enabled: Boolean)
    suspend fun deleteBySource(sourceId: String)
    suspend fun deleteOpenBySource(sourceId: String, fromEpochMillis: Long)
}

interface HistoryRepository {
    fun observeHistory(limit: Int = 100): Flow<List<ReminderHistoryEntry>>
    suspend fun append(entry: ReminderHistoryEntry)
}

interface FamilyLinkRepository {
    fun observeLinkForUser(ownerUserId: String): Flow<FamilyLink?>
    suspend fun getByInviteCode(code: String): FamilyLink?
    suspend fun upsert(link: FamilyLink)
    suspend fun revoke(linkId: String)
}

interface SyncTransport {
    suspend fun push(entityType: String, entityId: String, operation: SyncOperation, payloadJson: String): Result<Unit>
}

interface ContactRepository {
    fun observeContacts(): Flow<List<Contact>>
    suspend fun upsert(contact: Contact)
    suspend fun delete(id: String)
}

interface SyncQueueRepository {
    fun observePending(): Flow<List<SyncQueueItem>>
    suspend fun getPending(): List<SyncQueueItem>
    suspend fun enqueue(item: SyncQueueItem)
    suspend fun remove(id: String)
    suspend fun incrementAttempts(id: String, error: String?)
}
