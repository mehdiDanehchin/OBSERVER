package com.observer.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Semantic colour for a value, row or banner. Amber is the theme's tertiary colour so it stays
 * readable in both the dark reference theme and the light theme.
 */
enum class MetricTone { NEUTRAL, ACCENT, SUCCESS, WARNING, ERROR }

@Composable
fun metricToneColor(tone: MetricTone): Color = when (tone) {
    MetricTone.NEUTRAL -> MaterialTheme.colorScheme.onSurface
    MetricTone.ACCENT -> MaterialTheme.colorScheme.primary
    MetricTone.SUCCESS -> MaterialTheme.colorScheme.primary
    MetricTone.WARNING -> MaterialTheme.colorScheme.tertiary
    MetricTone.ERROR -> MaterialTheme.colorScheme.error
}

data class MetricItem(
    val label: String,
    val value: String,
    val detail: String? = null,
    val tone: MetricTone = MetricTone.NEUTRAL,
)

/**
 * Two-column metric grid used by every result screen. Every cell is an equal-height card, so a
 * long confidence-interval line in one card cannot make the neighbouring card look detached.
 * An odd last item keeps half width instead of stretching across the screen.
 */
@Composable
fun MetricGrid(
    items: List<MetricItem>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm.dp),
    ) {
        for (row in items.chunked(2)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm.dp),
            ) {
                for (item in row) {
                    MetricCard(
                        label = item.label,
                        value = item.value,
                        detail = item.detail,
                        tone = item.tone,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

enum class BannerTone { NEUTRAL, SUCCESS, WARNING, ERROR }

/**
 * A quiet, high-signal status band. It states the data-quality condition without turning the
 * report into a warning wall; red is reserved for inconsistencies, amber for caution.
 */
@Composable
fun StatusBanner(
    title: String,
    body: String? = null,
    tone: BannerTone,
    modifier: Modifier = Modifier,
) {
    val color = when (tone) {
        BannerTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
        BannerTone.SUCCESS -> MaterialTheme.colorScheme.primary
        BannerTone.WARNING -> MaterialTheme.colorScheme.tertiary
        BannerTone.ERROR -> MaterialTheme.colorScheme.error
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.panel.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.32f)),
    ) {
        Row(
            modifier = Modifier.padding(Dimensions.cardPadding.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(34.dp)
                    .background(color, RoundedCornerShape(2.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = color)
                if (body != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

data class TableColumn(
    val header: String,
    val weight: Float = 1f,
    val align: TextAlign = TextAlign.Start,
)

data class TableCell(
    val text: String,
    val tone: MetricTone = MetricTone.NEUTRAL,
)

data class TableRowData(
    val cells: List<TableCell>,
)

/**
 * A weight-based table with a fixed header and separators. Text wraps instead of clipping, so
 * large font scales and translated labels grow the row rather than losing the value.
 */
@Composable
fun ResultsTable(
    columns: List<TableColumn>,
    rows: List<TableRowData>,
    modifier: Modifier = Modifier,
    emptyText: String? = null,
) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs.dp)) {
            for (column in columns) {
                Text(
                    column.header,
                    modifier = Modifier.weight(column.weight).padding(horizontal = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = column.align,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        if (rows.isEmpty()) {
            Text(
                emptyText.orEmpty(),
                modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.md.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            for ((index, row) in rows.withIndex()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    for ((columnIndex, column) in columns.withIndex()) {
                        val cell = row.cells.getOrNull(columnIndex)
                        Text(
                            cell?.text.orEmpty(),
                            modifier = Modifier.weight(column.weight).padding(horizontal = 2.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cell != null) metricToneColor(cell.tone)
                            else MaterialTheme.colorScheme.onSurface,
                            textAlign = column.align,
                        )
                    }
                }
                if (index < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                }
            }
        }
    }
}

/**
 * Export and destructive actions are rows, not a pile of anonymous buttons: each row names the
 * format, says what it contains, and keeps the same ViewModel call as before.
 */
@Composable
fun ActionRow(
    title: String,
    description: String,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.card.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 68.dp)
                .padding(horizontal = Dimensions.cardPadding.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(Spacing.sm.dp))
            TextButton(onClick = onClick, enabled = enabled) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                        destructive -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    },
                )
            }
        }
    }
}
