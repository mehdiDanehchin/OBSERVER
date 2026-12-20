package com.observer.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.observer.core.datastore.CONSENT_VERSION
import com.observer.core.datastore.ObserverPreferences
import com.observer.core.designsystem.ObserverBrand
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.ObserverSignalRule
import com.observer.core.designsystem.PrimaryButton
import com.observer.core.designsystem.Radius
import com.observer.core.designsystem.Spacing
import com.observer.core.model.SessionRepository
import kotlinx.coroutines.launch

class OnboardingViewModel(
    private val preferences: ObserverPreferences,
    private val repository: SessionRepository,
) : ViewModel() {
    fun accept(onDone: () -> Unit) {
        viewModelScope.launch {
            preferences.acceptConsent()
            preferences.ensureParticipantId()
            repository.recordConsent(CONSENT_VERSION, System.currentTimeMillis())
            onDone()
        }
    }
}

@Composable
fun OnboardingScreen(
    preferences: ObserverPreferences,
    repository: SessionRepository,
    onDone: () -> Unit,
) {
    val viewModel: OnboardingViewModel = viewModel(
        factory = viewModelFactory {
            initializer { OnboardingViewModel(preferences, repository) }
        },
    )
    var accepted by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val primary = MaterialTheme.colorScheme.primary

    ObserverScreen {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(Spacing.sm.dp))
            ObserverBrand(
                tagline = stringResource(R.string.onboarding_tagline),
                centered = true,
                large = true,
            )
            Spacer(Modifier.height(Spacing.md.dp))
            ObserverSignalRule()
            Spacer(Modifier.height(Spacing.lg.dp))
            ConsentCard(
                index = String.format(locale, "%02d", 1),
                glyph = ConsentGlyph.PURPOSE,
                title = stringResource(R.string.onboarding_purpose_title),
                body = stringResource(R.string.onboarding_purpose_body),
            )
            Spacer(Modifier.height(Spacing.sm.dp))
            ConsentCard(
                index = String.format(locale, "%02d", 2),
                glyph = ConsentGlyph.DATA,
                title = stringResource(R.string.onboarding_data_title),
                body = stringResource(R.string.onboarding_data_body),
            )
            Spacer(Modifier.height(Spacing.sm.dp))
            ConsentCard(
                index = String.format(locale, "%02d", 3),
                glyph = ConsentGlyph.HONESTY,
                title = stringResource(R.string.onboarding_honesty_title),
                body = stringResource(R.string.onboarding_honesty_body),
            )
            Spacer(Modifier.height(Spacing.sm.dp))
            ConsentCard(
                index = String.format(locale, "%02d", 4),
                glyph = ConsentGlyph.RIGHTS,
                title = stringResource(R.string.onboarding_rights_title),
                body = stringResource(R.string.onboarding_rights_body),
            )
            Spacer(Modifier.height(Spacing.md.dp))
            Surface(
                shape = RoundedCornerShape(Radius.card.dp),
                color = if (accepted) primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (accepted) primary.copy(alpha = 0.40f) else MaterialTheme.colorScheme.outline,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = accepted,
                            role = Role.Checkbox,
                            onValueChange = { accepted = it },
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = accepted, onCheckedChange = null)
                    Spacer(Modifier.width(Spacing.sm.dp))
                    Text(
                        stringResource(R.string.onboarding_consent_checkbox),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(Modifier.height(Spacing.md.dp))
        }
        PrimaryButton(
            text = stringResource(R.string.onboarding_accept),
            enabled = accepted,
            onClick = { viewModel.accept(onDone) },
        )
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun ConsentCard(
    index: String,
    glyph: ConsentGlyph,
    title: String,
    body: String,
) {
    val tint = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(Radius.panel.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(horizontal = Spacing.md.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = tint.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.20f)),
                ) {
                    Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(18.dp)) { drawConsentGlyph(glyph, tint) }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(Spacing.sm.dp))
                Text(
                    index,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private enum class ConsentGlyph { PURPOSE, DATA, HONESTY, RIGHTS }

private fun DrawScope.drawConsentGlyph(glyph: ConsentGlyph, color: androidx.compose.ui.graphics.Color) {
    val s = size.minDimension
    val stroke = 1.5.dp.toPx()
    when (glyph) {
        ConsentGlyph.PURPOSE -> {
            drawCircle(color, radius = s * 0.34f, style = Stroke(stroke))
            drawCircle(color, radius = s * 0.15f, style = Stroke(stroke))
            drawCircle(color, radius = s * 0.045f)
        }
        ConsentGlyph.DATA -> {
            for (i in 0..2) {
                val y = s * (0.25f + i * 0.25f)
                drawLine(color, Offset(s * 0.16f, y), Offset(s * 0.84f, y), stroke, StrokeCap.Round)
                drawCircle(color, radius = s * 0.045f, center = Offset(s * 0.16f, y))
            }
        }
        ConsentGlyph.HONESTY -> {
            val path = Path().apply {
                moveTo(s * 0.16f, s * 0.52f)
                lineTo(s * 0.40f, s * 0.76f)
                lineTo(s * 0.86f, s * 0.24f)
            }
            drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        ConsentGlyph.RIGHTS -> {
            val path = Path().apply {
                moveTo(s * 0.5f, s * 0.12f)
                lineTo(s * 0.84f, s * 0.28f)
                lineTo(s * 0.84f, s * 0.52f)
                quadraticBezierTo(s * 0.82f, s * 0.80f, s * 0.5f, s * 0.90f)
                quadraticBezierTo(s * 0.18f, s * 0.80f, s * 0.16f, s * 0.52f)
                lineTo(s * 0.16f, s * 0.28f)
                close()
            }
            drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round))
        }
    }
}
