package com.observer.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.observer.core.designsystem.InfoCard
import com.observer.core.designsystem.LabelValueRow
import com.observer.core.designsystem.ObserverScreen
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SectionTitle(stringResource(R.string.settings_title))
            TextButton(onClick = onBack) { Text(stringResource(R.string.settings_back)) }
        }
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.settings_dark_theme), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = darkTheme != false, onCheckedChange = viewModel::setDarkTheme)
                }
            }
            Spacer(Modifier.height(Spacing.md.dp))
            SectionTitle(stringResource(R.string.settings_language))
            Spacer(Modifier.height(Spacing.xs.dp))
            InfoCard {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm.dp)) {
                    FilterChip(
                        selected = language == AppLanguage.PERSIAN,
                        onClick = {
                            if (language != AppLanguage.PERSIAN) {
                                LanguageStore.write(context, AppLanguage.PERSIAN)
                                language = AppLanguage.PERSIAN
                                onLanguageChanged()
                            }
                        },
                        label = { Text(stringResource(R.string.settings_language_fa)) },
                    )
                    FilterChip(
                        selected = language == AppLanguage.ENGLISH,
                        onClick = {
                            if (language != AppLanguage.ENGLISH) {
                                LanguageStore.write(context, AppLanguage.ENGLISH)
                                language = AppLanguage.ENGLISH
                                onLanguageChanged()
                            }
                        },
                        label = { Text(stringResource(R.string.settings_language_en)) },
                    )
                }
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    stringResource(R.string.settings_language_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.md.dp))
            SectionTitle(stringResource(R.string.settings_privacy_title))
            Spacer(Modifier.height(Spacing.xs.dp))
            InfoCard {
                Text(stringResource(R.string.settings_privacy_body), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(Spacing.md.dp))
            SectionTitle(stringResource(R.string.settings_about_title))
            Spacer(Modifier.height(Spacing.xs.dp))
            InfoCard {
                Text(stringResource(R.string.settings_about_body), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(Spacing.sm.dp))
                LabelValueRow(stringResource(R.string.settings_version), appVersion)
                LabelValueRow(stringResource(R.string.settings_claims), stringResource(R.string.settings_claims_value))
                LabelValueRow(stringResource(R.string.settings_protocol), "P01 · 1.0.0")
                LabelValueRow(stringResource(R.string.settings_scoring), "1.0.0")
            }
            Spacer(Modifier.height(Spacing.lg.dp))
        }
    }
}
