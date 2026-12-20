package com.observer.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The OBSERVER mark: a scanning frame around an eye. It is drawn rather than imported so it
 * inherits the active theme and stays crisp at every density.
 */
@Composable
fun ObserverLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    val background = MaterialTheme.colorScheme.background
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.4.dp.toPx()
        val bracket = w * 0.22f
        val inset = w * 0.04f
        val corner = tint.copy(alpha = 0.55f)

        // Four scanning brackets.
        drawLine(corner, Offset(inset, inset + bracket), Offset(inset, inset), stroke, StrokeCap.Round)
        drawLine(corner, Offset(inset, inset), Offset(inset + bracket, inset), stroke, StrokeCap.Round)
        drawLine(corner, Offset(w - inset, inset + bracket), Offset(w - inset, inset), stroke, StrokeCap.Round)
        drawLine(corner, Offset(w - inset, inset), Offset(w - inset - bracket, inset), stroke, StrokeCap.Round)
        drawLine(corner, Offset(inset, h - inset - bracket), Offset(inset, h - inset), stroke, StrokeCap.Round)
        drawLine(corner, Offset(inset, h - inset), Offset(inset + bracket, h - inset), stroke, StrokeCap.Round)
        drawLine(corner, Offset(w - inset, h - inset - bracket), Offset(w - inset, h - inset), stroke, StrokeCap.Round)
        drawLine(corner, Offset(w - inset, h - inset), Offset(w - inset - bracket, h - inset), stroke, StrokeCap.Round)

        val eye = Path().apply {
            moveTo(w * 0.14f, h * 0.50f)
            quadraticBezierTo(w * 0.50f, h * 0.20f, w * 0.86f, h * 0.50f)
            quadraticBezierTo(w * 0.50f, h * 0.80f, w * 0.14f, h * 0.50f)
            close()
        }
        drawPath(eye, tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
        drawCircle(tint.copy(alpha = 0.16f), radius = w * 0.15f, center = Offset(w / 2f, h / 2f))
        drawCircle(tint, radius = w * 0.075f, center = Offset(w / 2f, h / 2f))
        drawCircle(background, radius = w * 0.028f, center = Offset(w / 2f, h / 2f))
    }
}

