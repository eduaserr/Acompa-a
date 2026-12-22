package es.acompanha.domain.scheduler

import es.acompanha.domain.model.RecurrenceType
import es.acompanha.domain.model.Reminder
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OccurrenceGeneratorTest {

    private val zone = ZoneOffset.UTC
    private val generator = OccurrenceGenerator(zoneId = zone, horizonDays = 8)

    @Test
    fun weekly_generatesSameWeekdayWithinHorizon() {
        val reminder = reminder(
            date = LocalDate.parse("2026-12-21"),
            recurrence = RecurrenceType.WEEKLY,
        )
        val now = LocalDate.parse("2026-12-21").atTime(8, 0).toInstant(zone).toEpochMilli()

        val dates = generator.generate(reminder, now).map { it.scheduledAtEpochMillis }
            .map { java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }

        assertEquals(listOf(LocalDate.parse("2026-12-21"), LocalDate.parse("2026-12-28")), dates)
    }

    @Test
    fun selectedWeekdaysExcludePastTimeAndUnselectedDays() {
        val reminder = reminder(
            date = LocalDate.parse("2026-12-21"),
            recurrence = RecurrenceType.WEEKDAYS,
            weekDaysMask = (1 shl 1) or (1 shl 3),
        )
        val now = LocalDate.parse("2026-12-22").atTime(10, 0).toInstant(zone).toEpochMilli()

        val dates = generator.generate(reminder, now).map { it.scheduledAtEpochMillis }
            .map { java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }

        assertEquals(listOf(LocalDate.parse("2026-12-24"), LocalDate.parse("2026-12-29")), dates)
    }

    @Test
    fun inactiveReminderGeneratesNoOccurrences() {
        val reminder = reminder(
            date = LocalDate.parse("2026-12-21"),
            recurrence = RecurrenceType.DAILY,
        ).copy(isActive = false)
        val now = LocalDate.parse("2026-12-20").atTime(8, 0).toInstant(zone).toEpochMilli()

        assertTrue(generator.generate(reminder, now).isEmpty())
    }

    private fun reminder(
        date: LocalDate,
        recurrence: RecurrenceType,
        weekDaysMask: Int = 0,
    ) = Reminder(
        id = "reminder-1",
        ownerUserId = "elder-1",
        groupId = null,
        title = "Beber agua",
        description = null,
        scheduledAtEpochMillis = date.atTime(LocalTime.of(9, 0)).toInstant(zone).toEpochMilli(),
        recurrence = recurrence,
        weekDaysMask = weekDaysMask,
        soundKey = null,
        isActive = true,
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0,
        version = 1,
    )
}