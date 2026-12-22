package es.acompanha.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import es.acompanha.data.local.entity.EventEntity
import es.acompanha.data.local.entity.AutonomyPermissionsEntity
import es.acompanha.data.local.entity.ContactEntity
import es.acompanha.data.local.entity.FamilyLinkEntity
import es.acompanha.data.local.entity.FamilyGroupEntity
import es.acompanha.data.local.entity.GroupMemberEntity
import es.acompanha.data.local.entity.MedicationEntity
import es.acompanha.data.local.entity.MedicationScheduleEntity
import es.acompanha.data.local.entity.OccurrenceEntity
import es.acompanha.data.local.entity.ReminderEntity
import es.acompanha.data.local.entity.ReminderHistoryEntity
import es.acompanha.data.local.entity.SyncQueueEntity
import es.acompanha.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyLinkDao {
    @Query("SELECT * FROM family_links WHERE elderUserId = :ownerUserId OR familyUserId = :ownerUserId ORDER BY createdAtEpochMillis DESC LIMIT 1")
    fun observeForUser(ownerUserId: String): Flow<FamilyLinkEntity?>

    @Query("SELECT * FROM family_links WHERE inviteCode = :code LIMIT 1")
    suspend fun getByInviteCode(code: String): FamilyLinkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FamilyLinkEntity)

    @Query("UPDATE family_links SET status = 'REVOKED' WHERE id = :linkId")
    suspend fun revoke(linkId: String)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY displayName ASC")
    fun observeAll(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserEntity)
}

@Dao
interface FamilyDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(entity: FamilyGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(entity: GroupMemberEntity)

    @Query("SELECT * FROM group_members WHERE groupId = :groupId")
    suspend fun getMembers(groupId: String): List<GroupMemberEntity>
}

@Dao
interface AutonomyDao {
    @Query("SELECT * FROM autonomy_permissions WHERE ownerUserId = :ownerUserId LIMIT 1")
    fun observe(ownerUserId: String): Flow<AutonomyPermissionsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AutonomyPermissionsEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE ownerUserId = :ownerUserId ORDER BY scheduledAtEpochMillis ASC")
    fun observeByOwner(ownerUserId: String): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE isActive = 1")
    suspend fun getActive(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface MedicationDao {
    @Query("SELECT * FROM medications WHERE ownerUserId = :ownerUserId ORDER BY name ASC")
    fun observeByOwner(ownerUserId: String): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MedicationEntity?

    @Query("SELECT * FROM medications WHERE isActive = 1")
    suspend fun getActive(): List<MedicationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MedicationEntity)

    @Query("DELETE FROM medications WHERE id = :id")
    suspend fun delete(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(entity: MedicationScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedules(entities: List<MedicationScheduleEntity>)

    @Query("SELECT * FROM medication_schedules WHERE medicationId = :medicationId")
    suspend fun getSchedules(medicationId: String): List<MedicationScheduleEntity>

    @Query("DELETE FROM medication_schedules WHERE id = :id")
    suspend fun deleteSchedule(id: String)

    @Query("DELETE FROM medication_schedules WHERE medicationId = :medicationId")
    suspend fun deleteSchedules(medicationId: String)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE ownerUserId = :ownerUserId ORDER BY startAtEpochMillis ASC")
    fun observeByOwner(ownerUserId: String): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EventEntity?

    @Query("SELECT * FROM events WHERE isActive = 1")
    suspend fun getActive(): List<EventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EventEntity)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface OccurrenceDao {
    @Query(
        """
        SELECT * FROM occurrences
        WHERE ownerUserId = :ownerUserId
          AND scheduledAtEpochMillis >= :dayStartMillis
          AND scheduledAtEpochMillis < :dayEndMillis
        ORDER BY scheduledAtEpochMillis ASC
        """,
    )
    fun observeForDay(
        ownerUserId: String,
        dayStartMillis: Long,
        dayEndMillis: Long,
    ): Flow<List<OccurrenceEntity>>

    @Query(
        """
        SELECT * FROM occurrences
        WHERE ownerUserId = :ownerUserId
          AND status IN ('PENDING', 'DUE', 'SNOOZED')
          AND scheduledAtEpochMillis >= :fromEpochMillis
        ORDER BY scheduledAtEpochMillis ASC
        LIMIT 1
        """,
    )
    fun observeNext(ownerUserId: String, fromEpochMillis: Long): Flow<OccurrenceEntity?>

    @Query(
        """
        SELECT * FROM occurrences
        WHERE ownerUserId = :ownerUserId
          AND status IN ('PENDING', 'DUE', 'SNOOZED')
          AND scheduledAtEpochMillis >= :fromEpochMillis
        ORDER BY scheduledAtEpochMillis ASC
        """,
    )
    fun observeUpcoming(ownerUserId: String, fromEpochMillis: Long): Flow<List<OccurrenceEntity>>

    @Query("SELECT * FROM occurrences WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): OccurrenceEntity?

    @Query(
        """
        SELECT * FROM occurrences
        WHERE status IN ('PENDING', 'DUE', 'SNOOZED')
          AND scheduledAtEpochMillis >= :fromEpochMillis
        ORDER BY scheduledAtEpochMillis ASC
        """,
    )
    suspend fun getSchedulable(fromEpochMillis: Long): List<OccurrenceEntity>

    @Query(
        """
        SELECT * FROM occurrences
        WHERE sourceId = :sourceId
          AND status IN ('PENDING', 'DUE', 'SNOOZED')
        """,
    )
    suspend fun getOpenBySource(sourceId: String): List<OccurrenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OccurrenceEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun upsertAll(entities: List<OccurrenceEntity>)

    @Query(
        """
        UPDATE occurrences
        SET status = :status, completedAtEpochMillis = :completedAtEpochMillis
        WHERE id = :id
        """,
    )
    suspend fun updateStatus(id: String, status: String, completedAtEpochMillis: Long?)

    @Query("UPDATE occurrences SET notificationEnabled = :enabled WHERE id = :id")
    suspend fun setNotificationEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM occurrences WHERE sourceId = :sourceId")
    suspend fun deleteBySource(sourceId: String)

    @Query(
        """
        DELETE FROM occurrences
        WHERE sourceId = :sourceId
          AND status IN ('PENDING', 'DUE', 'SNOOZED')
          AND scheduledAtEpochMillis >= :fromEpochMillis
        """,
    )
    suspend fun deleteOpenBySource(sourceId: String, fromEpochMillis: Long)
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ContactEntity)

    @Query("DELETE FROM contacts WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM reminder_history ORDER BY createdAtEpochMillis DESC LIMIT :limit")
    fun observe(limit: Int): Flow<List<ReminderHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ReminderHistoryEntity)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue ORDER BY createdAtEpochMillis ASC")
    fun observePending(): Flow<List<SyncQueueEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(entity: SyncQueueEntity)

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun remove(id: String)

    @Query(
        """
        UPDATE sync_queue
        SET attempts = attempts + 1, lastError = :error
        WHERE id = :id
        """,
    )
    suspend fun incrementAttempts(id: String, error: String?)
}
