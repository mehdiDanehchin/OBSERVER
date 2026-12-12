package com.observer.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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
import com.observer.core.designsystem.SectionTitle
import com.observer.core.designsystem.Spacing
import com.observer.core.model.ExperimentSession
import com.observer.core.model.ObserverResult
import com.observer.core.model.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HistoryUiState(
    val loading: Boolean = true,
    val sessions: List<ExperimentSession> = emptyList(),
    val error: String? = null,
)

class HistoryViewModel(private val repository: SessionRepository) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = when (val result = repository.getSessions()) {
                is ObserverResult.Success -> HistoryUiState(loading = false, sessions = result.value)
                is ObserverResult.Failure -> HistoryUiState(loading = false, error = result.error.toString())
            }
        }
    }
}

@Composable
fun HistoryScreen(
    repository: SessionRepository,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: HistoryViewModel = viewModel(
        factory = viewModelFactory { initializer { HistoryViewModel(repository) } },
    )
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    ObserverScreen {
        Spacer(Modifier.height(Spacing.sm.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SectionTitle(stringResource(R.string.history_title))
            TextButton(onClick = onBack) { Text(stringResource(R.string.history_back)) }
        }
        Spacer(Modifier.height(Spacing.sm.dp))
        when {
            state.loading -> Text(stringResource(R.string.history_loading))
            state.error != null -> Text(stringResource(R.string.history_error))
            state.sessions.isEmpty() -> InfoCard {
                Text(stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(Modifier.weight(1f)) {
                items(state.sessions) { session ->
                    InfoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${session.experimentId.value} · ${stringResource(statusRes(session.status.name))}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            TextButton(onClick = { onOpen(session.sessionId.value) }) {
                                Text(stringResource(R.string.history_open))
                            }
                        }
                        Text(
                            text = formatDate(session.startedAtEpochMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.history_responses, session.resumeCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(Spacing.sm.dp))
                }
            }
        }
    }
}

private fun statusRes(status: String): Int = when (status) {
    "COMPLETED" -> R.string.history_status_completed
    "ABORTED" -> R.string.history_status_aborted
    "INTERRUPTED" -> R.string.history_status_interrupted
    else -> R.string.history_status_running
}

private fun formatDate(epochMillis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(epochMillis))
