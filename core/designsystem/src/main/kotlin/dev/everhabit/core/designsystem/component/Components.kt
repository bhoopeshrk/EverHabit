package dev.everhabit.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.everhabit.core.designsystem.theme.Spacing

/** Asymmetry-friendly bento tile: 24 dp corners, tonal surface, generous padding. */
@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(containerColor)
            .padding(Spacing.md),
        content = content,
    )
}

/** Check-in visual state. Never rendered with colour alone: a shape and a label accompany it. */
enum class HabitStatusVisual(val label: String) {
    SETTLED("Settled"),
    SKIPPED("Skipped"),
    NOT_RECORDED("Not recorded yet"),
}

@Composable
fun HabitStatusPill(
    status: HabitStatusVisual,
    modifier: Modifier = Modifier,
) {
    val container = when (status) {
        HabitStatusVisual.SETTLED -> MaterialTheme.colorScheme.primaryContainer
        HabitStatusVisual.SKIPPED -> MaterialTheme.colorScheme.secondaryContainer
        HabitStatusVisual.NOT_RECORDED -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when (status) {
        HabitStatusVisual.SETTLED -> MaterialTheme.colorScheme.onPrimaryContainer
        HabitStatusVisual.SKIPPED -> MaterialTheme.colorScheme.onSecondaryContainer
        HabitStatusVisual.NOT_RECORDED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .then(
                    when (status) {
                        HabitStatusVisual.SETTLED ->
                            Modifier.background(content, CircleShape)
                        HabitStatusVisual.SKIPPED ->
                            Modifier
                                .rotate(45f)
                                .border(1.5.dp, content, RoundedCornerShape(2.dp))
                        HabitStatusVisual.NOT_RECORDED ->
                            Modifier.border(1.5.dp, content, CircleShape)
                    },
                ),
        )
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun EverHabitButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Section label in mono, matching the design system's tabular metric voice. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier.clearAndSetSemantics { },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
