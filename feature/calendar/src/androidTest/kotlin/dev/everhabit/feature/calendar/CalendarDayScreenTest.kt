package dev.everhabit.feature.calendar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarDayScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val habitId = HabitId("h1")
    private val habit = Habit(
        id = habitId,
        name = "Drink water",
        trackingType = TrackingType.BINARY,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    @Test
    fun scheduledOccurrencesAreShownAndOpenHabitDetails() {
        var opened: HabitId? = null
        val date = LocalDate.of(2026, 1, 5)

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                CalendarDayScreen(
                    state = CalendarDayUiState.Content(
                        date = date,
                        day = CalendarDay(
                            date = date,
                            occurrences = listOf(
                                CalendarOccurrence(habitId, CalendarOccurrenceStatus.COMPLETED),
                            ),
                        ),
                        habits = listOf(habit),
                    ),
                    onBack = {},
                    onOpenHabit = { opened = it },
                )
            }
        }

        compose.onNodeWithText("Monday 5 January 2026").assertIsDisplayed()
        compose.onNodeWithText("Drink water").assertIsDisplayed()
        compose.onNodeWithText("Completed").assertIsDisplayed()
        compose.onNodeWithContentDescription("Drink water: Completed. Open habit details")
            .performClick()
        assertEquals(habitId, opened)
    }

    @Test
    fun missedOccurrenceOffersCompleteAndSkipActions() {
        var completedId: HabitId? = null
        var skippedId: HabitId? = null
        val date = LocalDate.of(2026, 1, 9)

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                CalendarDayScreen(
                    state = CalendarDayUiState.Content(
                        date = date,
                        day = CalendarDay(
                            date = date,
                            occurrences = listOf(
                                CalendarOccurrence(habitId, CalendarOccurrenceStatus.MISSED),
                            ),
                        ),
                        habits = listOf(habit),
                    ),
                    onBack = {},
                    onComplete = { completedId = it },
                    onSkip = { skippedId = it },
                )
            }
        }

        compose.onNodeWithText("Mark completed").performClick()
        assertEquals(habitId, completedId)
        compose.onNodeWithText("Skip").performClick()
        assertEquals(habitId, skippedId)
    }

    @Test
    fun futureOccurrenceOffersNoEditActions() {
        val date = LocalDate.of(2026, 1, 16)

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                CalendarDayScreen(
                    state = CalendarDayUiState.Content(
                        date = date,
                        day = CalendarDay(
                            date = date,
                            occurrences = listOf(
                                CalendarOccurrence(
                                    habitId,
                                    CalendarOccurrenceStatus.SCHEDULED_FUTURE,
                                ),
                            ),
                        ),
                        habits = listOf(habit),
                    ),
                    onBack = {},
                )
            }
        }

        compose.onNodeWithText("Scheduled").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Complete").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Skip").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Undo").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun nonScheduledDateShowsNeutralEmptyState() {
        val date = LocalDate.of(2026, 1, 6)

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                CalendarDayScreen(
                    state = CalendarDayUiState.Content(
                        date = date,
                        day = CalendarDay(date = date, occurrences = emptyList()),
                        habits = listOf(habit),
                    ),
                    onBack = {},
                )
            }
        }

        compose.onNodeWithText("No habits scheduled on this date.").assertIsDisplayed()
        assertTrue(
            compose.onAllNodesWithText("Missed").fetchSemanticsNodes().isEmpty(),
        )
    }
}
