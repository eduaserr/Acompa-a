package es.acompanha.domain.scheduler

import es.acompanha.domain.model.Event
import es.acompanha.domain.model.RecurrenceType
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class EventOccurrenceGeneratorTest {
    private val zone = ZoneOffset.UTC
    private val generator = EventOccurrenceGenerator(zone, horizonDays = 14)

    @Test
    fun dailyEventUsesAdvanceNoticeAndSkipsPastNotifications() {
        val date = LocalDate.parse("2026-12-22")
        val event = Event(
            id = "event-1",
            ownerUserId = "elder-1",
            groupId = null,
            title = "Visita",
            description = "Centro de salud",
            startAtEpochMillis = date.atTime(10, 0).toInstant(zone).toEpochMilli(),
            endAtEpochMillis = null,
            recurrence = RecurrenceType.DAILY,
            weekDaysMask = 0,
            advanceNoticeMinutes = 30,
            isActive = true,
            createdAtEpochMillis = 0,
            updatedAtEpochMillis = 0,
            version = 1,
        )
        val now = date.atTime(9, 45).toInstant(zone).toEpochMilli()

        val generated = generator.generate(event, now)

        assertEquals(14, generated.size)
        assertEquals(date.plusDays(1).atTime(9, 30).toInstant(zone).toEpochMilli(), generated.first().scheduledAtEpochMillis)
    }
}