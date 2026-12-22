package es.acompanha.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import es.acompanha.data.local.entity.OccurrenceEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OccurrenceDaoTest {

    private lateinit var database: AcompanhaDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AcompanhaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun schedulableAndRegenerationQueriesPreservePastAndCompletedOccurrences() = runBlocking {
        val dao = database.occurrenceDao()
        dao.upsertAll(
            listOf(
                occurrence("past", "PENDING", 500),
                occurrence("future", "PENDING", 1_500),
                occurrence("completed", "COMPLETED", 2_000),
            ),
        )

        assertEquals(listOf("future"), dao.getSchedulable(1_000).map { it.id })
        assertEquals(2, dao.getOpenBySource("reminder-1").size)

        dao.deleteOpenBySource("reminder-1", 1_000)

        assertEquals(listOf("past"), dao.getOpenBySource("reminder-1").map { it.id })
        assertNotNull(dao.getById("completed"))
    }

    private fun occurrence(id: String, status: String, scheduledAt: Long) = OccurrenceEntity(
        id = id,
        sourceType = "REMINDER",
        sourceId = "reminder-1",
        ownerUserId = "elder-1",
        title = "Beber agua",
        scheduledAtEpochMillis = scheduledAt,
        status = status,
        snoozedUntilEpochMillis = null,
        completedAtEpochMillis = null,
        notes = null,
    )
}