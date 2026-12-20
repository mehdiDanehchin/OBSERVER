package com.observer.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Composable
fun ObserverScreen(
    modifier: Modifier = Modifier,
    applySystemBarInsets: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (applySystemBarInsets) {
                        // Edge-to-edge stays enabled; content is placed inside the system bar insets.
                        Modifier.statusBarsPadding().navigationBarsPadding()
                    } else {
                        Modifier
                    },
                )
                .padding(Spacing.md.dp),
        ) {
            content()
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = Dimensions.controlHeight.dp),
        shape = RoundedCornerShape(Radius.button.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = Dimensions.controlHeight.dp),
        shape = RoundedCornerShape(Radius.button.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * The editorial section marker used across screens: a short mint signal bar to the leading edge
 * of the title. It gives every section the same instrument-like rhythm without extra copy.
 */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(20.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
        )
        Spacer(Modifier.width(Spacing.sm.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/** Thin measured rule with a mint leading segment; mirrors automatically in RTL. */
@Composable
fun ObserverSignalRule(modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outline
    val primary = MaterialTheme.colorScheme.primary
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.fillMaxWidth().height(3.dp)) {
        val y = size.height / 2f
        drawLine(outline, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        val segment = size.width * 0.16f
        if (rtl) {
            drawLine(primary, Offset(size.width, y), Offset(size.width - segment, y), 2.dp.toPx(), StrokeCap.Round)
        } else {
            drawLine(primary, Offset(0f, y), Offset(segment, y), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
fun InfoCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.panel.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(Spacing.md.dp)) { content() }
    }
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    detail: String? = null,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    tone: MetricTone = MetricTone.NEUTRAL,
) {
    val valueColor = when {
        tone != MetricTone.NEUTRAL -> metricToneColor(tone)
        accent -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.card.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(Spacing.md.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(valueColor, CircleShape))
                Spacer(Modifier.width(Spacing.sm.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineLarge.copy(textDirection = TextDirection.Content),
                color = valueColor,
            )
            if (detail != null) {
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun LimitationCard(title: String, text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.panel.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    ) {
        Column(Modifier.padding(Spacing.md.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .background(MaterialTheme.colorScheme.tertiary, RoundedCornerShape(2.dp)),
                )
                Spacer(Modifier.width(Spacing.sm.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun LabelValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueTone: MetricTone = MetricTone.NEUTRAL,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        // The label takes the free space so a large font scale cannot squeeze the value.
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(Spacing.sm.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
            color = if (valueTone == MetricTone.NEUTRAL) MaterialTheme.colorScheme.onSurface
            else metricToneColor(valueTone),
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
}

enum class UtilityGlyph { HISTORY, SETTINGS }

/** Structured, two-line utility action used at the bottom of Home. */
@Composable
fun ObserverUtilityButton(
    text: String,
    glyph: UtilityGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(Radius.button.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(18.dp)) {
                val s = size.minDimension
                val stroke = 1.5.dp.toPx()
                when (glyph) {
                    UtilityGlyph.HISTORY -> {
                        drawCircle(tint, radius = s * 0.40f, style = Stroke(stroke))
                        drawLine(tint, Offset(s * 0.50f, s * 0.50f), Offset(s * 0.50f, s * 0.26f), stroke, StrokeCap.Round)
                        drawLine(tint, Offset(s * 0.50f, s * 0.50f), Offset(s * 0.68f, s * 0.60f), stroke, StrokeCap.Round)
                        drawCircle(accent, radius = s * 0.06f, center = Offset(s * 0.5f, s * 0.5f))
                    }
                    UtilityGlyph.SETTINGS -> {
                        for (i in 0..2) {
                            val y = s * (0.26f + i * 0.24f)
                            drawLine(tint, Offset(s * 0.14f, y), Offset(s * 0.86f, y), stroke, StrokeCap.Round)
                            val knobX = if (i == 1) s * 0.64f else s * 0.38f
                            drawCircle(surfaceColor, radius = s * 0.105f, center = Offset(knobX, y))
                            drawCircle(accent, radius = s * 0.075f, center = Offset(knobX, y))
                        }
                    }
                }
            }
            Spacer(Modifier.width(Spacing.sm.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Calm empty/error panel with a drawn archive glyph. */
@Composable
fun ObserverEmptyPanel(text: String, modifier: Modifier = Modifier) {
    val tint = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.panel.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(Modifier.size(44.dp)) {
                val s = size.minDimension
                val stroke = 1.4.dp.toPx()
                drawCircle(tint.copy(alpha = 0.16f), radius = s * 0.44f)
                for (i in 0..1) {
                    val y = s * (0.42f + i * 0.16f)
                    drawLine(tint.copy(alpha = 0.7f), Offset(s * 0.28f, y), Offset(s * 0.72f, y), stroke, StrokeCap.Round)
                }
                drawLine(tint.copy(alpha = 0.45f), Offset(s * 0.28f, s * 0.74f), Offset(s * 0.58f, s * 0.74f), stroke, StrokeCap.Round)
            }
            Spacer(Modifier.height(Spacing.md.dp))
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
