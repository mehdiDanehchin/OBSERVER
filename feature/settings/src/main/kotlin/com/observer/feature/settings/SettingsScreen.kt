package com.observer.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.observer.core.datastore.AppLanguage
import com.observer.core.datastore.LanguageStore
import com.observer.core.datastore.ObserverPreferences
import com.observer.core.designsystem.Dimensions
import com.observer.core.designsystem.LabelValueRow
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.ObserverSignalRule
import com.observer.core.designsystem.ObserverTopBar
import com.observer.core.designsystem.Radius
import com.observer.core.designsystem.SectionTitle
import com.observer.core.designsystem.Spacing
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val preferences: ObserverPreferences) : ViewModel() {
    val darkTheme: StateFlow<Boolean?> = preferences.darkTheme
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setDarkTheme(value: Boolean) {
        viewModelScope.launch { preferences.setDarkTheme(value) }
    }
}

@Composable
fun SettingsScreen(
    preferences: ObserverPreferences,
    appVersion: String,
    onBack: () -> Unit,
    onLanguageChanged: () -> Unit,
) {
    val viewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { SettingsViewModel(preferences) } },
    )
    val darkTheme by viewModel.darkTheme.collectAsState()
    val context = LocalContext.current
    var language by remember { mutableStateOf(LanguageStore.read(context)) }

    ObserverScreen {
        Spacer(Modifier.height(Spacing.sm.dp))
        ObserverTopBar(
            title = stringResource(R.string.settings_title),
            backLabel = stringResource(R.string.settings_back),
            onBack = onBack,
            overline = stringResource(R.string.settings_overline),
        )
        Spacer(Modifier.height(Spacing.md.dp))
        ObserverSignalRule()
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(Spacing.md.dp))
            SectionTitle(stringResource(R.string.settings_dark_theme))
            Spacer(Modifier.height(Spacing.sm.dp))
            SettingsSurface {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.settings_theme_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = darkTheme != false,
                        onCheckedChange = viewModel::setDarkTheme,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(Spacing.lg.dp))
            SectionTitle(stringResource(R.string.settings_language))
            Spacer(Modifier.height(Spacing.sm.dp))
            SettingsSurface {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm.dp)) {
                    LanguageOption(
                        label = stringResource(R.string.settings_language_fa),
                        selected = language == AppLanguage.PERSIAN,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (language != AppLanguage.PERSIAN) {
                                LanguageStore.write(context, AppLanguage.PERSIAN)
                                language = AppLanguage.PERSIAN
                                onLanguageChanged()
                            }
                        },
                    )
                    LanguageOption(
                        label = stringResource(R.string.settings_language_en),
                        selected = language == AppLanguage.ENGLISH,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (language != AppLanguage.ENGLISH) {
                                LanguageStore.write(context, AppLanguage.ENGLISH)
                                language = AppLanguage.ENGLISH
                                onLanguageChanged()
                            }
                        },
                    )
                }
                Spacer(Modifier.height(Spacing.md.dp))
                Text(
                    stringResource(R.string.settings_language_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(Spacing.lg.dp))
            SectionTitle(stringResource(R.string.settings_privacy_title))
            Spacer(Modifier.height(Spacing.sm.dp))
            SettingsSurface {
                Text(
                    stringResource(R.string.settings_privacy_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(Spacing.lg.dp))
            SectionTitle(stringResource(R.string.settings_about_title))
            Spacer(Modifier.height(Spacing.sm.dp))
            SettingsSurface {
                Text(
                    stringResource(R.string.settings_about_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.sm.dp))
                LabelValueRow(stringResource(R.string.settings_version), appVersion)
                LabelValueRow(stringResource(R.string.settings_claims), stringResource(R.string.settings_claims_value))
            }
            Spacer(Modifier.height(Spacing.lg.dp))
        }
    }
}

@Composable
private fun SettingsSurface(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.panel.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(Spacing.md.dp)) { content() }
    }
}

@Composable
private fun LanguageOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(Radius.button.dp),
        color = if (selected) accent.copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) accent.copy(alpha = 0.50f) else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Canvas(Modifier.size(12.dp)) {
                    val stroke = 1.7.dp.toPx()
                    drawLine(
                        accent,
                        Offset(size.width * 0.12f, size.height * 0.55f),
                        Offset(size.width * 0.42f, size.height * 0.82f),
                        stroke,
                        StrokeCap.Round,
                    )
                    drawLine(
                        accent,
                        Offset(size.width * 0.42f, size.height * 0.82f),
                        Offset(size.width * 0.88f, size.height * 0.22f),
                        stroke,
                        StrokeCap.Round,
                    )
                }
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else secondary,
            )
        }
    }
}
