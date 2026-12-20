package com.observer.feature.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.observer.core.designsystem.Dimensions
import com.observer.core.designsystem.ObserverBrand
import com.observer.core.designsystem.ObserverDomainCard
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.ObserverSignalRule
import com.observer.core.designsystem.ObserverStatusPill
import com.observer.core.designsystem.ObserverUtilityButton
import com.observer.core.designsystem.QuietButton
import com.observer.core.designsystem.Radius
import com.observer.core.designsystem.SectionTitle
import com.observer.core.designsystem.Spacing
import com.observer.core.designsystem.StatusTone
import com.observer.core.designsystem.UtilityGlyph
import com.observer.core.model.CognitiveDomain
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
    experiments: List<ExperimentDescriptor>,
    onOpenDomain: (CognitiveDomain) -> Unit,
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
    val compactGrid = LocalConfiguration.current.screenWidthDp < 360
    val gridColumns = if (compactGrid) 1 else 2

    ObserverScreen {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(Spacing.sm.dp))
            ObserverBrand(tagline = stringResource(R.string.home_tagline))
            Spacer(Modifier.height(Spacing.md.dp))
            ObserverSignalRule()
            Spacer(Modifier.height(Spacing.lg.dp))

            if (state.interrupted != null) {
                Surface(
                    shape = RoundedCornerShape(Radius.panel.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)),
                ) {
                    Column(Modifier.padding(Spacing.md.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50)),
                            )
                            Spacer(Modifier.width(Spacing.sm.dp))
                            Text(
                                stringResource(R.string.home_resume_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.height(Spacing.sm.dp))
                        Text(
                            stringResource(R.string.home_resume_body, state.interrupted!!.resumeCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(Spacing.md.dp))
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
                }
                Spacer(Modifier.height(Spacing.lg.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionTitle(stringResource(R.string.home_domains_title))
                ObserverStatusPill(
                    text = stringResource(R.string.home_completed_count, state.completedCount),
                    tone = StatusTone.NEUTRAL,
                )
            }
            Spacer(Modifier.height(Spacing.sm.dp))

            // Domain cards are the first navigation level. Experiments are only revealed on
            // the domain page; the home screen never renders the flat experiment list.
            homeDomainOrder.chunked(gridColumns).forEachIndexed { rowIndex, domains ->
                if (rowIndex > 0) Spacer(Modifier.height(Dimensions.cardGap.dp))
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(Dimensions.cardGap.dp),
                ) {
                    domains.forEach { domain ->
                        val count = experiments.count { it.domain == domain }
                        HomeDomainCard(
                            domain = domain,
                            count = count,
                            onClick = if (count > 0) {
                                { onOpenDomain(domain) }
                            } else {
                                null
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    if (gridColumns == 2 && domains.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(Spacing.lg.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm.dp),
            ) {
                ObserverUtilityButton(
                    text = stringResource(R.string.home_history),
                    glyph = UtilityGlyph.HISTORY,
                    onClick = onHistory,
                    modifier = Modifier.weight(1f),
                )
                ObserverUtilityButton(
                    text = stringResource(R.string.home_settings),
                    glyph = UtilityGlyph.SETTINGS,
                    onClick = onSettings,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(Spacing.lg.dp))
        }
    }
}

@Composable
private fun HomeDomainCard(
    domain: CognitiveDomain,
    count: Int,
    onClick: (() -> Unit)?,
    modifier: Modifier,
) {
    ObserverDomainCard(
        title = stringResource(domain.titleRes()),
        meta = stringResource(domain.descriptionRes()),
        status = if (count > 0) {
            stringResource(R.string.home_domain_active_count, count)
        } else {
            stringResource(R.string.home_soon)
        },
        glyph = domain.glyph(),
        active = count > 0,
        onClick = onClick,
        modifier = modifier,
    )
}
