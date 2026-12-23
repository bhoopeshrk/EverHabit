package dev.everhabit.feature.habit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.everhabit.core.designsystem.component.SectionLabel
import dev.everhabit.core.designsystem.theme.Spacing
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** Daily vs selected-weekdays picker shared by create and edit flows. */
@Composable
fun SchedulePicker(
    useWeekdaySchedule: Boolean,
    selectedWeekdays: Set<DayOfWeek>,
    onUseWeekdayScheduleChange: (Boolean) -> Unit,
    onToggleWeekday: (DayOfWeek) -> Unit,
    weekdayIssue: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionLabel("Schedule")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            FilterChip(
                selected = !useWeekdaySchedule,
                onClick = { onUseWeekdayScheduleChange(false) },
                label = { Text("Daily") },
                modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
            )
            FilterChip(
                selected = useWeekdaySchedule,
                onClick = { onUseWeekdayScheduleChange(true) },
                label = { Text("Weekdays") },
                modifier = Modifier.heightIn(min = Spacing.minTouchTarget),
            )
        }
        if (useWeekdaySchedule) {
            Spacer(Modifier.height(Spacing.xs))
            DayOfWeek.entries.chunked(4).forEach { rowDays ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    rowDays.forEach { day ->
                        FilterChip(
                            selected = day in selectedWeekdays,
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
            if (weekdayIssue) {
                Text(
                    text = "Choose at least one weekday.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
