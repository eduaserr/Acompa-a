package es.acompanha.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import es.acompanha.data.local.entity.ReminderEntity
import es.acompanha.data.local.entity.MedicationEntity
import es.acompanha.data.local.entity.MedicationScheduleEntity
import es.acompanha.data.local.entity.UserEntity
import es.acompanha.data.local.entity.EventEntity
import es.acompanha.domain.model.RecurrenceType
import es.acompanha.data.repository.ReminderRepositoryImpl
import es.acompanha.data.repository.MedicationRepositoryImpl
import es.acompanha.data.repository.EventRepositoryImpl
import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.MedicationSchedule
import es.acompanha.domain.model.Event
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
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

    @Test
    fun medicationSchedulesCanBeReplacedAndActiveMedicationQueried() = runBlocking {
        database.userDao().upsert(
            UserEntity("elder", "Usuario", "ELDER", 1),
        )
        database.medicationDao().upsert(
            MedicationEntity(
                id = "med-1",
                ownerUserId = "elder",
                groupId = null,
                name = "Vitamina",
                description = null,
                instructions = "Con agua",
                startDateEpochDay = 20_000,
                endDateEpochDay = null,
                isActive = true,
                createdAtEpochMillis = 1,
                updatedAtEpochMillis = 1,
                version = 1,
            ),
        )
        val dao = database.medicationDao()
        dao.upsertSchedules(
            listOf(
                MedicationScheduleEntity("s1", "med-1", 540, 127, true),
                MedicationScheduleEntity("s2", "med-1", 1_200, 127, true),
            ),
        )

        dao.deleteSchedules("med-1")
        dao.upsertSchedules(listOf(MedicationScheduleEntity("s3", "med-1", 600, 62, true)))

        assertEquals(listOf("med-1"), dao.getActive().map { it.id })
        assertEquals(listOf(600), dao.getSchedules("med-1").map { it.timeMinutesFromMidnight })
    }

    @Test
    fun addedActivitiesRemainAvailableAfterReopeningSection() = runBlocking {
        database.userDao().upsert(UserEntity("elder", "Usuario", "ELDER", 1))
        val reminderRepository = ReminderRepositoryImpl(database.reminderDao(), database, database.syncQueueDao())
        val medicationRepository = MedicationRepositoryImpl(database.medicationDao(), database, database.syncQueueDao())
        val eventRepository = EventRepositoryImpl(database.eventDao(), database, database.syncQueueDao())

        reminderRepository.upsert(
            es.acompanha.domain.model.Reminder("r1", "elder", null, "Llamar", null, 3_000, es.acompanha.domain.model.RecurrenceType.ONCE, 0, null, true, 1, 1, 1),
        )
        medicationRepository.upsertMedication(
            Medication("m1", "elder", null, "Vitamina", null, "Con agua", 20_000, null, true, 1, 1, 1),
        )
        medicationRepository.replaceSchedules(
            "m1",
            listOf(MedicationSchedule("ms1", "m1", 540, 127, true)),
        )
        eventRepository.upsert(
            Event("e1", "elder", null, "Visita", null, 4_000, null, es.acompanha.domain.model.RecurrenceType.ONCE, 0, 30, true, 1, 1, 1),
        )

        assertEquals(listOf("Llamar"), reminderRepository.observeReminders("elder").first().map { it.title })
        assertEquals(listOf("Vitamina"), medicationRepository.observeMedications("elder").first().map { it.name })
        assertEquals(listOf("Visita"), eventRepository.observeEvents("elder").first().map { it.title })
        assertEquals(listOf(540), database.medicationDao().getSchedules("m1").map { it.timeMinutesFromMidnight })
    }

    @Test
    fun reminderMutationAndOutboxAreCommittedTogetherAndLatestOperationWins() = runBlocking {
        database.userDao().upsert(UserEntity("elder", "Usuario", "ELDER", 1))
        val repository = ReminderRepositoryImpl(
            database.reminderDao(),
            database,
            database.syncQueueDao(),
        )
        val reminder = es.acompanha.domain.model.Reminder(
            id = "r-sync",
            ownerUserId = "elder",
            groupId = null,
            title = "Llamar a Ana",
            description = null,
            scheduledAtEpochMillis = 2_000,
            recurrence = es.acompanha.domain.model.RecurrenceType.ONCE,
            weekDaysMask = 0,
            soundKey = null,
            isActive = true,
            createdAtEpochMillis = 1,
            updatedAtEpochMillis = 1,
            version = 1,
        )

        repository.upsert(reminder)
        val upsert = database.syncQueueDao().observePending().first().single()
        assertEquals("UPSERT", upsert.operation)
        assertEquals("Llamar a Ana", JSONObject(upsert.payloadJson).getString("title"))

        repository.delete(reminder.id)
        val delete = database.syncQueueDao().observePending().first().single()
        assertEquals(upsert.id, delete.id)
        assertEquals("DELETE", delete.operation)
        assertEquals("r-sync", JSONObject(delete.payloadJson).getString("id"))
    }
}
