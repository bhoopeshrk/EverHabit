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
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DetailsDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

@Composable
fun HabitDetailsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HabitDetailsScreen(
        state = state,
        onBack = onBack,
        onToggle = viewModel::onToggle,
        modifier = modifier,
    )
}

@Composable
fun HabitDetailsScreen(
    state: HabitDetailsUiState,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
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
                val status = if (details.isSettled) {
                    HabitStatusVisual.SETTLED
                } else {
                    HabitStatusVisual.NOT_RECORDED
                }

                BentoCard {
                    Text(
                        text = details.habit.name,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = "Binary · Daily",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    HabitStatusPill(status = status)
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

                EverHabitButton(
                    text = if (details.isSettled) "Undo check-in" else "Mark as settled",
                    onClick = onToggle,
                )
            }
        }
    }
}
