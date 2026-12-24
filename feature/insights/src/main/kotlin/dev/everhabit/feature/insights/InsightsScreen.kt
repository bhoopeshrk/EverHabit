package dev.everhabit.feature.insights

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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.everhabit.core.designsystem.component.BentoCard
import dev.everhabit.core.designsystem.component.SectionLabel
import dev.everhabit.core.designsystem.theme.Spacing
import dev.everhabit.domain.model.CompletionRate
import dev.everhabit.domain.model.HabitInsight
import dev.everhabit.domain.model.InsightsOverview
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val ShortDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
private val MonthLabelFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

@Composable
fun InsightsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    InsightsScreen(state = state, onBack = onBack, modifier = modifier)
}

@Composable
fun InsightsScreen(
    state: InsightsUiState,
    onBack: () -> Unit,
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
                text = "Insights",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        when (state) {
            InsightsUiState.Loading -> CircularProgressIndicator()

            is InsightsUiState.Error -> BentoCard(
                containerColor = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    text = "Could not load insights",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            is InsightsUiState.Content -> {
                PeriodCard(overview = state.overview)
                if (state.overview.habits.isEmpty()) {
                    BentoCard {
                        Text(
                            text = "No habits yet",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(Spacing.xxs))
                        Text(
                            text = "Insights appear here once a habit has scheduled history.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    state.overview.habits.forEach { insight ->
                        HabitInsightCard(insight = insight)
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodCard(overview: InsightsOverview) {
    BentoCard {
        SectionLabel("Periods")
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = "This week: ${overview.weekStart.format(ShortDateFormat)} – " +
                "${overview.weekEnd.format(ShortDateFormat)} (Monday to Sunday), through today.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "This month: ${overview.month.format(MonthLabelFormat)}, from the 1st through today.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = "Completion rate counts completed over completed plus missed scheduled " +
                "occurrences. Skipped days and today, before it is recorded, are excluded.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HabitInsightCard(insight: HabitInsight) {
    BentoCard {
        Text(
            text = insight.habit.name,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = if (insight.streak.isCurrentlyActive) {
                "Current streak: ${insight.streak.currentStreak}"
            } else {
                "No active streak"
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Longest streak: ${insight.streak.longestStreak}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = completionText("All time", insight.completionRate),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = completionText("This week", insight.weekly),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = completionText("This month", insight.monthly),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun completionText(label: String, rate: CompletionRate): String {
    val percent = rate.rate?.let { "${(it * 100).roundToInt()}%" }
        ?: return "$label: not enough history yet"
    return "$label completion rate: $percent (${rate.completed} of ${rate.completed + rate.missed} settled)"
}
