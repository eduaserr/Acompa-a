package es.acompanha.domain.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {
    private val parser = VoiceCommandParser()

    @Test
    fun parsesTodayAndNextCommands() {
        assertTrue(parser.parse("¿Qué tengo que hacer hoy?") is VoiceCommand.ListToday)
        assertTrue(parser.parse("¿Qué me toca ahora?") is VoiceCommand.NextActivity)
    }

    @Test
    fun confirmsMedicationAndParsesSnooze() {
        assertTrue(parser.parse("Ya he tomado la medicación") is VoiceCommand.ConfirmMedication)
        assertEquals(VoiceCommand.Snooze(10), parser.parse("Recuérdamelo dentro de diez minutos"))
        assertEquals(VoiceCommand.Snooze(15), parser.parse("Posponer 15 minutos"))
    }

    @Test
    fun ambiguousTextRemainsUnknown() {
        assertTrue(parser.parse("Quizás mañana por la tarde") is VoiceCommand.Unknown)
    }
}
