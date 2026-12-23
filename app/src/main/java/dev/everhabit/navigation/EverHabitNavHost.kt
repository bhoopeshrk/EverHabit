package dev.everhabit.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.everhabit.feature.habit.CreateHabitRoute
import dev.everhabit.feature.habit.HabitDetailsRoute
import dev.everhabit.feature.settings.SettingsRoute
import dev.everhabit.feature.today.DashboardRoute

object Destinations {
    const val Dashboard = "dashboard"
    const val CreateHabit = "create"
    const val HabitDetails = "details/{habitId}"
    const val Settings = "settings"
    const val HabitIdArgument = "habitId"

    fun habitDetails(habitId: String): String = "details/$habitId"
}

@Composable
fun EverHabitNavHost(
    navController: NavHostController = rememberNavController(),
) {
    NavHost(navController = navController, startDestination = Destinations.Dashboard) {
        composable(Destinations.Dashboard) {
            DashboardRoute(
                onCreateHabit = { navController.navigate(Destinations.CreateHabit) },
                onOpenHabit = { id -> navController.navigate(Destinations.habitDetails(id.value)) },
                onOpenSettings = { navController.navigate(Destinations.Settings) },
            )
        }
        composable(Destinations.Settings) {
            SettingsRoute(onBack = { navController.popBackStack() })
        }
        composable(Destinations.CreateHabit) {
            CreateHabitRoute(
                onSaved = { navController.popBackStack() },
                onCancel = { navController.popBackStack() },
            )
        }
        composable(
            route = Destinations.HabitDetails,
            arguments = listOf(
                navArgument(Destinations.HabitIdArgument) { type = NavType.StringType },
            ),
        ) {
            HabitDetailsRoute(onBack = { navController.popBackStack() })
        }
    }
}
