package dev.everhabit.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.everhabit.core.designsystem.component.BentoCard
import dev.everhabit.core.designsystem.component.EverHabitButton
import dev.everhabit.core.designsystem.component.HabitStatusPill
import dev.everhabit.core.designsystem.component.HabitStatusVisual
import dev.everhabit.core.designsystem.component.SectionLabel
import dev.everhabit.core.designsystem.theme.Spacing
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitProgress
import dev.everhabit.domain.model.SkippedOccurrenceBehavior
import dev.everhabit.domain.model.TodayHabit
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DateLabelFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE · d MMM", Locale.getDefault())

@Composable
fun DashboardRoute(
    onCreateHabit: () -> Unit,
    onOpenHabit: (HabitId) -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DashboardScreen(
        state = state,
        onCreateHabit = onCreateHabit,
        onOpenHabit = onOpenHabit,
        onToggle = viewModel::onToggle,
        onOpenSettings = onOpenSettings,
        onOpenCalendar = onOpenCalendar,
        onOpenInsights = onOpenInsights,
        onSkip = viewModel::onSkip,
        onUndo = viewModel::onUndo,
        modifier = modifier,
    )
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onCreateHabit: () -> Unit,
    onOpenHabit: (HabitId) -> Unit,
    onToggle: (TodayHabit) -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onSkip: (TodayHabit) -> Unit = {},
    onUndo: (TodayHabit) -> Unit = onToggle,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            if (state is DashboardUiState.Content) {
                FloatingActionButton(
                    onClick = onCreateHabit,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.semantics { contentDescription = "New habit" },
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
            }
        },
    ) { padding ->
        when (state) {
            DashboardUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            is DashboardUiState.Error -> Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(modifier = Modifier.padding(Spacing.screenMargin)) {
                    MessageCard(
                        title = "Could not open your habits",
                        body = "Your data is still on this device. Reopening the app may help.",
                        detail = state.message,
                    )
                }
            }

            is DashboardUiState.Empty -> EmptyDashboard(
                date = state.date,
                onCreateHabit = onCreateHabit,
                onOpenSettings = onOpenSettings,
                onOpenCalendar = onOpenCalendar,
                onOpenInsights = onOpenInsights,
                modifier = Modifier.fillMaxSize().padding(padding),
            )

            is DashboardUiState.Content -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(
                    start = Spacing.screenMargin,
                    end = Spacing.screenMargin,
                    top = Spacing.md,
                    bottom = Spacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                item(key = "header") {
                    DashboardHeader(
                        date = state.date,
                        onOpenSettings = onOpenSettings,
                        onOpenCalendar = onOpenCalendar,
                        onOpenInsights = onOpenInsights,
                    )
                }
                item(key = "hero") {
                    BentoCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                        SectionLabel("Today")
                        Text(
                            text = "${state.settledCount} of ${state.habits.size} settled",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                items(items = state.habits, key = { it.habit.id.value }) { habit ->
                    HabitRow(
                        habit = habit,
                        progress = state.progressByHabit[habit.habit.id],
                        onToggle = onToggle,
                        onSkip = onSkip,
                        onUndo = onUndo,
                        onOpen = onOpenHabit,
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    date: LocalDate,
    onOpenSettings: () -> Unit,
    onOpenCalendar: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = date.format(DateLabelFormat).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = "Daily Pulse",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        TextButton(
            onClick = onOpenInsights,
            modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
        ) {
            Text("Insights", style = MaterialTheme.typography.labelLarge)
        }
        TextButton(
            onClick = onOpenCalendar,
            modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
        ) {
            Text("Calendar", style = MaterialTheme.typography.labelLarge)
        }
        TextButton(
            onClick = onOpenSettings,
            modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
        ) {
            Text("Settings", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun HabitRow(
    habit: TodayHabit,
    progress: HabitProgress?,
    onToggle: (TodayHabit) -> Unit,
    onSkip: (TodayHabit) -> Unit,
    onUndo: (TodayHabit) -> Unit,
    onOpen: (HabitId) -> Unit,
) {
    val status = when (habit.checkIn?.status) {
        CheckInStatus.COMPLETED -> HabitStatusVisual.SETTLED
        CheckInStatus.SKIPPED -> HabitStatusVisual.SKIPPED
        null -> HabitStatusVisual.NOT_RECORDED
    }

    BentoCard(
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "${habit.habit.name}, ${status.label}"
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.habit.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Binary · Daily",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.xxs))
                HabitStatusPill(status = status)
                if (status == HabitStatusVisual.SKIPPED) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = "Streak preserved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (progress != null) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = streakLine(progress),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val toleranceNote = toleranceUsedLine(progress)
                    if (toleranceNote != null) {
                        Text(
                            text = toleranceNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.width(Spacing.xs))
        }
        Spacer(Modifier.height(Spacing.xxs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (status) {
                HabitStatusVisual.SETTLED -> TextButton(
                    onClick = { onUndo(habit) },
                    modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                ) {
                    Text(text = "Undo", style = MaterialTheme.typography.labelLarge)
                }

                HabitStatusVisual.SKIPPED -> {
                    TextButton(
                        onClick = { onToggle(habit) },
                        modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                    ) {
                        Text(text = "Complete", style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(
                        onClick = { onUndo(habit) },
                        modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                    ) {
                        Text(text = "Undo", style = MaterialTheme.typography.labelLarge)
                    }
                }

                HabitStatusVisual.NOT_RECORDED -> {
                    TextButton(
                        onClick = { onToggle(habit) },
                        modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                    ) {
                        Text(text = "Complete", style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(
                        onClick = { onSkip(habit) },
                        modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                    ) {
                        Text(text = "Skip", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            TextButton(
                onClick = { onOpen(habit.habit.id) },
                modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
            ) {
                Text(text = "Details", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

internal fun streakLine(progress: HabitProgress): String {
    val streak = progress.streak
    return if (streak.isCurrentlyActive) {
        "Current streak: ${streak.currentStreak}"
    } else {
        "No active streak"
    }
}

internal fun toleranceUsedLine(progress: HabitProgress): String? {
    val streak = progress.streak
    val tolerance = progress.policy.toleratedMissedOccurrences
    if (!streak.isCurrentlyActive || tolerance == 0) return null
    val used = tolerance - streak.toleratedMissesRemaining
    if (used <= 0) return null
    return "$used of $tolerance tolerance used"
}

@Composable
private fun EmptyDashboard(
    date: LocalDate,
    onCreateHabit: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalendar: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        DashboardHeader(
            date = date,
            onOpenSettings = onOpenSettings,
            onOpenCalendar = onOpenCalendar,
            onOpenInsights = onOpenInsights,
        )
        BentoCard {
            Text(
                text = "No habits yet",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = "Add one small daily habit and it will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.sm))
            EverHabitButton(text = "Create a habit", onClick = onCreateHabit)
        }
    }
}

@Composable
private fun MessageCard(title: String, body: String, detail: String?) {
    BentoCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        if (detail != null) {
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}
