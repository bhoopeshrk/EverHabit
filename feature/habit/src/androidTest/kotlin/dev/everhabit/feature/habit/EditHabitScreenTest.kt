package dev.everhabit.feature.habit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.everhabit.core.designsystem.theme.EverHabitTheme
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditHabitScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 11, 30)

    @Test
    fun editingNameAndSavingReachCallbacks() {
        var saved = false
        var state by mutableStateOf(
            EditHabitUiState(
                loaded = true,
                name = "Drink water",
                description = "morning glass",
                effectiveFrom = date,
            ),
        )

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                EditHabitScreen(
                    state = state,
                    onNameChange = { state = state.copy(name = it) },
                    onDescriptionChange = { state = state.copy(description = it) },
                    onUseWeekdayScheduleChange = { state = state.copy(useWeekdaySchedule = it) },
                    onToggleWeekday = { day ->
                        state = state.copy(
                            selectedWeekdays = if (day in state.selectedWeekdays) {
                                state.selectedWeekdays - day
                            } else {
                                state.selectedWeekdays + day
                            },
                        )
                    },
                    onSave = { saved = true },
                    onCancel = {},
                )
            }
        }

        compose.onNodeWithText("Drink water").assertIsDisplayed()
        compose.onNodeWithText("morning glass").assertIsDisplayed()
        compose.onNodeWithText("Past history stays with its original schedule.", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Save changes").performClick()
        assertTrue(saved)
    }

    @Test
    fun emptyWeekdaySelectionIssueIsShown() {
        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                EditHabitScreen(
                    state = EditHabitUiState(
                        loaded = true,
                        name = "Gym",
                        useWeekdaySchedule = true,
                        selectedWeekdays = emptySet(),
                        weekdayIssue = true,
                        effectiveFrom = date,
                    ),
                    onNameChange = {},
                    onDescriptionChange = {},
                    onUseWeekdayScheduleChange = {},
                    onToggleWeekday = {},
                    onSave = {},
                    onCancel = {},
                )
            }
        }

        compose.onNodeWithText("Choose at least one weekday.").assertIsDisplayed()
    }

    @Test
    fun weekdayToggleUpdatesSelection() {
        var state by mutableStateOf(
            EditHabitUiState(
                loaded = true,
                name = "Gym",
                useWeekdaySchedule = true,
                selectedWeekdays = setOf(DayOfWeek.MONDAY),
                effectiveFrom = date,
            ),
        )

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                EditHabitScreen(
                    state = state,
                    onNameChange = {},
                    onDescriptionChange = {},
                    onUseWeekdayScheduleChange = {},
                    onToggleWeekday = { day ->
                        state = state.copy(
                            selectedWeekdays = if (day in state.selectedWeekdays) {
                                state.selectedWeekdays - day
                            } else {
                                state.selectedWeekdays + day
                            },
                        )
                    },
                    onSave = {},
                    onCancel = {},
                )
            }
        }

        compose.onNodeWithText("Fri").performClick()
        assertTrue(DayOfWeek.FRIDAY in state.selectedWeekdays)
    }
}
