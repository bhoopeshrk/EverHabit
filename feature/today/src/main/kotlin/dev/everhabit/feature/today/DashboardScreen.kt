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
import dev.everhabit.domain.model.HabitId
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
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DashboardScreen(
        state = state,
        onCreateHabit = onCreateHabit,
        onOpenHabit = onOpenHabit,
        onToggle = viewModel::onToggle,
        modifier = modifier,
    )
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onCreateHabit: () -> Unit,
    onOpenHabit: (HabitId) -> Unit,
    onToggle: (TodayHabit) -> Unit,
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
                item(key = "header") { DashboardHeader(state.date) }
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
                    HabitRow(habit = habit, onToggle = onToggle, onOpen = onOpenHabit)
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(date: LocalDate) {
    Column(modifier = Modifier.fillMaxWidth()) {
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
}

@Composable
private fun HabitRow(
    habit: TodayHabit,
    onToggle: (TodayHabit) -> Unit,
    onOpen: (HabitId) -> Unit,
) {
    val status = if (habit.isSettled) {
        HabitStatusVisual.SETTLED
    } else {
        HabitStatusVisual.NOT_RECORDED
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
            }
            Spacer(Modifier.width(Spacing.xs))
            TextButton(
                onClick = { onToggle(habit) },
                modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
            ) {
                Text(
                    text = if (habit.isSettled) "Undo" else "Complete",
                    style = MaterialTheme.typography.labelLarge,
                )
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

@Composable
private fun EmptyDashboard(
    date: LocalDate,
    onCreateHabit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        DashboardHeader(date)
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
