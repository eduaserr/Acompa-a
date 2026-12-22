package es.acompanha.domain.usecase

import es.acompanha.domain.model.HistoryAction
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.RecurrenceType
import es.acompanha.domain.model.Reminder
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.repository.HistoryRepository
import es.acompanha.domain.repository.OccurrenceRepository
import es.acompanha.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class UpsertReminderUseCaseTest {

    @Test
    fun upsert_createsReminderOccurrenceAndHistory() = runBlocking {
        val reminders = FakeReminderRepository()
        val occurrences = FakeOccurrenceRepository()
        val history = FakeHistoryRepository()
        val useCase = UpsertReminderUseCase(reminders, occurrences, history)

        val reminder = Reminder(
            id = "r1",
            ownerUserId = "local-user-elder",
            groupId = null,
            title = "Beber agua",
            description = null,
            scheduledAtEpochMillis = 1_700_000_000_000,
            recurrence = RecurrenceType.ONCE,
            weekDaysMask = 0,
            soundKey = null,
            isActive = true,
            createdAtEpochMillis = 1,
            updatedAtEpochMillis = 1,
            version = 1,
        )

        useCase(reminder, actorUserId = "local-user-family")

        assertNotNull(reminders.getReminder("r1"))
        assertNotNull(occurrences.getOccurrence("occ-r1"))
        assertEquals(OccurrenceStatus.PENDING, occurrences.getOccurrence("occ-r1")!!.status)
        assertEquals(HistoryAction.CREATED, history.entries.single().action)
    }
}

private class FakeReminderRepository : ReminderRepository {
    private val store = mutableMapOf<String, Reminder>()

    override fun observeReminders(ownerUserId: String): Flow<List<Reminder>> =
        MutableStateFlow(store.values.filter { it.ownerUserId == ownerUserId })

    override suspend fun getReminder(id: String): Reminder? = store[id]

    override suspend fun upsert(reminder: Reminder) {
        store[reminder.id] = reminder
    }

    override suspend fun delete(id: String) {
        store.remove(id)
    }
}

private class FakeOccurrenceRepository : OccurrenceRepository {
    private val store = mutableMapOf<String, Occurrence>()

    override fun observeForDay(
        ownerUserId: String,
        dayStartMillis: Long,
        dayEndMillis: Long,
    ): Flow<List<Occurrence>> = flowOf(store.values.toList())

    override fun observeNext(ownerUserId: String, fromEpochMillis: Long): Flow<Occurrence?> =
        flowOf(store.values.minByOrNull { it.scheduledAtEpochMillis })

    override suspend fun getOccurrence(id: String): Occurrence? = store[id]

    override suspend fun upsert(occurrence: Occurrence) {
        store[occurrence.id] = occurrence
    }

    override suspend fun updateStatus(
        id: String,
        status: OccurrenceStatus,
        completedAtEpochMillis: Long?,
    ) {
        store[id] = store.getValue(id).copy(
            status = status,
            completedAtEpochMillis = completedAtEpochMillis,
        )
    }

    override suspend fun deleteBySource(sourceId: String) {
        store.entries.removeIf { it.value.sourceId == sourceId }
    }
}

private class FakeHistoryRepository : HistoryRepository {
    val entries = mutableListOf<ReminderHistoryEntry>()

    override fun observeHistory(limit: Int): Flow<List<ReminderHistoryEntry>> =
        MutableStateFlow(entries.take(limit))

    override suspend fun append(entry: ReminderHistoryEntry) {
        entries += entry
    }
}
