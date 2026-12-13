package com.observer.feature.results

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.observer.core.designsystem.InfoCard
import com.observer.core.designsystem.LabelValueRow
import com.observer.core.designsystem.LimitationCard
import com.observer.core.designsystem.MetricCard
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.PrimaryButton
import com.observer.core.designsystem.QuietButton
import com.observer.core.designsystem.SectionTitle
import com.observer.core.designsystem.Spacing
import com.observer.core.model.ExportService
import com.observer.core.model.SessionRepository
import com.observer.core.model.TrialBlock
import com.observer.experiments.stroop.StroopProtocol
import com.observer.experiments.visualsearch.SearchMetrics
import com.observer.experiments.signaldetection.SignalDetectionProtocol
import com.observer.experiments.visualsearch.VisualSearchProtocol
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun ResultsScreen(
    sessionId: String,
    repository: SessionRepository,
    exportService: ExportService,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
) {
    val viewModel: ResultsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { ResultsViewModel(sessionId, repository, exportService) }
        },
    )
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ResultsEffect.Share -> {
                    val uri = android.net.Uri.parse(effect.uri)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = if (effect.uri.endsWith("json")) "application/json" else "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, null))
                }
                ResultsEffect.Deleted -> onDeleted()
            }
        }
    }

    if (state.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text(stringResource(R.string.results_delete_title)) },
            text = { Text(stringResource(R.string.results_delete_body)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text(stringResource(R.string.results_delete_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text(stringResource(R.string.results_delete_no))
                }
            },
        )
    }

    val session = state.session
    val metrics = state.metrics
    val search = state.searchMetrics
    val detection = state.detectionMetrics
    val changeDetection = state.changeDetectionMetrics

    ObserverScreen {
        // Edge-to-edge stays on; only the content moves below the status bar.
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Spacer(Modifier.height(Spacing.sm.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SectionTitle(stringResource(R.string.results_title))
            TextButton(onClick = onBack) { Text(stringResource(R.string.results_back)) }
        }
        if (state.loading) {
            Box(Modifier.weight(1f), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text(stringResource(R.string.results_loading))
            }
            return@ObserverScreen
        }
        if (state.error != null && session == null) {
            Text(state.error.orEmpty(), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(Spacing.md.dp))
            QuietButton(stringResource(R.string.results_back), onBack)
            return@ObserverScreen
        }
        if (session == null || (metrics == null && search == null && detection == null && changeDetection == null)) return@ObserverScreen

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                InfoCard {
                    Text(
                        stringResource(R.string.results_session_header, session.sessionId.value.take(8)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(Spacing.xs.dp))
                    Text(
                        stringResource(
                            R.string.results_session_status,
                            session.status.name,
                            formatDate(session.startedAtEpochMillis),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { Spacer(Modifier.height(Spacing.md.dp)) }
            item { SectionTitle(stringResource(R.string.results_quality_title)) }
            item { Spacer(Modifier.height(Spacing.xs.dp)) }
            item {
                InfoCard {
                    LabelValueRow(
                        stringResource(R.string.results_main_presented),
                        (
                            metrics?.mainTrialsPresented
                                ?: search?.mainTrialsPresented
                                ?: detection?.mainTrialsPresented
                                ?: changeDetection?.mainTrialsPresented
                                ?: 0
                            ).toString(),
                    )
                    LabelValueRow(
                        stringResource(R.string.results_saved_responses),
                        state.responses.size.toString(),
                    )
                    if (detection != null) {
                        LabelValueRow(
                            stringResource(R.string.results_detection_valid_present),
                            detection.validPresentCount.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_detection_valid_absent),
                            detection.validAbsentCount.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_incorrect),
                            (detection.misses + detection.falseAlarms).toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_too_fast_search),
                            detection.exclusions.tooFast.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_too_slow_search),
                            detection.exclusions.tooSlow.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_missing_payload),
                            detection.exclusions.missingPayload.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_practice),
                            detection.exclusions.practice.toString(),
                        )
                    } else if (changeDetection != null) {
                        LabelValueRow(
                            stringResource(R.string.results_main_presented),
                            changeDetection.mainTrialsPresented.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_saved_responses),
                            state.responses.size.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_detection_valid_present),
                            changeDetection.validChangeCount.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_detection_valid_absent),
                            changeDetection.validNoChangeCount.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_too_fast_search),
                            changeDetection.exclusions.tooFast.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_too_slow_search),
                            changeDetection.exclusions.tooSlow.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_missing_payload),
                            changeDetection.exclusions.missingPayload.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_inconsistent_payload),
                            changeDetection.exclusions.inconsistentPayload.toString(),
                        )
                    } else if (search != null) {
                        LabelValueRow(
                            stringResource(R.string.results_correct_count),
                            search.correctCount.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_valid_rt),
                            search.validRtCount.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_incorrect),
                            search.exclusions.incorrect.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_too_fast_search),
                            search.exclusions.tooFast.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_too_slow_search),
                            search.exclusions.tooSlow.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_missing_payload),
                            search.exclusions.missingPayload.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_practice),
                            search.exclusions.practice.toString(),
                        )
                    } else {
                        LabelValueRow(
                            stringResource(R.string.results_incorrect),
                            metrics!!.exclusions.incorrect.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_too_fast),
                            metrics.exclusions.tooFast.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_too_slow),
                            metrics.exclusions.tooSlow.toString(),
                        )
                        LabelValueRow(
                            stringResource(R.string.results_practice),
                            metrics.exclusions.practice.toString(),
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(Spacing.md.dp)) }
            item { SectionTitle(stringResource(R.string.results_indicators_title)) }
            item { Spacer(Modifier.height(Spacing.xs.dp)) }

            if (metrics != null) {
                item {
                    MetricCard(
                        label = stringResource(R.string.results_accuracy),
                        value = metrics.accuracy?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                        detail = metrics.accuracyCi?.let {
                            stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), metrics.mainTrialsPresented)
                        },
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_median_congruent),
                        value = metrics.medianCongruentMs?.let { formatMs(it) } ?: "—",
                        detail = stringResource(R.string.results_n, metrics.congruentN),
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_median_incongruent),
                        value = metrics.medianIncongruentMs?.let { formatMs(it) } ?: "—",
                        detail = stringResource(R.string.results_n, metrics.incongruentN),
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_delta),
                        value = metrics.stroopDeltaMs?.let { formatMs(it) } ?: stringResource(R.string.results_insufficient),
                        detail = metrics.stroopDeltaCi?.let {
                            stringResource(R.string.results_ci_delta, formatMs(it.lower), formatMs(it.upper))
                        } ?: stringResource(R.string.results_insufficient_body),
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_variability),
                        value = metrics.madCongruentMs?.let { formatMs(it) } ?: "—",
                        detail = stringResource(
                            R.string.results_mad,
                            metrics.madCongruentMs?.let { formatMs(it) } ?: "—",
                            metrics.madIncongruentMs?.let { formatMs(it) } ?: "—",
                        ),
                    )
                }
            }

            if (search != null) {
                item {
                    MetricCard(
                        label = stringResource(R.string.results_accuracy),
                        value = search.accuracy?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                        detail = search.accuracyCi?.let {
                            stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), search.mainTrialsPresented)
                        },
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_search_median_present),
                        value = search.medianPresentMs?.let { formatMs(it) } ?: "—",
                        detail = stringResource(R.string.results_n, search.presentN),
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_search_median_absent),
                        value = search.medianAbsentMs?.let { formatMs(it) } ?: "—",
                        detail = stringResource(R.string.results_n, search.absentN),
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_search_slope_present),
                        value = search.slopePresentMsPerItem?.let { formatSlope(it) } ?: stringResource(R.string.results_insufficient),
                        detail = search.slopePresentCi?.let {
                            stringResource(R.string.results_ci_slope, formatSlope(it.lower), formatSlope(it.upper))
                        } ?: stringResource(R.string.results_search_insufficient_body),
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_search_slope_absent),
                        value = search.slopeAbsentMsPerItem?.let { formatSlope(it) } ?: stringResource(R.string.results_insufficient),
                        detail = search.slopeAbsentCi?.let {
                            stringResource(R.string.results_ci_slope, formatSlope(it.lower), formatSlope(it.upper))
                        } ?: stringResource(R.string.results_search_insufficient_body),
                    )
                }
                item { Spacer(Modifier.height(Spacing.md.dp)) }
                item { SectionTitle(stringResource(R.string.results_search_cells_title)) }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.results_condition), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.results_search_set_size), style = MaterialTheme.typography.bodySmall)
                        Text("n", style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.results_rt_column), style = MaterialTheme.typography.bodySmall)
                    }
                }
                items(search.cells) { cell ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            stringResource(
                                if (cell.condition == VisualSearchProtocol.PRESENT) R.string.results_search_present
                                else R.string.results_search_absent,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(cell.setSize.toString(), style = MaterialTheme.typography.bodySmall)
                        Text(cell.n.toString(), style = MaterialTheme.typography.bodySmall)
                        Text(
                            cell.medianRtMs?.let { formatMs(it) } ?: "—",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }
            }

            if (detection != null) {
                item {
                    MetricCard(
                        label = stringResource(R.string.results_detection_hit_rate),
                        value = detection.hitRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                        detail = detection.hitRateCi?.let {
                            stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), detection.validPresentCount)
                        },
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_detection_false_alarm_rate),
                        value = detection.falseAlarmRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                        detail = detection.falseAlarmRateCi?.let {
                            stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), detection.validAbsentCount)
                        },
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_detection_miss_rate),
                        value = detection.missRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                        detail = detection.missRateCi?.let {
                            stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), detection.validPresentCount)
                        },
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_detection_correct_rejection_rate),
                        value = detection.correctRejectionRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                        detail = detection.correctRejectionRateCi?.let {
                            stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), detection.validAbsentCount)
                        },
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_detection_dprime),
                        value = detection.dPrime?.let { String.format(Locale.US, "%.2f", it) } ?: stringResource(R.string.results_insufficient),
                        detail = detection.dPrimeCi?.let {
                            stringResource(R.string.results_ci_delta, String.format(Locale.US, "%.2f", it.lower), String.format(Locale.US, "%.2f", it.upper))
                        } ?: stringResource(R.string.results_insufficient_body),
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_detection_criterion),
                        value = detection.criterion?.let { String.format(Locale.US, "%.2f", it) } ?: stringResource(R.string.results_insufficient),
                        detail = detection.criterionCi?.let {
                            stringResource(R.string.results_ci_delta, String.format(Locale.US, "%.2f", it.lower), String.format(Locale.US, "%.2f", it.upper))
                        },
                    )
                }
                item { Spacer(Modifier.height(Spacing.md.dp)) }
                item { SectionTitle(stringResource(R.string.results_detection_counts_title)) }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.results_detection_hits), style = MaterialTheme.typography.bodySmall)
                        Text(detection.hits.toString(), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.results_detection_misses), style = MaterialTheme.typography.bodySmall)
                        Text(detection.misses.toString(), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.results_detection_false_alarms), style = MaterialTheme.typography.bodySmall)
                        Text(detection.falseAlarms.toString(), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.results_detection_correct_rejections), style = MaterialTheme.typography.bodySmall)
                        Text(detection.correctRejections.toString(), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (changeDetection != null) {
                item {
                    MetricCard(
                        label = stringResource(R.string.results_accuracy),
                        value = changeDetection.accuracy?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                        detail = changeDetection.accuracyCi?.let {
                            stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), changeDetection.mainTrialsPresented)
                        },
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_detection_dprime),
                        value = changeDetection.dPrime?.let { String.format(Locale.US, "%.2f", it) } ?: stringResource(R.string.results_insufficient),
                        detail = changeDetection.dPrimeCi?.let {
                            stringResource(R.string.results_ci_delta, String.format(Locale.US, "%.2f", it.lower), String.format(Locale.US, "%.2f", it.upper))
                        } ?: stringResource(R.string.results_insufficient_body),
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_detection_criterion),
                        value = changeDetection.criterion?.let { String.format(Locale.US, "%.2f", it) } ?: stringResource(R.string.results_insufficient),
                        detail = changeDetection.criterionCi?.let {
                            stringResource(R.string.results_ci_delta, String.format(Locale.US, "%.2f", it.lower), String.format(Locale.US, "%.2f", it.upper))
                        },
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_cd_k),
                        value = changeDetection.kOverall?.let { String.format(Locale.US, "%.2f", it) } ?: stringResource(R.string.results_insufficient),
                        detail = null,
                    )
                }
                item { Spacer(Modifier.height(Spacing.sm.dp)) }
                item {
                    MetricCard(
                        label = stringResource(R.string.results_cd_median_rt),
                        value = changeDetection.rtOverall.medianMs?.let { formatMs(it) } ?: "—",
                        detail = stringResource(R.string.results_n, changeDetection.rtOverall.count),
                    )
                }
            }

            if (metrics != null) {
                item { Spacer(Modifier.height(Spacing.md.dp)) }
                item { SectionTitle(stringResource(R.string.results_distribution_title)) }
                item {
                    DistributionPlot(
                        congruent = state.responses
                            .filter { it.block == TrialBlock.MAIN && it.isCorrect && it.condition == StroopProtocol.CONGRUENT }
                            .mapNotNull { it.reactionTimeMs },
                        incongruent = state.responses
                            .filter { it.block == TrialBlock.MAIN && it.isCorrect && it.condition == StroopProtocol.INCONGRUENT }
                            .mapNotNull { it.reactionTimeMs },
                    )
                }
            }
            item { Spacer(Modifier.height(Spacing.md.dp)) }
            item { SectionTitle(stringResource(R.string.results_interpretation_title)) }
            item {
                InfoCard {
                    Text(
                        if (detection != null) {
                            stringResource(
                                R.string.results_detection_interpretation,
                                detection.dPrime?.let { String.format(Locale.US, "%.2f", it) }
                                    ?: stringResource(R.string.results_insufficient),
                                detection.criterion?.let { String.format(Locale.US, "%.2f", it) }
                                    ?: stringResource(R.string.results_insufficient),
                            )
                        } else if (search != null) {
                            stringResource(
                                R.string.results_search_interpretation,
                                search.slopePresentMsPerItem?.let { formatSlope(it) }
                                    ?: stringResource(R.string.results_insufficient),
                                search.slopeAbsentMsPerItem?.let { formatSlope(it) }
                                    ?: stringResource(R.string.results_insufficient),
                            )
                        } else {
                            stringResource(
                                R.string.results_interpretation_body,
                                metrics?.stroopDeltaMs?.let { formatMs(it) } ?: stringResource(R.string.results_insufficient),
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            item { Spacer(Modifier.height(Spacing.md.dp)) }
            item {
                LimitationCard(
                    title = stringResource(R.string.results_limitation_title),
                    text = stringResource(
                        if (changeDetection != null) R.string.results_detection_limitation
                        else if (detection != null) R.string.results_detection_limitation
                        else if (search != null) R.string.results_search_limitation
                        else R.string.results_limitation,
                    ),
                )
            }
            item { Spacer(Modifier.height(Spacing.md.dp)) }
            item { SectionTitle(stringResource(R.string.results_trials_title)) }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.results_trial_index), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.results_condition), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.results_correct_short), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.results_rt_column), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(state.responses) { response ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(response.trialIndex.toString(), style = MaterialTheme.typography.bodySmall)
                    Text(
                        when {
                            changeDetection != null -> response.condition
                            detection != null -> stringResource(
                                if (response.condition == SignalDetectionProtocol.SIGNAL_PRESENT) R.string.results_detection_signal
                                else R.string.results_detection_noise,
                            )
                            search != null -> stringResource(
                                if (response.condition == VisualSearchProtocol.PRESENT) R.string.results_search_present
                                else R.string.results_search_absent,
                            )
                            response.condition == StroopProtocol.CONGRUENT -> stringResource(R.string.results_congruent)
                            else -> stringResource(R.string.results_incongruent)
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        stringResource(if (response.isCorrect) R.string.results_yes else R.string.results_no),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        response.reactionTimeMs?.let { formatMs(it) } ?: "—",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            }
            item { Spacer(Modifier.height(Spacing.md.dp)) }
            item { SectionTitle(stringResource(R.string.results_metadata_title)) }
            item {
                InfoCard {
                    LabelValueRow(stringResource(R.string.results_protocol), "${session.protocolVersion.value} / ${session.protocolHash.value.take(12)}")
                    LabelValueRow(stringResource(R.string.results_scoring_version), session.scoringVersion.value)
                    LabelValueRow(stringResource(R.string.results_app_version), session.applicationVersion)
                    LabelValueRow(stringResource(R.string.results_seed), session.randomSeed.toString())
                    LabelValueRow(
                        stringResource(R.string.results_device),
                        "${session.device.manufacturer} ${session.device.model} · API ${session.device.androidApi}",
                    )
                    LabelValueRow(stringResource(R.string.results_refresh_rate), "${session.device.refreshRateHz} Hz")
                }
            }
            item { Spacer(Modifier.height(Spacing.md.dp)) }
            item { SectionTitle(stringResource(R.string.results_actions_title)) }
            item { Spacer(Modifier.height(Spacing.xs.dp)) }
            item {
                PrimaryButton(
                    text = stringResource(R.string.results_export_csv),
                    enabled = !state.exporting,
                    onClick = viewModel::exportCsv,
                )
            }
            item { Spacer(Modifier.height(Spacing.sm.dp)) }
            item {
                QuietButton(
                    text = stringResource(R.string.results_export_json),
                    enabled = !state.exporting,
                    onClick = viewModel::exportJson,
                )
            }
            item { Spacer(Modifier.height(Spacing.sm.dp)) }
            item {
                QuietButton(
                    text = stringResource(R.string.results_delete),
                    onClick = viewModel::requestDelete,
                )
            }
            item { Spacer(Modifier.height(Spacing.lg.dp)) }
        }
    }
}

