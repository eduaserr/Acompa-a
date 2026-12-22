package es.acompanha.domain.scheduler

import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.MedicationSchedule
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceSourceType
import es.acompanha.domain.model.OccurrenceStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class MedicationOccurrenceGenerator(
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val horizonDays: Long = 30,
) {
    fun generate(
        medication: Medication,
        schedules: List<MedicationSchedule>,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): List<Occurrence> {
        if (!medication.isActive || schedules.isEmpty()) return emptyList()
        val nowDate = Instant.ofEpochMilli(nowEpochMillis).atZone(zoneId).toLocalDate()
        val firstDate = maxOf(LocalDate.ofEpochDay(medication.startDateEpochDay), nowDate)
        val lastDate = minOf(
            medication.endDateEpochDay?.let(LocalDate::ofEpochDay) ?: nowDate.plusDays(horizonDays),
            nowDate.plusDays(horizonDays),
        )
        if (lastDate.isBefore(firstDate)) return emptyList()

        val occurrences = mutableListOf<Occurrence>()
        schedules.filter { it.isActive && it.timeMinutesFromMidnight in 0..1439 }.forEach { schedule ->
            var date = firstDate
            while (!date.isAfter(lastDate)) {
                val selected = schedule.weekDaysMask == 0 ||
                    OccurrenceGenerator.isDaySelected(schedule.weekDaysMask, date.dayOfWeek.value)
                if (selected) {
                    val time = LocalTime.of(
                        schedule.timeMinutesFromMidnight / 60,
                        schedule.timeMinutesFromMidnight % 60,
                    )
                    val scheduledAt = date.atTime(time).atZone(zoneId).toInstant().toEpochMilli()
                    if (scheduledAt >= nowEpochMillis) {
                        occurrences += Occurrence(
                            id = OccurrenceGenerator.occurrenceId(medication.id, scheduledAt),
                            sourceType = OccurrenceSourceType.MEDICATION,
                            sourceId = medication.id,
                            ownerUserId = medication.ownerUserId,
                            title = medication.name,
                            scheduledAtEpochMillis = scheduledAt,
                            status = OccurrenceStatus.PENDING,
                            snoozedUntilEpochMillis = null,
                            completedAtEpochMillis = null,
                            notes = medication.instructions ?: medication.description,
                        )
                    }
                }
                date = date.plusDays(1)
            }
        }
        return occurrences.distinctBy { it.id }.sortedBy { it.scheduledAtEpochMillis }
    }
}