package dev.everhabit.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.everhabit.core.designsystem.component.BentoCard
import dev.everhabit.core.designsystem.component.SectionLabel
import dev.everhabit.core.designsystem.theme.Spacing
import dev.everhabit.domain.model.CalendarDay
import dev.everhabit.domain.model.CalendarOccurrenceStatus
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val MonthLabelFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
private val DayDescriptionFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault())

@Composable
fun CalendarRoute(
    onBack: () -> Unit,
    onDaySelected: (LocalDate) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CalendarScreen(
        state = state,
        onBack = onBack,
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
        onToday = viewModel::onToday,
        onHabitSelected = viewModel::onHabitSelected,
        onDaySelected = onDaySelected,
        modifier = modifier,
    )
}

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onBack: () -> Unit,
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onToday: () -> Unit = {},
    onHabitSelected: (HabitId?) -> Unit = {},
    onDaySelected: (LocalDate) -> Unit = {},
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
                text = "Calendar",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        when (state) {
            CalendarUiState.Loading -> CircularProgressIndicator()

            is CalendarUiState.Error -> BentoCard(
                containerColor = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    text = "Could not load calendar",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            is CalendarUiState.Content -> {
                MonthNavigation(
                    month = state.month,
                    showToday = YearMonth.from(state.today) != state.month,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onToday = onToday,
                )
                HabitFilter(
                    habits = state.habits,
                    selectedHabitId = state.selectedHabitId,
                    onHabitSelected = onHabitSelected,
                )
                LegendCard()
                MonthGrid(state = state, onDaySelected = onDaySelected)
            }
        }
    }
}

@Composable
private fun MonthNavigation(
    month: YearMonth,
    showToday: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                onClick = onPreviousMonth,
                modifier = Modifier
                    .heightIn(min = Spacing.minTouchTarget)
                    .semantics { contentDescription = "Previous month" },
            ) {
                Text("‹", style = MaterialTheme.typography.headlineMedium)
            }
            Text(
                text = month.format(MonthLabelFormat),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(
                onClick = onNextMonth,
                modifier = Modifier
                    .heightIn(min = Spacing.minTouchTarget)
                    .semantics { contentDescription = "Next month" },
            ) {
                Text("›", style = MaterialTheme.typography.headlineMedium)
            }
        }
        if (showToday) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onToday,
                    modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
                ) {
                    Text("Today", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun HabitFilter(
    habits: List<Habit>,
    selectedHabitId: HabitId?,
    onHabitSelected: (HabitId?) -> Unit,
) {
    if (habits.isEmpty()) {
        Text(
            text = "No habits yet. Create a habit to see its schedule here.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        FilterChip(
            selected = selectedHabitId == null,
            onClick = { onHabitSelected(null) },
            label = { Text("All habits") },
            modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
        )
        habits.forEach { habit ->
            FilterChip(
                selected = selectedHabitId == habit.id,
                onClick = { onHabitSelected(habit.id) },
                label = { Text(habit.name) },
                modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
            )
        }
    }
}

@Composable
private fun LegendCard() {
    BentoCard {
        SectionLabel("Legend")
        Spacer(Modifier.height(Spacing.xxs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CalendarOccurrenceStatus.entries.forEach { status ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusGlyph(status = status, glyphSize = 12.dp)
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = statusLabel(status),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    state: CalendarUiState.Content,
    onDaySelected: (LocalDate) -> Unit,
) {
    val habitNames = state.habits.associate { it.id to it.name }
    val leadingBlanks = state.month.atDay(1).dayOfWeek.value - 1
    val cells: List<CalendarDay?> = List(leadingBlanks) { null } + state.days

    BentoCard {
        Row(modifier = Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f).height(52.dp))
                    } else {
                        DayCell(
                            day = day,
                            isToday = day.date == state.today,
                            habitNames = habitNames,
                            onClick = { onDaySelected(day.date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(7 - week.size) {
                    Spacer(Modifier.weight(1f).height(52.dp))
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: CalendarDay,
    isToday: Boolean,
    habitNames: Map<HabitId, String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val border = if (isToday) {
        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .height(52.dp)
            .then(border)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = dayDescription(day, habitNames)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = day.date.dayOfMonth.toString(),
            style = if (isToday) {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (day.occurrences.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                day.occurrences.forEach { occurrence ->
                    StatusGlyph(status = occurrence.status, glyphSize = 8.dp)
                }
            }
        }
    }
}

/** Shape-coded status mark. Meaning is also carried by the cell's text description and legend. */
@Composable
internal fun StatusGlyph(status: CalendarOccurrenceStatus, glyphSize: androidx.compose.ui.unit.Dp) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(glyphSize)
            .then(
                when (status) {
                    CalendarOccurrenceStatus.COMPLETED ->
                        Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                    CalendarOccurrenceStatus.SKIPPED ->
                        Modifier
                            .rotate(45f)
                            .border(
                                1.5.dp,
                                onSurface,
                                RoundedCornerShape((glyphSize.value / 3).dp),
                            )
                    CalendarOccurrenceStatus.MISSED ->
                        Modifier
                            .width(glyphSize)
                            .height((glyphSize.value / 3).dp)
                            .background(muted, RoundedCornerShape(9.dp))
                    CalendarOccurrenceStatus.NOT_RECORDED_YET ->
                        Modifier.border(1.5.dp, muted, CircleShape)
                    CalendarOccurrenceStatus.SCHEDULED_FUTURE ->
                        Modifier.border(
                            1.5.dp,
                            muted,
                            RoundedCornerShape((glyphSize.value / 3).dp),
                        )
                },
            ),
    )
}

internal fun statusLabel(status: CalendarOccurrenceStatus): String = when (status) {
    CalendarOccurrenceStatus.COMPLETED -> "Completed"
    CalendarOccurrenceStatus.SKIPPED -> "Skipped"
    CalendarOccurrenceStatus.MISSED -> "Missed"
    CalendarOccurrenceStatus.NOT_RECORDED_YET -> "Not recorded yet"
    CalendarOccurrenceStatus.SCHEDULED_FUTURE -> "Scheduled"
}

private fun dayDescription(
    day: CalendarDay,
    habitNames: Map<HabitId, String>,
): String {
    val datePart = day.date.format(DayDescriptionFormat)
    if (day.occurrences.isEmpty()) return "$datePart: No habits scheduled"
    val details = day.occurrences.joinToString(separator = "; ") { occurrence ->
        val name = habitNames[occurrence.habitId] ?: "Habit"
        "$name: ${statusLabel(occurrence.status)}"
    }
    return "$datePart: $details"
}
