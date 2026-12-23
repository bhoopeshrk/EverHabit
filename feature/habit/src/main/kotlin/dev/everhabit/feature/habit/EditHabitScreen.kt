package dev.everhabit.feature.habit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.everhabit.core.designsystem.component.BentoCard
import dev.everhabit.core.designsystem.component.EverHabitButton
import dev.everhabit.core.designsystem.component.SectionLabel
import dev.everhabit.core.designsystem.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val EditDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

@Composable
fun EditHabitRoute(
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditHabitViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    EditHabitScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onUseWeekdayScheduleChange = viewModel::onUseWeekdayScheduleChange,
        onToggleWeekday = viewModel::onToggleWeekday,
        onSave = viewModel::onSave,
        onCancel = onCancel,
        modifier = modifier,
    )
}

@Composable
fun EditHabitScreen(
    state: EditHabitUiState,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onUseWeekdayScheduleChange: (Boolean) -> Unit,
    onToggleWeekday: (DayOfWeek) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenMargin, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
            ) {
                Text("Cancel")
            }
            Text(
                text = "Edit habit",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        if (!state.loaded) {
            CircularProgressIndicator()
        } else {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Habit name") },
                isError = state.nameIssue != null,
                supportingText = {
                    when (state.nameIssue) {
                        CreateHabitUiState.NameIssue.BLANK ->
                            Text("Give your habit a name to continue.")
                        CreateHabitUiState.NameIssue.TOO_LONG ->
                            Text("Use 120 characters or fewer.")
                        null -> Text("For example: Drink water")
                    }
                },
                singleLine = true,
            )

            OutlinedTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Description (optional)") },
                singleLine = true,
            )

            BentoCard {
                SectionLabel("Tracking")
                Text(
                    text = state.trackingLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(Spacing.xs))
                SchedulePicker(
                    useWeekdaySchedule = state.useWeekdaySchedule,
                    selectedWeekdays = state.selectedWeekdays,
                    onUseWeekdayScheduleChange = onUseWeekdayScheduleChange,
                    onToggleWeekday = onToggleWeekday,
                    weekdayIssue = state.weekdayIssue,
                )
            }

            BentoCard {
                SectionLabel("Applies from")
                Text(
                    text = state.effectiveFrom.format(EditDateFormat),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = "Schedule changes apply from today. Past history stays with its original schedule.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (state.saveFailed) {
                Text(
                    text = "Could not save the changes. Nothing was changed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            EverHabitButton(
                text = if (state.saving) "Saving…" else "Save changes",
                onClick = onSave,
                enabled = !state.saving,
            )
        }
    }
}
