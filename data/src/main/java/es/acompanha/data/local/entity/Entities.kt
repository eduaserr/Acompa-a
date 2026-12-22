package es.acompanha.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val role: String,
    val createdAtEpochMillis: Long,
)

@Entity(tableName = "family_groups")
data class FamilyGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAtEpochMillis: Long,
)

@Entity(
    tableName = "group_members",
    foreignKeys = [
        ForeignKey(
            entity = FamilyGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("groupId"), Index("userId")],
)
data class GroupMemberEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val userId: String,
    val role: String,
    val joinedAtEpochMillis: Long,
)

@Entity(tableName = "family_links")
data class FamilyLinkEntity(
    @PrimaryKey val id: String,
    val elderUserId: String,
    val familyUserId: String,
    @ColumnInfo(index = true) val inviteCode: String,
    val status: String,
    val createdAtEpochMillis: Long,
)

@Entity(tableName = "autonomy_permissions")
data class AutonomyPermissionsEntity(
    @PrimaryKey val ownerUserId: String,
    @ColumnInfo(defaultValue = "0") val reminders: Boolean = false,
    @ColumnInfo(defaultValue = "0") val medications: Boolean = false,
    @ColumnInfo(defaultValue = "0") val calendar: Boolean = false,
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["ownerUserId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("ownerUserId")],
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val groupId: String?,
    val title: String,
    val description: String?,
    val scheduledAtEpochMillis: Long,
    val recurrence: String,
    val weekDaysMask: Int,
    val soundKey: String?,
    val isActive: Boolean,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val version: Long,
)

@Entity(
    tableName = "medications",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["ownerUserId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("ownerUserId")],
)
data class MedicationEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val groupId: String?,
    val name: String,
    val description: String?,
    val instructions: String?,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long?,
    val isActive: Boolean,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val version: Long,
)

@Entity(
    tableName = "medication_schedules",
    foreignKeys = [
        ForeignKey(
            entity = MedicationEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("medicationId")],
)
data class MedicationScheduleEntity(
    @PrimaryKey val id: String,
    val medicationId: String,
    val timeMinutesFromMidnight: Int,
    val weekDaysMask: Int,
    val isActive: Boolean,
)

@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["ownerUserId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("ownerUserId")],
)
data class EventEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val groupId: String?,
    val title: String,
    val description: String?,
    val startAtEpochMillis: Long,
    val endAtEpochMillis: Long?,
    val recurrence: String,
    val weekDaysMask: Int,
    val advanceNoticeMinutes: Int?,
    val isActive: Boolean,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val version: Long,
)

@Entity(
    tableName = "occurrences",
    indices = [
        Index("ownerUserId"),
        Index("sourceId"),
        Index(value = ["ownerUserId", "scheduledAtEpochMillis"]),
    ],
)
data class OccurrenceEntity(
    @PrimaryKey val id: String,
    val sourceType: String,
    val sourceId: String,
    val ownerUserId: String,
    val title: String,
    val scheduledAtEpochMillis: Long,
    val status: String,
    val snoozedUntilEpochMillis: Long?,
    val completedAtEpochMillis: Long?,
    @ColumnInfo(defaultValue = "1") val notificationEnabled: Boolean = true,
    val notes: String?,
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phoneNumber: String,
    val notes: String?,
    val createdAtEpochMillis: Long,
)

@Entity(tableName = "reminder_history")
data class ReminderHistoryEntity(
    @PrimaryKey val id: String,
    val occurrenceId: String?,
    val sourceType: String?,
    val sourceId: String?,
    val action: String,
    val actorUserId: String?,
    val detail: String?,
    val createdAtEpochMillis: Long,
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val createdAtEpochMillis: Long,
    val attempts: Int,
    val lastError: String?,
)
