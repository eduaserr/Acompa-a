package es.acompanha.domain.scheduler

import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.MedicationSchedule
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MedicationOccurrenceGeneratorTest {
    private val zone = ZoneOffset.UTC
    private val generator = MedicationOccurrenceGenerator(zone, horizonDays = 7)

    @Test
    fun generatesOnlySelectedFutureDosesWithinMedicationDates() {
        val medication = medication(start = LocalDate.parse("2026-12-21"))
        val schedule = MedicationSchedule("s1", medication.id, 9 * 60, (1 shl 1) or (1 shl 3), true)
        val now = LocalDate.parse("2026-12-22").atTime(10, 0).toInstant(zone).toEpochMilli()

        val generated = generator.generate(medication, listOf(schedule), now)

        assertEquals(2, generated.size)
        assertTrue(generated.all { it.scheduledAtEpochMillis > now })
    }

    @Test
    fun inactiveMedicationDoesNotGenerateDoses() {
        assertTrue(
            generator.generate(
                medication(LocalDate.parse("2026-12-22")).copy(isActive = false),
                listOf(MedicationSchedule("s1", "med-1", 540, 0, true)),
                0,
            ).isEmpty(),
        )
    }

    private fun medication(start: LocalDate) = Medication(
        id = "med-1",
        ownerUserId = "elder-1",
        groupId = null,
        name = "Vitamina",
        description = null,
        instructions = "Con agua",
        startDateEpochDay = start.toEpochDay(),
        endDateEpochDay = start.plusDays(14).toEpochDay(),
        isActive = true,
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0,
        version = 1,
    )
}