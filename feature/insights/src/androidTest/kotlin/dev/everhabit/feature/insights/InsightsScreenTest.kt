package dev.everhabit.feature.insights

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.everhabit.core.designsystem.theme.EverHabitTheme
import dev.everhabit.domain.model.CompletionRate
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitInsight
import dev.everhabit.domain.model.InsightsOverview
import dev.everhabit.domain.model.StreakResult
import dev.everhabit.domain.model.TrackingType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InsightsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun habitInsightShowsStreakAndPeriodRates() {
        val habit = Habit(
            id = HabitId("h1"),
            name = "Drink water",
            trackingType = TrackingType.BINARY,
            createdAt = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
        )
        val overview = InsightsOverview(
            asOfDate = LocalDate.of(2026, 11, 30),
            weekStart = LocalDate.of(2026, 11, 30),
            weekEnd = LocalDate.of(2026, 12, 6),
            month = YearMonth.of(2026, 11),
            habits = listOf(
                HabitInsight(
                    habit = habit,
                    streak = StreakResult(
                        currentStreak = 2,
                        longestStreak = 2,
                        toleratedMissesRemaining = 1,
                        lastCompletedDate = LocalDate.of(2026, 11, 24),
                        isCurrentlyActive = true,
                    ),
                    completionRate = CompletionRate(
                        completed = 2,
                        missed = 4,
                        skipped = 1,
                        rate = 2.0 / 6.0,
                    ),
                    weekly = CompletionRate(completed = 0, missed = 0, skipped = 0, rate = null),
                    monthly = CompletionRate(
                        completed = 2,
                        missed = 4,
                        skipped = 1,
                        rate = 2.0 / 6.0,
                    ),
                ),
            ),
        )

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                InsightsScreen(state = InsightsUiState.Content(overview), onBack = {})
            }
        }

        compose.onNodeWithText("This week: 30 Nov – 6 Dec (Monday to Sunday), through today.")
            .assertIsDisplayed()
        compose.onNodeWithText("Drink water").assertIsDisplayed()
        compose.onNodeWithText("Current streak: 2").assertIsDisplayed()
        compose.onNodeWithText("All time completion rate: 33% (2 of 6 settled)")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("This week: not enough history yet").assertIsDisplayed()
        compose.onNodeWithText("This month completion rate: 33% (2 of 6 settled)")
            .assertIsDisplayed()
    }

    @Test
    fun emptyInsightsShowNeutralEmptyState() {
        val overview = InsightsOverview(
            asOfDate = LocalDate.of(2026, 11, 30),
            weekStart = LocalDate.of(2026, 11, 30),
            weekEnd = LocalDate.of(2026, 12, 6),
            month = YearMonth.of(2026, 11),
            habits = emptyList(),
        )

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                InsightsScreen(state = InsightsUiState.Content(overview), onBack = {})
            }
        }

        compose.onNodeWithText("No habits yet").assertIsDisplayed()
    }
}
