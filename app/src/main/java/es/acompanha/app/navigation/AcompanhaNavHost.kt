package es.acompanha.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import es.acompanha.app.ui.RoleSelectScreen
import es.acompanha.core.navigation.PlaceholderScreen
import es.acompanha.core.navigation.Routes
import es.acompanha.feature.family.FamilyHomeRoute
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
    NavHost(
        navController = navController,
        startDestination = Routes.ROLE_SELECT,
        modifier = modifier,
    ) {
        composable(Routes.ROLE_SELECT) {
            RoleSelectScreen(
                onElderSelected = {
                    navController.navigate(Routes.ELDER_HOME) {
                        popUpTo(Routes.ROLE_SELECT) { inclusive = false }
                    }
                },
                onFamilySelected = {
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
                onOpenCalendar = {
                    navController.navigate(Routes.calendar(editable = false))
                },
                onOpenVoice = {
                    navController.navigate(Routes.VOICE)
                },
                onChangeRole = {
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
                    navController.navigate(Routes.REMINDERS)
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
                onOpenLink = {
                    navController.navigate(Routes.placeholder("Vincular persona"))
                },
                onChangeRole = {
                    navController.navigate(Routes.ROLE_SELECT) {
                        popUpTo(Routes.ROLE_SELECT) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Routes.REMINDERS) {
            ReminderManagementRoute(onBack = { navController.popBackStack() })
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
