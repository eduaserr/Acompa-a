package es.acompanha.core.navigation

import android.net.Uri

/**
 * Rutas de navegación de Sprint 1.
 * Las rutas marcadas como placeholder se sustituirán por features reales en sprints posteriores.
 */
object Routes {
    const val ROLE_SELECT = "role_select"
    const val ELDER_HOME = "elder_home"
    const val FAMILY_HOME = "family_home"
    const val REMINDERS = "reminders"

    const val PLACEHOLDER_WITH_TITLE = "placeholder/{title}"

    fun placeholder(title: String): String = "placeholder/${Uri.encode(title)}"
}
