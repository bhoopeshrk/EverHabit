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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.everhabit.core.designsystem.component.BentoCard
import dev.everhabit.core.designsystem.component.EverHabitButton
import dev.everhabit.core.designsystem.component.SectionLabel
import dev.everhabit.core.designsystem.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val LongDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

@Composable
fun CreateHabitRoute(
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CreateHabitViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    CreateHabitScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onStartDateChange = viewModel::onStartDateChange,
        onUseWeekdayScheduleChange = viewModel::onUseWeekdayScheduleChange,
        onToggleWeekday = viewModel::onToggleWeekday,
        onSave = viewModel::onSave,
        onCancel = onCancel,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateHabitScreen(
    state: CreateHabitUiState,
    onNameChange: (String) -> Unit,
    onStartDateChange: (LocalDate) -> Unit,
    onUseWeekdayScheduleChange: (Boolean) -> Unit,
    onToggleWeekday: (DayOfWeek) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }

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
                text = "New habit",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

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

        BentoCard {
            SectionLabel("Tracking")
            Text(
                text = "Binary",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(Spacing.xs))
            SectionLabel("Schedule")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                FilterChip(
                    selected = !state.useWeekdaySchedule,
                    onClick = { onUseWeekdayScheduleChange(false) },
                    label = { Text("Daily") },
                    modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                )
                FilterChip(
                    selected = state.useWeekdaySchedule,
                    onClick = { onUseWeekdayScheduleChange(true) },
                    label = { Text("Weekdays") },
                    modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                )
            }
            if (state.useWeekdaySchedule) {
                Spacer(Modifier.height(Spacing.xs))
                DayOfWeek.entries.chunked(4).forEach { rowDays ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        rowDays.forEach { day ->
                            FilterChip(
                                selected = day in state.selectedWeekdays,
                                onClick = { onToggleWeekday(day) },
                                label = {
                                    Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
                                },
                                modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                            )
                        }
                    }
                    Spacer(Modifier.height(Spacing.xs))
                }
                if (state.weekdayIssue) {
                    Text(
                        text = "Choose at least one weekday.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        BentoCard {
            SectionLabel("Start date")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = state.startDate.format(LongDateFormat),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                ) {
                    Text("Change")
                }
            }
        }

        if (state.saveFailed) {
            Text(
                text = "Could not save the habit. Nothing was changed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        EverHabitButton(
            text = if (state.saving) "Saving…" else "Save habit",
            onClick = onSave,
            enabled = !state.saving,
        )
    }

    if (showDatePicker) {
        // Material 3 date pickers represent the selection as UTC midnight of the chosen day.
        // Converting with epoch days avoids introducing a timezone shift into a local date.
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.startDate.toEpochDay() * 86_400_000L,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onStartDateChange(LocalDate.ofEpochDay(millis / 86_400_000L))
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
