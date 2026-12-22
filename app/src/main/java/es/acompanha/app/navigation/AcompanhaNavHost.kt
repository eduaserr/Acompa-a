package es.acompanha.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import es.acompanha.app.ui.RoleSelectScreen
import es.acompanha.core.navigation.PlaceholderScreen
import es.acompanha.core.navigation.Routes
import es.acompanha.feature.family.FamilyHomeRoute
import es.acompanha.feature.family.AutonomySettingsRoute
import es.acompanha.feature.family.FamilyLinkRoute
import es.acompanha.feature.family.ContactsRoute
import es.acompanha.feature.activities.CalendarManagementRoute
import es.acompanha.feature.activities.HistoryRoute
import es.acompanha.feature.activities.MedicationManagementRoute
import es.acompanha.feature.voice.VoiceRoute
import es.acompanha.feature.home.ElderHomeRoute
import es.acompanha.feature.reminders.ReminderManagementRoute

@Composable
fun AcompanhaNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val context = LocalContext.current
    val profilePreferences = remember(context) {
        context.getSharedPreferences("acompanha_profile", android.content.Context.MODE_PRIVATE)
    }
    val savedRole = remember(profilePreferences) { profilePreferences.getString("role", null) }
    val startDestination = when (savedRole) {
        "elder" -> Routes.ELDER_HOME
        "family" -> Routes.FAMILY_HOME
        else -> Routes.ROLE_SELECT
    }
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable(Routes.ROLE_SELECT) {
            RoleSelectScreen(
                onElderSelected = {
                    profilePreferences.edit().putString("role", "elder").apply()
                    navController.navigate(Routes.ELDER_HOME) {
                        popUpTo(Routes.ROLE_SELECT) { inclusive = false }
                    }
                },
                onFamilySelected = {
                    profilePreferences.edit().putString("role", "family").apply()
                    navController.navigate(Routes.FAMILY_HOME) {
                        popUpTo(Routes.ROLE_SELECT) { inclusive = false }
                    }
                },
            )
        }

        composable(Routes.ELDER_HOME) {
            ElderHomeRoute(
                onOpenMedications = {
                    navController.navigate(Routes.medications(editable = false))
                },
                onOpenReminders = {
                    navController.navigate(Routes.reminders(familyMode = false))
                },
                onOpenCalendar = {
                    navController.navigate(Routes.calendar(editable = false))
                },
                onOpenVoice = {
                    navController.navigate(Routes.VOICE)
                },
                onOpenContacts = {
                    navController.navigate(Routes.CONTACTS)
                },
                onChangeRole = {
                    profilePreferences.edit().remove("role").apply()
                    navController.navigate(Routes.ROLE_SELECT) {
                        popUpTo(Routes.ROLE_SELECT) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Routes.FAMILY_HOME) {
            FamilyHomeRoute(
                onOpenReminders = {
                    navController.navigate(Routes.reminders(familyMode = true))
                },
                onOpenMedications = {
                    navController.navigate(Routes.medications(editable = true))
                },
                onOpenCalendar = {
                    navController.navigate(Routes.calendar(editable = true))
                },
                onOpenHistory = {
                    navController.navigate(Routes.HISTORY)
                },
                onOpenContacts = {
                    navController.navigate(Routes.CONTACTS)
                },
                onManageAutonomy = {
                    navController.navigate(Routes.AUTONOMY_SETTINGS)
                },
                onOpenLink = {
                    navController.navigate(Routes.FAMILY_LINK)
                },
                onChangeRole = {
                    profilePreferences.edit().remove("role").apply()
                    navController.navigate(Routes.ROLE_SELECT) {
                        popUpTo(Routes.ROLE_SELECT) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(
            route = Routes.REMINDERS,
            arguments = listOf(navArgument("familyMode") { type = NavType.BoolType }),
        ) { entry ->
            ReminderManagementRoute(
                familyMode = entry.arguments?.getBoolean("familyMode") ?: false,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.CONTACTS) {
            ContactsRoute(
                editable = true,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.FAMILY_LINK) {
            FamilyLinkRoute(onBack = { navController.popBackStack() })
        }

        composable(Routes.AUTONOMY_SETTINGS) {
            AutonomySettingsRoute(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.MEDICATIONS,
            arguments = listOf(navArgument("editable") { type = NavType.BoolType }),
        ) { entry ->
            MedicationManagementRoute(
                editable = entry.arguments?.getBoolean("editable") ?: false,
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.CALENDAR,
            arguments = listOf(navArgument("editable") { type = NavType.BoolType }),
        ) { entry ->
            CalendarManagementRoute(
                editable = entry.arguments?.getBoolean("editable") ?: false,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.HISTORY) {
            HistoryRoute(onBack = { navController.popBackStack() })
        }

        composable(Routes.VOICE) {
            VoiceRoute(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.PLACEHOLDER_WITH_TITLE,
            arguments = listOf(navArgument("title") { type = NavType.StringType }),
        ) { entry ->
            val title = entry.arguments?.getString("title") ?: "Próximamente"
            PlaceholderScreen(
                title = title,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
