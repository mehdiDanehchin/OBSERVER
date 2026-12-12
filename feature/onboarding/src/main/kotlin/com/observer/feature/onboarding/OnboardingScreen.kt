package com.observer.feature.onboarding

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.observer.core.datastore.ObserverPreferences
import com.observer.core.designsystem.InfoCard
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.PrimaryButton
import com.observer.core.designsystem.SectionTitle
import com.observer.core.designsystem.Spacing
import kotlinx.coroutines.launch

class OnboardingViewModel(private val preferences: ObserverPreferences) : ViewModel() {
    fun accept(onDone: () -> Unit) {
        viewModelScope.launch {
            preferences.acceptConsent()
            preferences.ensureParticipantId()
            onDone()
        }
    }
}

@Composable
fun OnboardingScreen(
    preferences: ObserverPreferences,
    onDone: () -> Unit,
) {
    val viewModel: OnboardingViewModel = viewModel(
        factory = viewModelFactory {
            initializer { OnboardingViewModel(preferences) }
        },
    )
    var accepted by remember { mutableStateOf(false) }

    ObserverScreen {
        Spacer(Modifier.height(Spacing.lg.dp))
        SectionTitle(stringResource(R.string.onboarding_title))
        Spacer(Modifier.height(Spacing.sm.dp))
        Text(
            stringResource(R.string.onboarding_tagline),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.md.dp))
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        ) {
            InfoCard {
                Text(stringResource(R.string.onboarding_purpose_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(stringResource(R.string.onboarding_purpose_body), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                Text(stringResource(R.string.onboarding_data_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(stringResource(R.string.onboarding_data_body), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                Text(stringResource(R.string.onboarding_honesty_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(stringResource(R.string.onboarding_honesty_body), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                Text(stringResource(R.string.onboarding_rights_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(stringResource(R.string.onboarding_rights_body), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(Spacing.md.dp))
        androidx.compose.foundation.layout.Row(modifier = Modifier.padding(vertical = Spacing.xs.dp)) {
            Checkbox(checked = accepted, onCheckedChange = { accepted = it })
            Text(
                stringResource(R.string.onboarding_consent_checkbox),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = Spacing.xs.dp, top = 12.dp),
            )
        }
        PrimaryButton(
            text = stringResource(R.string.onboarding_accept),
            enabled = accepted,
            onClick = { viewModel.accept(onDone) },
        )
        Spacer(Modifier.height(Spacing.md.dp))
    }
}
