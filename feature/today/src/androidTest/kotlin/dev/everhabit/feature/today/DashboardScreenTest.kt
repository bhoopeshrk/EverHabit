package dev.everhabit.feature.today

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.everhabit.core.designsystem.theme.EverHabitTheme
import dev.everhabit.domain.model.CheckIn
import dev.everhabit.domain.model.CheckInId
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.TodayHabit
import dev.everhabit.domain.model.TrackingType
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DashboardScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 11, 30)

    @Test
    fun emptyStateOffersCreation() {
        var created = false
        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                DashboardScreen(
                    state = DashboardUiState.Empty(date),
                    onCreateHabit = { created = true },
                    onOpenHabit = {},
                    onToggle = {},
                )
            }
        }

        compose.onNodeWithText("No habits yet").assertIsDisplayed()
        compose.onNodeWithText("Create a habit").performClick()
        assertTrue(created)
    }

    @Test
    fun completeAndUndoUseTheSameRow() {
        val openHabit = todayHabit("h1", "Drink water", settled = false)
        var toggled: TodayHabit? = null

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                DashboardScreen(
                    state = DashboardUiState.Content(
                        date = date,
                        habits = listOf(openHabit),
                        settledCount = 0,
                    ),
                    onCreateHabit = {},
                    onOpenHabit = {},
                    onToggle = { toggled = it },
                )
            }
        }

        compose.onNodeWithText("0 of 1 settled").assertIsDisplayed()
        compose.onNodeWithText("Complete", useUnmergedTree = true).performClick()
        assertEquals(openHabit, toggled)
    }

    @Test
    fun settledHabitShowsUndoAndStatusText() {
        val settled = todayHabit("h1", "Drink water", settled = true)

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                DashboardScreen(
                    state = DashboardUiState.Content(date, listOf(settled), settledCount = 1),
                    onCreateHabit = {},
                    onOpenHabit = {},
                    onToggle = {},
                )
            }
        }

        compose.onNodeWithText("1 of 1 settled").assertIsDisplayed()
        compose.onNodeWithText("Settled", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Undo", useUnmergedTree = true).assertIsDisplayed()
    }

    private fun todayHabit(id: String, name: String, settled: Boolean): TodayHabit {
        val habitId = HabitId(id)
        val instant = Instant.parse("2026-11-30T08:00:00Z")
        return TodayHabit(
            habit = Habit(
                id = habitId,
                name = name,
                trackingType = TrackingType.BINARY,
                createdAt = instant,
                updatedAt = instant,
            ),
            schedule = HabitSchedule(
                id = ScheduleId("s1"),
                habitId = habitId,
                recurrence = Recurrence.Daily,
                effectiveFrom = date.minusDays(1),
            ),
            checkIn = if (settled) {
                CheckIn(
                    id = CheckInId("c1"),
                    habitId = habitId,
                    scheduleId = ScheduleId("s1"),
                    occurrenceDate = date,
                    status = CheckInStatus.COMPLETED,
                    createdAt = instant,
                    updatedAt = instant,
                )
            } else {
                null
            },
        )
    }
}
