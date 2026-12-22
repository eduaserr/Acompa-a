package es.acompanha.data.repository

import es.acompanha.data.local.dao.SyncQueueDao
import es.acompanha.data.local.entity.SyncQueueEntity
import es.acompanha.domain.model.SyncOperation
import es.acompanha.domain.model.Event
import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.MedicationSchedule
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.Reminder
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.model.SelfManagementPermissions
import org.json.JSONArray
import org.json.JSONObject

internal suspend fun SyncQueueDao.enqueueChange(
    entityType: String,
    entityId: String,
    operation: SyncOperation,
    payload: JSONObject,
) {
    enqueue(
        SyncQueueEntity(
            id = "$entityType:$entityId",
            entityType = entityType,
            entityId = entityId,
            operation = operation.name,
            payloadJson = payload.toString(),
            createdAtEpochMillis = System.currentTimeMillis(),
            attempts = 0,
            lastError = null,
        ),
    )
}

internal fun deletedPayload(id: String): JSONObject = JSONObject().put("id", id)

internal fun Reminder.toSyncJson() = JSONObject()
    .put("id", id)
    .put("ownerUserId", ownerUserId)
    .put("groupId", groupId ?: JSONObject.NULL)
    .put("title", title)
    .put("description", description ?: JSONObject.NULL)
    .put("scheduledAtEpochMillis", scheduledAtEpochMillis)
    .put("recurrence", recurrence.name)
    .put("weekDaysMask", weekDaysMask)
    .put("soundKey", soundKey ?: JSONObject.NULL)
    .put("isActive", isActive)
    .put("createdAtEpochMillis", createdAtEpochMillis)
    .put("updatedAtEpochMillis", updatedAtEpochMillis)
    .put("version", version)

internal fun Medication.toSyncJson(schedules: List<MedicationSchedule>) = JSONObject()
    .put("id", id)
    .put("ownerUserId", ownerUserId)
    .put("groupId", groupId ?: JSONObject.NULL)
    .put("name", name)
    .put("description", description ?: JSONObject.NULL)
    .put("instructions", instructions ?: JSONObject.NULL)
    .put("startDateEpochDay", startDateEpochDay)
    .put("endDateEpochDay", endDateEpochDay ?: JSONObject.NULL)
    .put("isActive", isActive)
    .put("createdAtEpochMillis", createdAtEpochMillis)
    .put("updatedAtEpochMillis", updatedAtEpochMillis)
    .put("version", version)
    .put("schedules", JSONArray().also { array ->
        schedules.forEach { schedule ->
            array.put(
                JSONObject()
                    .put("id", schedule.id)
                    .put("timeMinutesFromMidnight", schedule.timeMinutesFromMidnight)
                    .put("weekDaysMask", schedule.weekDaysMask)
                    .put("isActive", schedule.isActive),
            )
        }
    })

internal fun Event.toSyncJson() = JSONObject()
    .put("id", id)
    .put("ownerUserId", ownerUserId)
    .put("groupId", groupId ?: JSONObject.NULL)
    .put("title", title)
    .put("description", description ?: JSONObject.NULL)
    .put("startAtEpochMillis", startAtEpochMillis)
    .put("endAtEpochMillis", endAtEpochMillis ?: JSONObject.NULL)
    .put("recurrence", recurrence.name)
    .put("weekDaysMask", weekDaysMask)
    .put("advanceNoticeMinutes", advanceNoticeMinutes ?: JSONObject.NULL)
    .put("isActive", isActive)
    .put("createdAtEpochMillis", createdAtEpochMillis)
    .put("updatedAtEpochMillis", updatedAtEpochMillis)
    .put("version", version)

internal fun Occurrence.toSyncJson() = JSONObject()
    .put("id", id)
    .put("sourceType", sourceType.name)
    .put("sourceId", sourceId)
    .put("ownerUserId", ownerUserId)
    .put("title", title)
    .put("scheduledAtEpochMillis", scheduledAtEpochMillis)
    .put("status", status.name)
    .put("snoozedUntilEpochMillis", snoozedUntilEpochMillis ?: JSONObject.NULL)
    .put("completedAtEpochMillis", completedAtEpochMillis ?: JSONObject.NULL)
    .put("notificationEnabled", notificationEnabled)
    .put("notes", notes ?: JSONObject.NULL)

internal fun ReminderHistoryEntry.toSyncJson() = JSONObject()
    .put("id", id)
    .put("occurrenceId", occurrenceId ?: JSONObject.NULL)
    .put("sourceType", sourceType?.name ?: JSONObject.NULL)
    .put("sourceId", sourceId ?: JSONObject.NULL)
    .put("action", action.name)
    .put("actorUserId", actorUserId ?: JSONObject.NULL)
    .put("detail", detail ?: JSONObject.NULL)
    .put("createdAtEpochMillis", createdAtEpochMillis)

internal fun SelfManagementPermissions.toSyncJson() = JSONObject()
    .put("ownerUserId", ownerUserId)
    .put("reminders", reminders)
    .put("medications", medications)
    .put("calendar", calendar)
