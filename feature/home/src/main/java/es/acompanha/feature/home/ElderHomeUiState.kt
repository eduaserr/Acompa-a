package es.acompanha.feature.home

data class ElderHomeUiState(
    val greeting: String = "",
    val formattedDate: String = "",
    val nextReminderTitle: String = "Sin recordatorios todavía",
    val nextReminderTime: String = "—",
    val todayActivities: List<String> = emptyList(),
)
