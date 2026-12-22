package es.acompanha.domain.voice

sealed interface VoiceCommand {
    data object ListToday : VoiceCommand
    data object NextActivity : VoiceCommand
    data object ConfirmMedication : VoiceCommand
    data class Snooze(val minutes: Int) : VoiceCommand
    data class CreateEvent(val title: String) : VoiceCommand
    data class CreateMedication(val name: String) : VoiceCommand
    data object ConfirmPending : VoiceCommand
    data class Unknown(val transcript: String) : VoiceCommand
}

class VoiceCommandParser {
    fun parse(transcript: String): VoiceCommand {
        val text = transcript.trim().lowercase()
        if (text.isBlank()) return VoiceCommand.Unknown(transcript)
        if (text in setOf("qué tengo que hacer hoy", "que tengo que hacer hoy", "qué tengo hoy", "que tengo hoy") ||
            (text.contains("hoy") && text.contains("que tengo") || text.contains("qué tengo") ||
                text.contains("agenda de hoy"))) {
            return VoiceCommand.ListToday
        }
        if (text.contains("qué me toca") || text.contains("que me toca") ||
            text.contains("siguiente actividad") || text.contains("próxima actividad") ||
            text.contains("proxima actividad")) {
            return VoiceCommand.NextActivity
        }
        if (text.contains("ya he tomado") || text.contains("tomado la medicación") ||
            text.contains("tomado la medicacion") || text.contains("he tomado") ||
            text.contains("medicación tomada") || text.contains("medicacion tomada")) {
            return VoiceCommand.ConfirmMedication
        }
        val snoozeMatch = Regex("(?:dentro de|posponer|recuérdame|recuerdame).*?(\\d+)\\s*(?:minuto|minutos)").find(text)
        if (snoozeMatch != null) {
            val minutes = snoozeMatch.groupValues[1].toIntOrNull()
            if (minutes != null && minutes in 1..120) return VoiceCommand.Snooze(minutes)
        }
        if (text == "confirmar" || text.startsWith("sí confirma") || text.startsWith("si confirma") ||
            text == "confirmo" || text == "adelante") {
            return VoiceCommand.ConfirmPending
        }
        val medicationMatch = Regex("(?:añade|agrega|programa|crea).*?(?:medicamento|medicina).*?(?:llamado|nombre)?\\s*[,:]?\\s*(.+?)\\s*(?:mañana|hoy|a las|todos los)?").find(text)
        if (medicationMatch != null) {
            val name = medicationMatch.groupValues[1].trim().replace(Regex("[.,;]$"), "")
            if (name.isNotBlank()) return VoiceCommand.CreateMedication(name)
        }
        val eventMatch = Regex("(?:añade|agrega|programa|crea).*?(?:evento|cita|visita|actividad).*?(?:llamada|llamado|nombre)?\\s*[,:]?\\s*(.+?)\\s*(?:mañana|hoy|a las|todos los)?").find(text)
        if (eventMatch != null) {
            val title = eventMatch.groupValues[1].trim().replace(Regex("[.,;]$"), "")
            if (title.isNotBlank()) return VoiceCommand.CreateEvent(title)
        }
        if (text.contains("diez minutos") || text.contains("10 minutos")) {
            return VoiceCommand.Snooze(10)
        }
        return VoiceCommand.Unknown(transcript)
    }
}
