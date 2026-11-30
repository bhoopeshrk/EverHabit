package dev.everhabit.feature.habit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.everhabit.core.designsystem.theme.EverHabitTheme
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CreateHabitScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 11, 30)

    @Test
    fun blankNameIssueIsShownInline() {
        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                CreateHabitScreen(
                    state = CreateHabitUiState(
                        name = "",
                        nameIssue = CreateHabitUiState.NameIssue.BLANK,
                        startDate = date,
                    ),
                    onNameChange = {},
                    onStartDateChange = {},
                    onSave = {},
                    onCancel = {},
                )
            }
        }

        compose.onNodeWithText("Give your habit a name to continue.").assertIsDisplayed()
    }

    @Test
    fun typingAndSavingReachTheirCallbacks() {
        var saved = false
        var state by mutableStateOf(CreateHabitUiState(startDate = date))

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                CreateHabitScreen(
                    state = state,
                    onNameChange = { state = state.copy(name = it) },
                    onStartDateChange = { state = state.copy(startDate = it) },
                    onSave = { saved = true },
                    onCancel = {},
                )
            }
        }

        compose.onNodeWithText("Habit name").performTextInput("Drink water")
        compose.onNodeWithText("Drink water").assertIsDisplayed()
        compose.onNodeWithText("Save habit").performClick()
        assertTrue(saved)
    }
}
