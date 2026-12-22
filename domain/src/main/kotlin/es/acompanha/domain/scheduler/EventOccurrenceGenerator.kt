package es.acompanha.domain.scheduler

import es.acompanha.domain.model.Event
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceSourceType
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.RecurrenceType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class EventOccurrenceGenerator(
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val horizonDays: Long = 90,
) {
    fun generate(
        event: Event,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): List<Occurrence> {
        if (!event.isActive) return emptyList()
        val start = Instant.ofEpochMilli(event.startAtEpochMillis).atZone(zoneId)
        val horizonEnd = Instant.ofEpochMilli(nowEpochMillis).atZone(zoneId).toLocalDate()
            .plusDays(horizonDays)
        val dates = when (event.recurrence) {
            RecurrenceType.ONCE -> listOf(start.toLocalDate())
            RecurrenceType.DAILY -> datesFrom(start.toLocalDate(), horizonEnd) { true }
            RecurrenceType.WEEKLY -> datesFrom(start.toLocalDate(), horizonEnd) {
                it.dayOfWeek == start.dayOfWeek
            }
            RecurrenceType.WEEKDAYS -> {
                val mask = if (event.weekDaysMask == 0) OccurrenceGenerator.DEFAULT_WEEKDAYS_MASK
                else event.weekDaysMask
                datesFrom(start.toLocalDate(), horizonEnd) {
                    OccurrenceGenerator.isDaySelected(mask, it.dayOfWeek.value)
                }
            }
            RecurrenceType.MONTHLY -> datesFrom(start.toLocalDate(), horizonEnd) {
                it.dayOfMonth == start.dayOfMonth
            }
        }
        val advanceMillis = event.advanceNoticeMinutes.orZero().coerceAtLeast(0) * 60_000L

        return dates.mapNotNull { date ->
            val eventAt = LocalDateTime.of(date, start.toLocalTime()).atZone(zoneId)
                .toInstant().toEpochMilli()
            val notifyAt = eventAt - advanceMillis
            if (notifyAt < nowEpochMillis) return@mapNotNull null
            Occurrence(
                id = OccurrenceGenerator.occurrenceId(event.id, notifyAt),
                sourceType = OccurrenceSourceType.EVENT,
                sourceId = event.id,
                ownerUserId = event.ownerUserId,
                title = event.title,
                scheduledAtEpochMillis = notifyAt,
                status = OccurrenceStatus.PENDING,
                snoozedUntilEpochMillis = null,
                completedAtEpochMillis = null,
                notes = event.description,
            )
        }.distinctBy { it.id }
    }

    private fun datesFrom(
        from: LocalDate,
        to: LocalDate,
        predicate: (LocalDate) -> Boolean,
    ): List<LocalDate> {
        val result = mutableListOf<LocalDate>()
        var date = from
        while (!date.isAfter(to)) {
            if (predicate(date)) result += date
            date = date.plusDays(1)
        }
        return result
    }

    private fun Int?.orZero(): Int = this ?: 0
}