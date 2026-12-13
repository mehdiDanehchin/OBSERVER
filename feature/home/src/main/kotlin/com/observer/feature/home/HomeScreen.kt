package com.observer.feature.home

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.observer.core.designsystem.InfoCard
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.PrimaryButton
import com.observer.core.designsystem.QuietButton
import com.observer.core.designsystem.SectionTitle
import com.observer.core.designsystem.Spacing
import com.observer.core.model.ExperimentSession
import com.observer.core.model.ObserverResult
import com.observer.core.model.SessionRepository
import com.observer.core.model.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val interrupted: ExperimentSession? = null,
    val completedCount: Int = 0,
)

class HomeViewModel(private val repository: SessionRepository) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            // No runner is active on the home screen, so any RUNNING row is stale.
            repository.markInterruptedOlderThan(System.currentTimeMillis())
            val sessions = when (val result = repository.getSessions()) {
                is ObserverResult.Success -> result.value
                is ObserverResult.Failure -> emptyList()
            }
            _state.value = HomeUiState(
                loading = false,
                interrupted = sessions.firstOrNull { it.status == SessionStatus.INTERRUPTED },
                completedCount = sessions.count { it.status == SessionStatus.COMPLETED },
            )
        }
    }
}

@Composable
fun HomeScreen(
    repository: SessionRepository,
    onStart: () -> Unit,
    onStartSearch: () -> Unit,
    onStartDetection: () -> Unit,
    onStartChange: () -> Unit,
    onResume: (String, String) -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer { HomeViewModel(repository) }
        },
    )
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }

    ObserverScreen {
        Spacer(Modifier.height(Spacing.lg.dp))
        Text("OBSERVER", style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.home_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.lg.dp))
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        ) {
            if (state.interrupted != null) {
                InfoCard {
                    Text(
                        stringResource(R.string.home_resume_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        stringResource(R.string.home_resume_body, state.interrupted!!.resumeCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Spacing.sm.dp))
                    QuietButton(
                        text = stringResource(R.string.home_resume_button),
                        onClick = {
                            onResume(
                                state.interrupted!!.sessionId.value,
                                state.interrupted!!.experimentId.value,
                            )
                        },
                    )
                }
                Spacer(Modifier.height(Spacing.md.dp))
            }
            SectionTitle(stringResource(R.string.home_domains_title))
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                Text(stringResource(R.string.home_perception_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    stringResource(R.string.home_perception_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                Text(stringResource(R.string.home_reasoning_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.home_soon),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                Text(stringResource(R.string.home_decision_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.home_soon),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                Text(stringResource(R.string.home_memory_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.home_soon),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.lg.dp))
            SectionTitle(stringResource(R.string.home_experiment_title))
            Spacer(Modifier.height(Spacing.xs.dp))
            Text(
                stringResource(R.string.home_experiment_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(Spacing.md.dp))
        PrimaryButton(stringResource(R.string.home_start), onStart)
        Spacer(Modifier.height(Spacing.sm.dp))
        QuietButton(stringResource(R.string.home_search_start), onStartSearch)
        Spacer(Modifier.height(Spacing.sm.dp))
        QuietButton(stringResource(R.string.home_detection_start), onStartDetection)
        Spacer(Modifier.height(Spacing.sm.dp))
        QuietButton(stringResource(R.string.home_change_start), onStartChange)
        Spacer(Modifier.height(Spacing.sm.dp))
        QuietButton(stringResource(R.string.home_history), onHistory)
        Spacer(Modifier.height(Spacing.sm.dp))
        QuietButton(stringResource(R.string.home_settings), onSettings)
        Spacer(Modifier.height(Spacing.md.dp))
    }
}
