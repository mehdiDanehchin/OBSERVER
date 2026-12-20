package com.observer.feature.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.observer.core.designsystem.ObserverEmptyPanel
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.ObserverSignalRule
import com.observer.core.designsystem.ObserverStatusPill
import com.observer.core.designsystem.ObserverTopBar
import com.observer.core.designsystem.Radius
import com.observer.core.designsystem.Spacing
import com.observer.core.designsystem.StatusTone
import com.observer.core.model.ExperimentSession
import com.observer.core.model.ObserverResult
import com.observer.core.model.SessionRepository
import com.observer.core.model.SessionStatus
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
        ObserverTopBar(
            title = stringResource(R.string.history_title),
            backLabel = stringResource(R.string.history_back),
            onBack = onBack,
            overline = stringResource(R.string.history_overline),
        )
        Spacer(Modifier.height(Spacing.md.dp))
        ObserverSignalRule()
        Spacer(Modifier.height(Spacing.md.dp))
        when {
            state.loading -> Text(
                stringResource(R.string.history_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.error != null -> ObserverEmptyPanel(stringResource(R.string.history_error))
            state.sessions.isEmpty() -> ObserverEmptyPanel(stringResource(R.string.history_empty))
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm.dp),
            ) {
                items(state.sessions) { session -> SessionCard(session = session, onOpen = { onOpen(session.sessionId.value) }) }
                item { Spacer(Modifier.height(Spacing.md.dp)) }
            }
        }
    }
}

@Composable
private fun SessionCard(session: ExperimentSession, onOpen: () -> Unit) {
    val completed = session.status == SessionStatus.COMPLETED
    val statusColor = when (session.status) {
        SessionStatus.COMPLETED -> MaterialTheme.colorScheme.primary
        SessionStatus.ABORTED, SessionStatus.INTERRUPTED -> MaterialTheme.colorScheme.tertiary
        SessionStatus.RUNNING -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dateTint = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(Radius.panel.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(Spacing.md.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .width(3.dp)
                            .height(30.dp)
                            .background(statusColor, RoundedCornerShape(2.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        session.experimentId.value,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                ObserverStatusPill(
                    text = stringResource(statusRes(session.status.name)),
                    tone = if (completed) StatusTone.ACTIVE else StatusTone.SOON,
                )
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(13.dp)) {
                    val stroke = 1.3.dp.toPx()
                    drawCircle(dateTint, radius = size.minDimension * 0.42f, style = Stroke(stroke))
                    drawLine(dateTint, Offset(size.width * 0.5f, size.height * 0.5f), Offset(size.width * 0.5f, size.height * 0.27f), stroke, StrokeCap.Round)
                    drawLine(dateTint, Offset(size.width * 0.5f, size.height * 0.5f), Offset(size.width * 0.68f, size.height * 0.60f), stroke, StrokeCap.Round)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    formatDate(session.startedAtEpochMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            Spacer(Modifier.height(Spacing.xs.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.history_responses, session.resumeCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onOpen) {
                    Text(
                        stringResource(R.string.history_open),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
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
