package dev.everhabit.feature.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.everhabit.core.designsystem.theme.EverHabitTheme
import dev.everhabit.domain.model.CalendarDay
import dev.everhabit.domain.model.CalendarOccurrence
import dev.everhabit.domain.model.CalendarOccurrenceStatus
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.TrackingType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val habitId = HabitId("h1")
    private val today = LocalDate.of(2026, 1, 14)
    private val habit = Habit(
        id = habitId,
        name = "Drink water",
        trackingType = TrackingType.BINARY,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    private fun content(month: YearMonth = YearMonth.of(2026, 1)) =
        CalendarUiState.Content(
            month = month,
            today = today,
            habits = listOf(habit),
            days = (1..month.lengthOfMonth()).map { day ->
                val date = month.atDay(day)
                val occurrence = when (date) {
                    LocalDate.of(2026, 1, 5) ->
                        CalendarOccurrence(habitId, CalendarOccurrenceStatus.COMPLETED)
                    LocalDate.of(2026, 1, 7) ->
                        CalendarOccurrence(habitId, CalendarOccurrenceStatus.SKIPPED)
                    LocalDate.of(2026, 1, 9) ->
                        CalendarOccurrence(habitId, CalendarOccurrenceStatus.MISSED)
                    LocalDate.of(2026, 1, 14) ->
                        CalendarOccurrence(habitId, CalendarOccurrenceStatus.NOT_RECORDED_YET)
                    else -> null
                }
                CalendarDay(date = date, occurrences = listOfNotNull(occurrence))
            },
        )

    @Test
    fun monthGridShowsAccessibleDayDescriptions() {
        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                CalendarScreen(state = content(), onBack = {})
            }
        }

        compose.onNodeWithText("January 2026").assertIsDisplayed()
        compose.onNodeWithContentDescription("Monday 5 January 2026: Drink water: Completed")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "Wednesday 14 January 2026: Drink water: Not recorded yet",
        )
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithContentDescription("Tuesday 6 January 2026: No habits scheduled")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun nextMonthButtonInvokesCallback() {
        var state by mutableStateOf(content())

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                CalendarScreen(
                    state = state,
                    onBack = {},
                    onNextMonth = { state = state.copy(month = state.month.plusMonths(1)) },
                )
            }
        }

        compose.onNodeWithContentDescription("Next month").performClick()
        assertEquals(YearMonth.of(2026, 2), state.month)
        compose.onNodeWithText("February 2026").assertIsDisplayed()
    }

    @Test
    fun tappingDayInvokesDaySelected() {
        var selectedDate: LocalDate? = null

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                CalendarScreen(
                    state = content(),
                    onBack = {},
                    onDaySelected = { selectedDate = it },
                )
            }
        }

        compose.onNodeWithContentDescription("Monday 5 January 2026: Drink water: Completed")
            .performScrollTo()
            .performClick()
        assertEquals(LocalDate.of(2026, 1, 5), selectedDate)
    }

    @Test
    fun habitFilterChipInvokesCallback() {
        var selected: HabitId? = habitId // start filtered to habit; clicking All clears below

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                CalendarScreen(
                    state = content(),
                    onBack = {},
                    onHabitSelected = { selected = it },
                )
            }
        }

        compose.onNodeWithText("All habits").performClick()
        assertEquals(null, selected)
        compose.onNodeWithText("Drink water").performClick()
        assertEquals(habitId, selected)
    }
}