/** Wordmark and tagline. The mark stays optically aligned with the first line of the wordmark. */
@Composable
fun ObserverBrand(
    tagline: String? = null,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    large: Boolean = false,
) {
    if (centered) {
        Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ObserverLogo(size = if (large) 64.dp else 48.dp)
            Spacer(Modifier.height(Spacing.sm.dp))
            Text(
                "OBSERVER",
                style = if (large) MaterialTheme.typography.displaySmall
                else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (tagline != null) {
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            ObserverLogo(size = if (large) 48.dp else 38.dp)
            Spacer(Modifier.width(Spacing.sm.dp))
            Column {
                Text(
                    "OBSERVER",
                    style = if (large) MaterialTheme.typography.headlineMedium
                    else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.4.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (tagline != null) {
                    Text(
                        tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                    )
                }
            }
        }
    }
}

/** Standard title row used by history, settings, domains and results. */
@Composable
fun ObserverTopBar(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    overline: String? = null,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val backTint = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onBack,
            shape = RoundedCornerShape(Radius.button.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            colors = ButtonDefaults.textButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Canvas(Modifier.width(8.dp).height(14.dp)) {
                val stroke = 1.6.dp.toPx()
                val x1 = if (rtl) size.width * 0.70f else size.width * 0.30f
                val x2 = if (rtl) size.width * 0.30f else size.width * 0.70f
                drawLine(backTint, Offset(x1, size.height * 0.16f), Offset(x2, size.height * 0.5f), stroke, StrokeCap.Round)
                drawLine(backTint, Offset(x2, size.height * 0.5f), Offset(x1, size.height * 0.84f), stroke, StrokeCap.Round)
            }
            Spacer(Modifier.width(6.dp))
            Text(backLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(Spacing.md.dp))
        Column(Modifier.weight(1f)) {
            if (overline != null) {
                Text(
                    overline,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.xxs.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

enum class StatusTone { ACTIVE, SOON, NEUTRAL }

@Composable
fun ObserverStatusPill(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
) {
    val color = when (tone) {
        StatusTone.ACTIVE -> MaterialTheme.colorScheme.primary
        StatusTone.SOON -> MaterialTheme.colorScheme.tertiary
        StatusTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Radius.pill.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f)),
    ) {
        Row(
            Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(4.dp).background(color, RoundedCornerShape(50)))
            Spacer(Modifier.width(4.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

enum class DomainGlyph { PERCEPTION, REASONING, DECISION, MEMORY }

/** Shared domain mark tile used by the Home grid and the domain hero panel. */
@Composable
fun ObserverGlyphTile(
    glyph: DomainGlyph,
    active: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = Dimensions.iconTile.dp,
) {
    val accent = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(12.dp),
        color = if (active) accent.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.outline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(size * 0.52f)) { drawDomainGlyph(glyph, accent) }
        }
    }
}

@Composable
fun ObserverDomainCard(
    title: String,
    meta: String,
    status: String,
    glyph: DomainGlyph,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val accent = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier
            .heightIn(min = 132.dp)
            .then(
                if (onClick != null) {
                    Modifier
                        .semantics(mergeDescendants = true) { role = Role.Button }
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(Radius.card.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (active) accent.copy(alpha = 0.34f) else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(Modifier.padding(Dimensions.cardPadding.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ObserverGlyphTile(glyph = glyph, active = active, size = 40.dp)
                Spacer(Modifier.weight(1f))
                ObserverStatusPill(
                    text = status,
                    tone = if (active) StatusTone.ACTIVE else StatusTone.SOON,
                )
            }
            Spacer(Modifier.height(Spacing.md.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(3.dp)
                        .height(22.dp)
                        .background(accent, RoundedCornerShape(2.dp)),
                )
                Spacer(Modifier.width(Spacing.sm.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (active) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(Spacing.xs.dp))
            Text(
                meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun DrawScope.drawDomainGlyph(glyph: DomainGlyph, color: Color) {
    val s = size.minDimension
    val stroke = 1.5.dp.toPx()
    when (glyph) {
        DomainGlyph.PERCEPTION -> {
            val eye = Path().apply {
                moveTo(s * 0.08f, s * 0.5f)
                quadraticBezierTo(s * 0.5f, s * 0.18f, s * 0.92f, s * 0.5f)
                quadraticBezierTo(s * 0.5f, s * 0.82f, s * 0.08f, s * 0.5f)
            }
            drawPath(eye, color, style = Stroke(stroke, cap = StrokeCap.Round))
            drawCircle(color, radius = s * 0.10f, center = Offset(s / 2f, s / 2f))
        }
        DomainGlyph.REASONING -> {
            val a = Offset(s * 0.22f, s * 0.30f)
            val b = Offset(s * 0.78f, s * 0.30f)
            val c = Offset(s * 0.50f, s * 0.76f)
            drawLine(color, a, b, stroke, StrokeCap.Round)
            drawLine(color, a, c, stroke, StrokeCap.Round)
            drawLine(color, b, c, stroke, StrokeCap.Round)
            for (p in listOf(a, b, c)) drawCircle(color, radius = s * 0.075f, center = p)
        }
        DomainGlyph.DECISION -> {
            val root = Offset(s * 0.24f, s * 0.5f)
            drawCircle(color, radius = s * 0.075f, center = root)
            drawLine(color, root, Offset(s * 0.66f, s * 0.25f), stroke, StrokeCap.Round)
            drawLine(color, root, Offset(s * 0.66f, s * 0.75f), stroke, StrokeCap.Round)
            drawCircle(color, radius = s * 0.06f, center = Offset(s * 0.76f, s * 0.25f))
            drawCircle(color, radius = s * 0.06f, center = Offset(s * 0.76f, s * 0.75f))
        }
        DomainGlyph.MEMORY -> {
            for (i in 0..2) {
                val y = s * (0.28f + i * 0.20f)
                drawLine(color, Offset(s * 0.16f, y), Offset(s * 0.84f, y), stroke, StrokeCap.Round)
            }
            drawLine(color, Offset(s * 0.16f, s * 0.28f), Offset(s * 0.16f, s * 0.68f), stroke, StrokeCap.Round)
            drawLine(color, Offset(s * 0.84f, s * 0.28f), Offset(s * 0.84f, s * 0.68f), stroke, StrokeCap.Round)
        }
    }
}

/** A full-width experiment entry. Keeps the original button text and click semantics. */
@Composable
fun ObserverExperimentRow(
    title: String,
    index: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    meta: String? = null,
    enabled: Boolean = true,
    emphasized: Boolean = false,
    status: String? = null,
    statusTone: StatusTone = StatusTone.ACTIVE,
) {
    val layoutDirection = LocalLayoutDirection.current
    val compact = LocalConfiguration.current.screenWidthDp < 360
    val accent = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.experimentRowHeight.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
            }
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(Radius.card.dp),
        color = if (emphasized) MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (emphasized) MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
            else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            Modifier.padding(horizontal = Dimensions.cardPadding.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.18f)),
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Text(index, style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (meta != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (status != null && !compact) {
                Spacer(Modifier.width(Spacing.sm.dp))
                ObserverStatusPill(text = status, tone = statusTone)
            }
            Spacer(Modifier.width(10.dp))
            val chevronColor = MaterialTheme.colorScheme.onSurfaceVariant
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(14.dp)) {
                        val stroke = 1.5.dp.toPx()
                        val left = layoutDirection == LayoutDirection.Rtl
                        val x1 = if (left) size.width * 0.65f else size.width * 0.35f
                        val x2 = if (left) size.width * 0.35f else size.width * 0.65f
                        drawLine(chevronColor, Offset(x1, size.height * 0.25f), Offset(x2, size.height * 0.5f), stroke, StrokeCap.Round)
                        drawLine(chevronColor, Offset(x2, size.height * 0.5f), Offset(x1, size.height * 0.75f), stroke, StrokeCap.Round)
                    }
                }
            }
        }
    }
}

/** Small label above a section, used to create the editorial hierarchy of the reference. */
@Composable
fun ObserverEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}
