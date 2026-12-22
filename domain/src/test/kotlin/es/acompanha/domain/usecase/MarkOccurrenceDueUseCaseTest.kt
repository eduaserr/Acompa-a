package es.acompanha.domain.usecase

import es.acompanha.domain.model.HistoryAction
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceSourceType
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.ReminderHistoryEntry
import es.acompanha.domain.repository.HistoryRepository
import es.acompanha.domain.repository.OccurrenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkOccurrenceDueUseCaseTest {

    @Test
    fun repeatedAlarmDoesNotDuplicateNotificationHistory() = runBlocking {
        val occurrence = testOccurrence(OccurrenceStatus.PENDING)
        val occurrenceRepository = DueOccurrenceRepository(occurrence)
        val historyRepository = DueHistoryRepository()
        val useCase = MarkOccurrenceDueUseCase(occurrenceRepository, historyRepository)

        assertTrue(useCase("occ-1"))
        assertFalse(useCase("occ-1"))

        assertEquals(OccurrenceStatus.DUE, occurrenceRepository.occurrence.status)
        assertEquals(1, historyRepository.entries.size)
        assertEquals(HistoryAction.NOTIFIED, historyRepository.entries.single().action)
    }

    @Test
    fun confirmationCompletesAnOccurrenceOnlyOnce() = runBlocking {
        val occurrenceRepository = DueOccurrenceRepository(testOccurrence(OccurrenceStatus.DUE))
        val historyRepository = DueHistoryRepository()
        val useCase = ConfirmOccurrenceUseCase(occurrenceRepository, historyRepository)

        assertTrue(useCase("occ-1", actorUserId = "family-1"))
        assertFalse(useCase("occ-1", actorUserId = "family-1"))

        assertEquals(OccurrenceStatus.COMPLETED, occurrenceRepository.occurrence.status)
        assertEquals(1, historyRepository.entries.size)
        assertEquals(HistoryAction.CONFIRMED, historyRepository.entries.single().action)
    }

    @Test
    fun snoozeOnlyAppliesToDueOccurrences() = runBlocking {
        val occurrenceRepository = DueOccurrenceRepository(testOccurrence(OccurrenceStatus.DUE))
        val historyRepository = DueHistoryRepository()
        val useCase = SnoozeOccurrenceUseCase(occurrenceRepository, historyRepository)

        assertTrue(useCase("occ-1", snoozeMinutes = 10, actorUserId = null))
        assertFalse(useCase("occ-1", snoozeMinutes = 10, actorUserId = null))

        assertEquals(OccurrenceStatus.SNOOZED, occurrenceRepository.occurrence.status)
        assertEquals(1, historyRepository.entries.size)
        assertEquals(HistoryAction.SNOOZED, historyRepository.entries.single().action)
    }
}

private fun testOccurrence(status: OccurrenceStatus) = Occurrence(
    id = "occ-1",
    sourceType = OccurrenceSourceType.REMINDER,
    sourceId = "reminder-1",
    ownerUserId = "elder-1",
    title = "Beber agua",
    scheduledAtEpochMillis = 1,
    status = status,
    snoozedUntilEpochMillis = null,
    completedAtEpochMillis = null,
    notes = null,
)

private class DueOccurrenceRepository(
    initialOccurrence: Occurrence,
) : OccurrenceRepository {
    var occurrence = initialOccurrence

    override fun observeForDay(
        ownerUserId: String,
        dayStartMillis: Long,
        dayEndMillis: Long,
    ): Flow<List<Occurrence>> = emptyFlow()

    override fun observeNext(ownerUserId: String, fromEpochMillis: Long): Flow<Occurrence?> = emptyFlow()

    override fun observeUpcoming(ownerUserId: String, fromEpochMillis: Long): Flow<List<Occurrence>> = emptyFlow()

    override suspend fun setNotificationEnabled(id: String, enabled: Boolean) {
        occurrence = occurrence.copy(notificationEnabled = enabled)
    }

    override suspend fun getOccurrence(id: String): Occurrence? = occurrence.takeIf { it.id == id }

    override suspend fun getSchedulable(fromEpochMillis: Long): List<Occurrence> = emptyList()

    override suspend fun getOpenBySource(sourceId: String): List<Occurrence> = emptyList()

    override suspend fun upsert(occurrence: Occurrence) {
        this.occurrence = occurrence
    }

    override suspend fun upsertAll(occurrences: List<Occurrence>) = Unit

    override suspend fun updateStatus(
        id: String,
        status: OccurrenceStatus,
        completedAtEpochMillis: Long?,
    ) {
        occurrence = occurrence.copy(status = status, completedAtEpochMillis = completedAtEpochMillis)
    }

    override suspend fun deleteBySource(sourceId: String) = Unit

    override suspend fun deleteOpenBySource(sourceId: String, fromEpochMillis: Long) = Unit
}

private class DueHistoryRepository : HistoryRepository {
    val entries = mutableListOf<ReminderHistoryEntry>()

    override fun observeHistory(limit: Int): Flow<List<ReminderHistoryEntry>> = emptyFlow()

    override suspend fun append(entry: ReminderHistoryEntry) {
        entries += entry
    }
}