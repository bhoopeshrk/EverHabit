package dev.everhabit.feature.habit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.everhabit.core.designsystem.theme.EverHabitTheme
import dev.everhabit.domain.model.CheckIn
import dev.everhabit.domain.model.CheckInId
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.CompletionRate
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitDetails
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitProgress
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.StreakPolicy
import dev.everhabit.domain.model.StreakResult
import dev.everhabit.domain.model.TrackingType
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HabitDetailsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 12, 23)

    @Test
    fun skippedHabitShowsProgressAndUndoSkip() {
        var undoClicked = false
        var completeClicked = false
        val progress = HabitProgress(
            streak = StreakResult(
                currentStreak = 2,
                longestStreak = 5,
                toleratedMissesRemaining = 0,
                lastCompletedDate = date.minusDays(1),
                isCurrentlyActive = true,
            ),
            completionRate = CompletionRate(completed = 2, missed = 1, skipped = 1, rate = 2.0 / 3.0),
            policy = StreakPolicy(toleratedMissedOccurrences = 1),
        )

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                HabitDetailsScreen(
                    state = HabitDetailsUiState.Content(
                        details = details(status = CheckInStatus.SKIPPED),
                        date = date,
                        progress = progress,
                    ),
                    onBack = {},
                    onToggle = { completeClicked = true },
                    onSkip = {},
                    onUndo = { undoClicked = true },
                )
            }
        }

        compose.onNodeWithText("Skipped", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Streak preserved", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Current streak: 2", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Longest streak: 5", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("1 of 1 tolerance used", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Completion rate: 67% (2 of 3 settled)", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("1 skipped, excluded from the completion rate", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Undo skip", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("Complete", useUnmergedTree = true).performScrollTo().performClick()
        assertTrue(undoClicked)
        assertTrue(completeClicked)
    }

    @Test
    fun notRecordedHabitCanBeSkipped() {
        var skipClicked = false
        val progress = HabitProgress(
            streak = StreakResult(
                currentStreak = 0,
                longestStreak = 0,
                toleratedMissesRemaining = 0,
                lastCompletedDate = null,
                isCurrentlyActive = false,
            ),
            completionRate = CompletionRate(completed = 0, missed = 0, skipped = 0, rate = null),
            policy = StreakPolicy(toleratedMissedOccurrences = 1),
        )

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                HabitDetailsScreen(
                    state = HabitDetailsUiState.Content(
                        details = details(status = null),
                        date = date,
                        progress = progress,
                    ),
                    onBack = {},
                    onToggle = {},
                    onSkip = { skipClicked = true },
                )
            }
        }

        compose.onNodeWithText("Not recorded yet", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Completion rate: not enough history yet", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Skip today", useUnmergedTree = true).performScrollTo().performClick()
        assertTrue(skipClicked)
    }

    @Test
    fun archivedHabitShowsRestoreInsteadOfCheckInActions() {
        var restored = false

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                HabitDetailsScreen(
                    state = HabitDetailsUiState.Content(
                        details = details(status = null, archived = true),
                        date = date,
                    ),
                    onBack = {},
                    onToggle = {},
                    onRestore = { restored = true },
                )
            }
        }

        compose.onNodeWithText("This habit is archived and hidden from Today. Its history is kept.")
            .assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Mark as settled").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Restore habit").performScrollTo().performClick()
        assertTrue(restored)
    }

    private fun details(status: CheckInStatus?, archived: Boolean = false): HabitDetails {
        val habitId = HabitId("h1")
        val instant = Instant.parse("2026-12-23T08:00:00Z")
        return HabitDetails(
            habit = Habit(
                id = habitId,
                name = "Drink water",
                trackingType = TrackingType.BINARY,
                archived = archived,
                createdAt = instant,
                updatedAt = instant,
            ),
            schedule = HabitSchedule(
                id = ScheduleId("s1"),
                habitId = habitId,
                recurrence = Recurrence.Daily,
                effectiveFrom = date.minusDays(5),
            ),
            checkIn = status?.let { checkInStatus ->
                CheckIn(
                    id = CheckInId("c1"),
                    habitId = habitId,
                    scheduleId = ScheduleId("s1"),
                    occurrenceDate = date,
                    status = checkInStatus,
                    createdAt = instant,
                    updatedAt = instant,
                )
            },
        )
    }
}
