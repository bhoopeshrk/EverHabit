package dev.everhabit.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.everhabit.core.designsystem.theme.EverHabitTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun toleranceOptionInvokesCallback() {
        var selected: Int? = null

        compose.setContent {
            EverHabitTheme(darkTheme = true) {
                SettingsScreen(
                    state = SettingsUiState(tolerance = 1, loading = false),
                    onBack = {},
                    onToleranceSelected = { selected = it },
                )
            }
        }

        compose.onNodeWithText("Streak tolerance").assertIsDisplayed()
        compose.onNodeWithText("1 missed occurrence").assertIsDisplayed()
        compose.onNodeWithText("2 missed occurrences").performClick()
        assertEquals(2, selected)
    }
}
