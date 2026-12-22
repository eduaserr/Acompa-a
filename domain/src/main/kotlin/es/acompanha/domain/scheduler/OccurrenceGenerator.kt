package es.acompanha.domain.scheduler

import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceSourceType
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.RecurrenceType
import es.acompanha.domain.model.Reminder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Genera ocurrencias individuales a partir de una definición de recordatorio.
 * No programa alarmas; eso corresponde a ReminderScheduler (capa Android).
 */
class OccurrenceGenerator(
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val horizonDays: Long = 30,
) {

    fun generate(
        reminder: Reminder,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): List<Occurrence> {
        if (!reminder.isActive) return emptyList()

        val start = Instant.ofEpochMilli(reminder.scheduledAtEpochMillis).atZone(zoneId)
        val time = start.toLocalTime()
        val horizonEnd = Instant.ofEpochMilli(nowEpochMillis)
            .atZone(zoneId)
            .toLocalDate()
            .plusDays(horizonDays)

        val dates = when (reminder.recurrence) {
            RecurrenceType.ONCE -> listOf(start.toLocalDate())
            RecurrenceType.DAILY -> datesFrom(start.toLocalDate(), horizonEnd) { true }
            RecurrenceType.WEEKLY -> datesFrom(start.toLocalDate(), horizonEnd) {
                it.dayOfWeek == start.dayOfWeek
            }
            RecurrenceType.WEEKDAYS -> {
                val mask = if (reminder.weekDaysMask == 0) DEFAULT_WEEKDAYS_MASK else reminder.weekDaysMask
                datesFrom(start.toLocalDate(), horizonEnd) { date ->
                    isDaySelected(mask, date.dayOfWeek.value)
                }
            }
            RecurrenceType.MONTHLY -> datesFrom(start.toLocalDate(), horizonEnd) {
                it.dayOfMonth == start.dayOfMonth
            }
        }

        return dates.mapNotNull { date ->
            val dateTime = LocalDateTime.of(date, time)
            val millis = dateTime.atZone(zoneId).toInstant().toEpochMilli()
            // Skip past occurrences except the original ONCE if still useful for history UI;
            // alarms only care about future/pending.
            if (millis < nowEpochMillis && reminder.recurrence != RecurrenceType.ONCE) {
                return@mapNotNull null
            }
            if (millis < nowEpochMillis - PAST_ONCE_GRACE_MS) {
                return@mapNotNull null
            }
            Occurrence(
                id = occurrenceId(reminder.id, millis),
                sourceType = OccurrenceSourceType.REMINDER,
                sourceId = reminder.id,
                ownerUserId = reminder.ownerUserId,
                title = reminder.title,
                scheduledAtEpochMillis = millis,
                status = OccurrenceStatus.PENDING,
                snoozedUntilEpochMillis = null,
                completedAtEpochMillis = null,
                notes = reminder.description,
            )
        }.distinctBy { it.scheduledAtEpochMillis }
    }

    private fun datesFrom(
        from: LocalDate,
        to: LocalDate,
        predicate: (LocalDate) -> Boolean,
    ): List<LocalDate> {
        val result = mutableListOf<LocalDate>()
        var cursor = from
        while (!cursor.isAfter(to)) {
            if (predicate(cursor)) result += cursor
            cursor = cursor.plusDays(1)
        }
        return result
    }

    companion object {
        /** Lun–Vie: bits 0..4 (ISO dayOfWeek 1..5). */
        const val DEFAULT_WEEKDAYS_MASK = 0b0011111

        /** Permite mostrar un ONCE recién creado unos minutos en el pasado. */
        private const val PAST_ONCE_GRACE_MS = 60_000L

        fun occurrenceId(reminderId: String, scheduledAtEpochMillis: Long): String =
            "occ-$reminderId-$scheduledAtEpochMillis"

        fun isDaySelected(mask: Int, isoDayOfWeek: Int): Boolean {
            val bit = isoDayOfWeek - 1 // Monday=0 ... Sunday=6
            return mask and (1 shl bit) != 0
        }

        fun toggleDay(mask: Int, isoDayOfWeek: Int): Int {
            val bit = isoDayOfWeek - 1
            return mask xor (1 shl bit)
        }
    }
}
