package es.acompanha.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import es.acompanha.data.local.entity.ReminderEntity
import es.acompanha.data.local.entity.UserEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReminderDaoTest {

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
    fun upsertAndObserveReminder() = runBlocking {
        database.userDao().upsert(
            UserEntity(
                id = "u1",
                displayName = "Usuario",
                role = "ELDER",
                createdAtEpochMillis = 1,
            ),
        )
        database.reminderDao().upsert(
            ReminderEntity(
                id = "r1",
                ownerUserId = "u1",
                groupId = null,
                title = "Tomar pastilla",
                description = null,
                scheduledAtEpochMillis = 1000,
                recurrence = "ONCE",
                weekDaysMask = 0,
                soundKey = null,
                isActive = true,
                createdAtEpochMillis = 1,
                updatedAtEpochMillis = 1,
                version = 1,
            ),
        )

        val reminders = database.reminderDao().observeByOwner("u1").first()
        assertEquals(1, reminders.size)
        assertEquals("Tomar pastilla", reminders.first().title)
    }
}
