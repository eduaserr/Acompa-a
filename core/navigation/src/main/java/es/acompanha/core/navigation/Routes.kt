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
    const val REMINDERS = "reminders/{familyMode}"
    const val MEDICATIONS = "medications/{editable}"
    const val CALENDAR = "calendar/{editable}"
    const val HISTORY = "history"
    const val VOICE = "voice"
    const val AUTONOMY_SETTINGS = "autonomy_settings"
    const val FAMILY_LINK = "family_link"
    const val CONTACTS = "contacts"

    const val PLACEHOLDER_WITH_TITLE = "placeholder/{title}"

    fun medications(editable: Boolean): String = "medications/$editable"

    fun reminders(familyMode: Boolean): String = "reminders/$familyMode"

    fun calendar(editable: Boolean): String = "calendar/$editable"

    fun placeholder(title: String): String = "placeholder/${Uri.encode(title)}"
}
