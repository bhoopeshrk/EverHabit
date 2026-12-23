package dev.everhabit.feature.habit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.everhabit.core.designsystem.component.BentoCard
import dev.everhabit.core.designsystem.component.EverHabitButton
import dev.everhabit.core.designsystem.component.HabitStatusPill
import dev.everhabit.core.designsystem.component.HabitStatusVisual
import dev.everhabit.core.designsystem.component.SectionLabel
import dev.everhabit.core.designsystem.theme.Spacing
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.HabitProgress
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.TrackingType
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val DetailsDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

@Composable
fun HabitDetailsRoute(
    onBack: () -> Unit,
    onEditHabit: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HabitDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HabitDetailsScreen(
        state = state,
        onBack = onBack,
        onToggle = viewModel::onToggle,
        onSkip = viewModel::onSkip,
        onUndo = viewModel::onUndo,
        onArchive = viewModel::onArchive,
        onRestore = viewModel::onRestore,
        onEditHabit = onEditHabit,
        modifier = modifier,
    )
}

@Composable
fun HabitDetailsScreen(
    state: HabitDetailsUiState,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onSkip: () -> Unit = {},
    onUndo: () -> Unit = onToggle,
    onArchive: () -> Unit = {},
    onRestore: () -> Unit = {},
    onEditHabit: () -> Unit = {},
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
                text = "Habit details",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        when (state) {
            HabitDetailsUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            HabitDetailsUiState.NotFound -> BentoCard {
                Text(
                    text = "This habit is no longer available",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            is HabitDetailsUiState.Error -> BentoCard(
                containerColor = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    text = "Could not load this habit",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            is HabitDetailsUiState.Content -> {
                val details = state.details
                val status = when (details.checkIn?.status) {
                    CheckInStatus.COMPLETED -> HabitStatusVisual.SETTLED
                    CheckInStatus.SKIPPED -> HabitStatusVisual.SKIPPED
                    null -> HabitStatusVisual.NOT_RECORDED
                }

                BentoCard {
                    Text(
                        text = details.habit.name,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = "${trackingLabel(details.habit.trackingType)} · ${recurrenceLabel(details.schedule?.recurrence)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    HabitStatusPill(status = status)
                    TextButton(
                        onClick = onEditHabit,
                        modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                    ) {
                        Text("Edit habit", style = MaterialTheme.typography.labelLarge)
                    }
                    if (status == HabitStatusVisual.SKIPPED) {
                        Spacer(Modifier.height(Spacing.xxs))
                        Text(
                            text = "Streak preserved",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                BentoCard {
                    SectionLabel("Start date")
                    Text(
                        text = details.schedule?.effectiveFrom?.format(DetailsDateFormat)
                            ?: "Not scheduled",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    SectionLabel("Today")
                    Text(
                        text = state.date.format(DetailsDateFormat),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                state.progress?.let { progress ->
                    ProgressCard(progress = progress)
                }

                if (details.habit.archived) {
                    Text(
                        text = "This habit is archived and hidden from Today. Its history is kept.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    EverHabitButton(
                        text = "Restore habit",
                        onClick = onRestore,
                    )
                } else {
                when (status) {
                    HabitStatusVisual.SETTLED -> EverHabitButton(
                        text = "Undo check-in",
                        onClick = onUndo,
                    )

                    HabitStatusVisual.SKIPPED -> {
                        EverHabitButton(
                            text = "Complete",
                            onClick = onToggle,
                        )
                        TextButton(
                            onClick = onUndo,
                            modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                        ) {
                            Text("Undo skip", style = MaterialTheme.typography.labelLarge)
                        }
                        Text(
                            text = "Skipped days do not use your tolerance and do not break your streak.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    HabitStatusVisual.NOT_RECORDED -> {
                        EverHabitButton(
                            text = "Mark as settled",
                            onClick = onToggle,
                        )
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                        ) {
                            Text("Skip today", style = MaterialTheme.typography.labelLarge)
                        }
                        Text(
                            text = "Skipped days do not use your tolerance and do not break your streak.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = onArchive,
                    modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                ) {
                    Text("Archive habit", style = MaterialTheme.typography.labelLarge)
                }
                Text(
                    text = "Archiving hides this habit from Today. Its history is kept and it can be restored.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(progress: HabitProgress) {
    val streak = progress.streak
    val tolerance = progress.policy.toleratedMissedOccurrences
    val rate = progress.completionRate

    BentoCard {
        SectionLabel("Streak")
        Text(
            text = if (streak.isCurrentlyActive) {
                "Current streak: ${streak.currentStreak}"
            } else {
                "No active streak"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = "Longest streak: ${streak.longestStreak}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val used = (tolerance - streak.toleratedMissesRemaining).coerceAtLeast(0)
        val toleranceText = if (streak.isCurrentlyActive && used > 0) {
            "$used of $tolerance tolerance used"
        } else if (tolerance == 0) {
            "Tolerance: no missed occurrences allowed"
        } else {
            "Tolerance: $tolerance missed " +
                if (tolerance == 1) "occurrence" else "occurrences"
        }
        Text(
            text = toleranceText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.sm))
        SectionLabel("Completion rate")
        val rateText = rate.rate?.let { value ->
            val percent = (value * 100).roundToInt()
            "Completion rate: $percent% (${rate.completed} of ${rate.completed + rate.missed} settled)"
        } ?: "Completion rate: not enough history yet"
        Text(
            text = rateText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (rate.skipped > 0) {
            Text(
                text = "${rate.skipped} skipped, excluded from the completion rate",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun trackingLabel(type: TrackingType): String = when (type) {
    TrackingType.BINARY -> "Binary"
    TrackingType.NUMERICAL -> "Numerical"
    TrackingType.COUNT -> "Count"
    TrackingType.DURATION -> "Duration"
}

private fun recurrenceLabel(recurrence: Recurrence?): String = when (recurrence) {
    Recurrence.Daily -> "Daily"
    is Recurrence.Weekdays -> recurrence.days.sortedBy { it.value }
        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
    null -> "Not scheduled"
}
