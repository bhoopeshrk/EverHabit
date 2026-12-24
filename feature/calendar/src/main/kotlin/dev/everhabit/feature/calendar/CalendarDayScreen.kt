package dev.everhabit.feature.calendar

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.everhabit.core.designsystem.component.BentoCard
import dev.everhabit.core.designsystem.component.SectionLabel
import dev.everhabit.core.designsystem.theme.Spacing
import dev.everhabit.domain.model.CalendarOccurrenceStatus
import dev.everhabit.domain.model.HabitId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DayTitleFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault())

@Composable
fun CalendarDayRoute(
    onBack: () -> Unit,
    onOpenHabit: (HabitId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalendarDayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CalendarDayScreen(
        state = state,
        onBack = onBack,
        onOpenHabit = onOpenHabit,
        onComplete = viewModel::onComplete,
        onSkip = viewModel::onSkip,
        onUndo = viewModel::onUndo,
        modifier = modifier,
    )
}

@Composable
fun CalendarDayScreen(
    state: CalendarDayUiState,
    onBack: () -> Unit,
    onOpenHabit: (HabitId) -> Unit = {},
    onComplete: (HabitId) -> Unit = {},
    onSkip: (HabitId) -> Unit = {},
    onUndo: (HabitId) -> Unit = {},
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
            horizontalArrangement = Arrangement.Start,
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
            ) {
                Text("Back")
            }
            Text(
                text = "Date detail",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        when (state) {
            CalendarDayUiState.Loading -> CircularProgressIndicator()

            is CalendarDayUiState.Error -> BentoCard(
                containerColor = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    text = "Could not load this date",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            is CalendarDayUiState.Content -> {
                Text(
                    text = state.date.format(DayTitleFormat),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (state.actionError != null) {
                    Text(
                        text = state.actionError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (state.day.occurrences.isEmpty()) {
                    BentoCard {
                        SectionLabel("Scheduled habits")
                        Spacer(Modifier.height(Spacing.xxs))
                        Text(
                            text = "No habits scheduled on this date.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(Spacing.xxs))
                        Text(
                            text = "Habits appear here on their scheduled days.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val habitNames = state.habits.associate { it.id to it.name }
                    BentoCard {
                        SectionLabel("Scheduled habits")
                        Spacer(Modifier.height(Spacing.xs))
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            state.day.occurrences.forEach { occurrence ->
                                val habitName = habitNames[occurrence.habitId] ?: "Habit"
                                val label = statusLabel(occurrence.status)
                                Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Spacing.minTouchTarget)
                                        .clickable { onOpenHabit(occurrence.habitId) }
                                        .semantics(mergeDescendants = true) {
                                            contentDescription =
                                                "$habitName: $label. Open habit details"
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusGlyph(status = occurrence.status, glyphSize = 12.dp)
                                    Spacer(Modifier.padding(horizontal = Spacing.xs))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habitName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = "›",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OccurrenceActions(
                                    status = occurrence.status,
                                    onComplete = { onComplete(occurrence.habitId) },
                                    onSkip = { onSkip(occurrence.habitId) },
                                    onUndo = { onUndo(occurrence.habitId) },
                                )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Edit actions for one occurrence. Future occurrences are read-only. */
@Composable
private fun OccurrenceActions(
    status: CalendarOccurrenceStatus,
    onComplete: () -> Unit,
    onSkip: () -> Unit,
    onUndo: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        when (status) {
            CalendarOccurrenceStatus.COMPLETED -> ActionButton("Undo", onUndo)
            CalendarOccurrenceStatus.SKIPPED -> {
                ActionButton("Complete", onComplete)
                ActionButton("Undo", onUndo)
            }
            CalendarOccurrenceStatus.MISSED -> {
                ActionButton("Mark completed", onComplete)
                ActionButton("Skip", onSkip)
            }
            CalendarOccurrenceStatus.NOT_RECORDED_YET -> {
                ActionButton("Complete", onComplete)
                ActionButton("Skip", onSkip)
            }
            CalendarOccurrenceStatus.SCHEDULED_FUTURE -> Unit
        }
    }
}

@Composable
private fun ActionButton(text: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
