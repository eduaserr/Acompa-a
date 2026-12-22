package es.acompanha.data.mapper

import es.acompanha.core.common.UserRole
import es.acompanha.data.local.entity.EventEntity
import es.acompanha.data.local.entity.AutonomyPermissionsEntity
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
import es.acompanha.data.local.entity.ContactEntity
import es.acompanha.domain.model.Event
import es.acompanha.domain.model.SelfManagementPermissions
import es.acompanha.domain.model.FamilyLink
import es.acompanha.domain.model.FamilyLinkStatus
import es.acompanha.domain.model.FamilyGroup
import es.acompanha.domain.model.GroupMember
import es.acompanha.domain.model.HistoryAction
import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.MedicationSchedule
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceSourceType
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.RecurrenceType
import es.acompanha.domain.model.Reminder
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.model.SyncOperation
import es.acompanha.domain.model.SyncQueueItem
import es.acompanha.domain.model.User
import es.acompanha.domain.model.Contact

fun UserEntity.toDomain() = User(
    id = id,
    displayName = displayName,
    role = UserRole.valueOf(role),
    createdAtEpochMillis = createdAtEpochMillis,
)

fun User.toEntity() = UserEntity(
    id = id,
    displayName = displayName,
    role = role.name,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun FamilyGroupEntity.toDomain() = FamilyGroup(
    id = id,
    name = name,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun FamilyGroup.toEntity() = FamilyGroupEntity(
    id = id,
    name = name,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun GroupMemberEntity.toDomain() = GroupMember(
    id = id,
    groupId = groupId,
    userId = userId,
    role = UserRole.valueOf(role),
    joinedAtEpochMillis = joinedAtEpochMillis,
)

fun GroupMember.toEntity() = GroupMemberEntity(
    id = id,
    groupId = groupId,
    userId = userId,
    role = role.name,
    joinedAtEpochMillis = joinedAtEpochMillis,
)

fun FamilyLinkEntity.toDomain() = FamilyLink(
    id = id,
    elderUserId = elderUserId,
    familyUserId = familyUserId,
    inviteCode = inviteCode,
    status = FamilyLinkStatus.valueOf(status),
    createdAtEpochMillis = createdAtEpochMillis,
)

fun FamilyLink.toEntity() = FamilyLinkEntity(
    id = id,
    elderUserId = elderUserId,
    familyUserId = familyUserId,
    inviteCode = inviteCode,
    status = status.name,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun AutonomyPermissionsEntity.toDomain() = SelfManagementPermissions(
    ownerUserId = ownerUserId,
    reminders = reminders,
    medications = medications,
    calendar = calendar,
)

fun SelfManagementPermissions.toEntity() = AutonomyPermissionsEntity(
    ownerUserId = ownerUserId,
    reminders = reminders,
    medications = medications,
    calendar = calendar,
)

fun ReminderEntity.toDomain() = Reminder(
    id = id,
    ownerUserId = ownerUserId,
    groupId = groupId,
    title = title,
    description = description,
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    recurrence = RecurrenceType.valueOf(recurrence),
    weekDaysMask = weekDaysMask,
    soundKey = soundKey,
    isActive = isActive,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    version = version,
)

fun Reminder.toEntity() = ReminderEntity(
    id = id,
    ownerUserId = ownerUserId,
    groupId = groupId,
    title = title,
    description = description,
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    recurrence = recurrence.name,
    weekDaysMask = weekDaysMask,
    soundKey = soundKey,
    isActive = isActive,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    version = version,
)

fun MedicationEntity.toDomain() = Medication(
    id = id,
    ownerUserId = ownerUserId,
    groupId = groupId,
    name = name,
    description = description,
    instructions = instructions,
    startDateEpochDay = startDateEpochDay,
    endDateEpochDay = endDateEpochDay,
    isActive = isActive,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    version = version,
)

fun Medication.toEntity() = MedicationEntity(
    id = id,
    ownerUserId = ownerUserId,
    groupId = groupId,
    name = name,
    description = description,
    instructions = instructions,
    startDateEpochDay = startDateEpochDay,
    endDateEpochDay = endDateEpochDay,
    isActive = isActive,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    version = version,
)

fun MedicationScheduleEntity.toDomain() = MedicationSchedule(
    id = id,
    medicationId = medicationId,
    timeMinutesFromMidnight = timeMinutesFromMidnight,
    weekDaysMask = weekDaysMask,
    isActive = isActive,
)

fun MedicationSchedule.toEntity() = MedicationScheduleEntity(
    id = id,
    medicationId = medicationId,
    timeMinutesFromMidnight = timeMinutesFromMidnight,
    weekDaysMask = weekDaysMask,
    isActive = isActive,
)

fun EventEntity.toDomain() = Event(
    id = id,
    ownerUserId = ownerUserId,
    groupId = groupId,
    title = title,
    description = description,
    startAtEpochMillis = startAtEpochMillis,
    endAtEpochMillis = endAtEpochMillis,
    recurrence = RecurrenceType.valueOf(recurrence),
    weekDaysMask = weekDaysMask,
    advanceNoticeMinutes = advanceNoticeMinutes,
    isActive = isActive,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    version = version,
)

fun Event.toEntity() = EventEntity(
    id = id,
    ownerUserId = ownerUserId,
    groupId = groupId,
    title = title,
    description = description,
    startAtEpochMillis = startAtEpochMillis,
    endAtEpochMillis = endAtEpochMillis,
    recurrence = recurrence.name,
    weekDaysMask = weekDaysMask,
    advanceNoticeMinutes = advanceNoticeMinutes,
    isActive = isActive,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    version = version,
)

fun OccurrenceEntity.toDomain() = Occurrence(
    id = id,
    sourceType = OccurrenceSourceType.valueOf(sourceType),
    sourceId = sourceId,
    ownerUserId = ownerUserId,
    title = title,
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    status = OccurrenceStatus.valueOf(status),
    snoozedUntilEpochMillis = snoozedUntilEpochMillis,
    completedAtEpochMillis = completedAtEpochMillis,
    notes = notes,
)

fun Occurrence.toEntity() = OccurrenceEntity(
    id = id,
    sourceType = sourceType.name,
    sourceId = sourceId,
    ownerUserId = ownerUserId,
    title = title,
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    status = status.name,
    snoozedUntilEpochMillis = snoozedUntilEpochMillis,
    completedAtEpochMillis = completedAtEpochMillis,
    notificationEnabled = notificationEnabled,
    notes = notes,
)

fun ContactEntity.toDomain() = Contact(
    id = id,
    name = name,
    phoneNumber = phoneNumber,
    notes = notes,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun Contact.toEntity() = ContactEntity(
    id = id,
    name = name,
    phoneNumber = phoneNumber,
    notes = notes,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun ReminderHistoryEntity.toDomain() = ReminderHistoryEntry(
    id = id,
    occurrenceId = occurrenceId,
    sourceType = sourceType?.let(OccurrenceSourceType::valueOf),
    sourceId = sourceId,
    action = HistoryAction.valueOf(action),
    actorUserId = actorUserId,
    detail = detail,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun ReminderHistoryEntry.toEntity() = ReminderHistoryEntity(
    id = id,
    occurrenceId = occurrenceId,
    sourceType = sourceType?.name,
    sourceId = sourceId,
    action = action.name,
    actorUserId = actorUserId,
    detail = detail,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun SyncQueueEntity.toDomain() = SyncQueueItem(
    id = id,
    entityType = entityType,
    entityId = entityId,
    operation = SyncOperation.valueOf(operation),
    payloadJson = payloadJson,
    createdAtEpochMillis = createdAtEpochMillis,
    attempts = attempts,
    lastError = lastError,
)

fun SyncQueueItem.toEntity() = SyncQueueEntity(
    id = id,
    entityType = entityType,
    entityId = entityId,
    operation = operation.name,
    payloadJson = payloadJson,
    createdAtEpochMillis = createdAtEpochMillis,
    attempts = attempts,
    lastError = lastError,
)
