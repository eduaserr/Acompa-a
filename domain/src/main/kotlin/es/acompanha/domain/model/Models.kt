package es.acompanha.domain.model

import es.acompanha.core.common.UserRole

enum class OccurrenceStatus {
    PENDING,
    DUE,
    COMPLETED,
    SNOOZED,
    MISSED,
}

enum class RecurrenceType {
    ONCE,
    DAILY,
    WEEKLY,
    WEEKDAYS,
    MONTHLY,
}

enum class OccurrenceSourceType {
    REMINDER,
    MEDICATION,
    EVENT,
}

enum class HistoryAction {
    SCHEDULED,
    NOTIFIED,
    CONFIRMED,
    SNOOZED,
    MISSED,
    MODIFIED_BY_FAMILY,
    CREATED,
    UPDATED,
    DELETED,
}

enum class SyncOperation {
    UPSERT,
    DELETE,
}

data class User(
    val id: String,
    val displayName: String,
    val role: UserRole,
    val createdAtEpochMillis: Long,
)

data class FamilyGroup(
    val id: String,
    val name: String,
    val createdAtEpochMillis: Long,
)

data class GroupMember(
    val id: String,
    val groupId: String,
    val userId: String,
    val role: UserRole,
    val joinedAtEpochMillis: Long,
)

data class SelfManagementPermissions(
    val ownerUserId: String,
    val reminders: Boolean = false,
    val medications: Boolean = false,
    val calendar: Boolean = false,
)

data class Reminder(
    val id: String,
    val ownerUserId: String,
    val groupId: String?,
    val title: String,
    val description: String?,
    val scheduledAtEpochMillis: Long,
    val recurrence: RecurrenceType,
    val weekDaysMask: Int,
    val soundKey: String?,
    val isActive: Boolean,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val version: Long,
)

data class Medication(
    val id: String,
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

data class MedicationSchedule(
    val id: String,
    val medicationId: String,
    val timeMinutesFromMidnight: Int,
    val weekDaysMask: Int,
    val isActive: Boolean,
)

data class Event(
    val id: String,
    val ownerUserId: String,
    val groupId: String?,
    val title: String,
    val description: String?,
    val startAtEpochMillis: Long,
    val endAtEpochMillis: Long?,
    val recurrence: RecurrenceType,
    val weekDaysMask: Int,
    val advanceNoticeMinutes: Int?,
    val isActive: Boolean,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val version: Long,
)

data class Occurrence(
    val id: String,
    val sourceType: OccurrenceSourceType,
    val sourceId: String,
    val ownerUserId: String,
    val title: String,
    val scheduledAtEpochMillis: Long,
    val status: OccurrenceStatus,
    val snoozedUntilEpochMillis: Long?,
    val completedAtEpochMillis: Long?,
    val notificationEnabled: Boolean = true,
    val notes: String?,
)

data class ReminderHistoryEntry(
    val id: String,
    val occurrenceId: String?,
    val sourceType: OccurrenceSourceType?,
    val sourceId: String?,
    val action: HistoryAction,
    val actorUserId: String?,
    val detail: String?,
    val createdAtEpochMillis: Long,
)

data class Contact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val notes: String?,
    val createdAtEpochMillis: Long,
)

data class FamilyLink(
    val id: String,
    val elderUserId: String,
    val familyUserId: String,
    val inviteCode: String,
    val status: FamilyLinkStatus,
    val createdAtEpochMillis: Long,
)

enum class FamilyLinkStatus {
    PENDING,
    ACCEPTED,
    REVOKED,
}

data class SyncQueueItem(
    val id: String,
    val entityType: String,
    val entityId: String,
    val operation: SyncOperation,
    val payloadJson: String,
    val createdAtEpochMillis: Long,
    val attempts: Int,
    val lastError: String?,
)
