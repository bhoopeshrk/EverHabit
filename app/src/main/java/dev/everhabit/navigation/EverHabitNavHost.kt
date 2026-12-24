package dev.everhabit.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.everhabit.feature.calendar.CalendarDayRoute
import dev.everhabit.feature.calendar.CalendarRoute
import java.time.LocalDate
import dev.everhabit.feature.habit.CreateHabitRoute
import dev.everhabit.feature.insights.InsightsRoute
import dev.everhabit.feature.habit.EditHabitRoute
import dev.everhabit.feature.habit.HabitDetailsRoute
import dev.everhabit.feature.settings.SettingsRoute
import dev.everhabit.feature.today.DashboardRoute

object Destinations {
    const val Dashboard = "dashboard"
    const val CreateHabit = "create"
    const val HabitDetails = "details/{habitId}"
    const val EditHabit = "edit/{habitId}"
    const val Settings = "settings"
    const val Calendar = "calendar"
    const val Insights = "insights"
    const val CalendarDay = "calendar-day/{date}"
    const val HabitIdArgument = "habitId"
    const val DateArgument = "date"

    fun habitDetails(habitId: String): String = "details/$habitId"

    fun calendarDay(date: LocalDate): String = "calendar-day/$date"

    fun editHabit(habitId: String): String = "edit/$habitId"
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
                onOpenCalendar = { navController.navigate(Destinations.Calendar) },
                onOpenInsights = { navController.navigate(Destinations.Insights) },
            )
        }
        composable(Destinations.Settings) {
            SettingsRoute(onBack = { navController.popBackStack() })
        }
        composable(Destinations.Insights) {
            InsightsRoute(onBack = { navController.popBackStack() })
        }
        composable(Destinations.Calendar) {
            CalendarRoute(
                onBack = { navController.popBackStack() },
                onDaySelected = { date ->
                    navController.navigate(Destinations.calendarDay(date))
                },
            )
        }
        composable(
            route = Destinations.CalendarDay,
            arguments = listOf(
                navArgument(Destinations.DateArgument) { type = NavType.StringType },
            ),
        ) {
            CalendarDayRoute(
                onBack = { navController.popBackStack() },
                onOpenHabit = { id ->
                    navController.navigate(Destinations.habitDetails(id.value))
                },
            )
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
        ) { backStackEntry ->
            val habitId = backStackEntry.arguments
                ?.getString(Destinations.HabitIdArgument).orEmpty()
            HabitDetailsRoute(
                onBack = { navController.popBackStack() },
                onEditHabit = {
                    if (habitId.isNotEmpty()) {
                        navController.navigate(Destinations.editHabit(habitId))
                    }
                },
            )
        }
        composable(
            route = Destinations.EditHabit,
            arguments = listOf(
                navArgument(Destinations.HabitIdArgument) { type = NavType.StringType },
            ),
        ) {
            EditHabitRoute(
                onSaved = { navController.popBackStack() },
                onCancel = { navController.popBackStack() },
            )
        }
    }
}