@Composable
private fun DistributionPlot(congruent: List<Double>, incongruent: List<Double>) {
    val congruentColor = MaterialTheme.colorScheme.primary
    val incongruentColor = MaterialTheme.colorScheme.error
    val axisColor = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .padding(vertical = Spacing.xs.dp),
    ) {
        Canvas(Modifier.fillMaxWidth().height(100.dp)) {
            val maxRt = 3_000.0
            drawLine(
                color = axisColor,
                start = Offset(0f, size.height - 8.dp.toPx()),
                end = Offset(size.width, size.height - 8.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
            fun draw(values: List<Double>, y: Float, color: Color) {
                values.forEachIndexed { index, rt ->
                    val x = ((rt / maxRt).coerceIn(0.0, 1.0) * size.width).toFloat()
                    val jitter = ((index % 7) - 3) * 2.dp.toPx()
                    drawCircle(color = color, radius = 2.5.dp.toPx(), center = Offset(x, y + jitter))
                }
            }
            draw(congruent, size.height * 0.3f, congruentColor)
            draw(incongruent, size.height * 0.62f, incongruentColor)
        }
    }
    Text(
        stringResource(R.string.results_distribution_caption),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// Isolation marks keep "448 ms" in reading order inside right-to-left Persian text.
private fun formatMs(value: Double): String =
    "\u2066" + String.format(Locale.US, "%.0f ms", value) + "\u2069"

private fun formatSlope(value: Double): String =
    "\u2066" + String.format(Locale.US, "%.1f ms/item", value) + "\u2069"

private fun formatPercent(value: Double): String =
    "\u2066" + String.format(Locale.US, "%.1f%%", value * 100) + "\u2069"

private fun formatDate(epochMillis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    formatter.timeZone = TimeZone.getDefault()
    return formatter.format(Date(epochMillis))
}
