package com.observer.feature.results

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.observer.core.designsystem.ActionRow
import com.observer.core.designsystem.BannerTone
import com.observer.core.designsystem.InfoCard
import com.observer.core.designsystem.LabelValueRow
import com.observer.core.designsystem.LimitationCard
import com.observer.core.designsystem.MetricGrid
import com.observer.core.designsystem.MetricItem
import com.observer.core.designsystem.MetricTone
import com.observer.core.designsystem.ObserverEmptyPanel
import com.observer.core.designsystem.ObserverEyebrow
import com.observer.core.designsystem.ObserverLogo
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.ObserverSignalRule
import com.observer.core.designsystem.ObserverStatusPill
import com.observer.core.designsystem.ObserverTopBar
import com.observer.core.designsystem.PrimaryButton
import com.observer.core.designsystem.QuietButton
import com.observer.core.designsystem.Radius
import com.observer.core.designsystem.ResultsTable
import com.observer.core.designsystem.SectionTitle
import com.observer.core.designsystem.Spacing
import com.observer.core.designsystem.StatusBanner
import com.observer.core.designsystem.StatusTone
import com.observer.core.designsystem.TableCell
import com.observer.core.designsystem.TableColumn
import com.observer.core.designsystem.TableRowData
import com.observer.core.model.ExportService
import com.observer.core.model.ResponseValidity
import com.observer.core.model.SessionRepository
import com.observer.core.model.SessionStatus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import com.observer.experiments.baserate.BaseRateScenarios
import com.observer.experiments.capture.CaptureProtocol
import com.observer.experiments.changedetection.ChangeDetectionProtocol
import com.observer.experiments.signaldetection.SignalDetectionProtocol
import com.observer.experiments.stroop.StroopProtocol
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
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(Radius.panel.dp),
            tonalElevation = 0.dp,
            title = { Text(stringResource(R.string.results_delete_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    stringResource(R.string.results_delete_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text(
                        stringResource(R.string.results_delete_yes),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text(stringResource(R.string.results_delete_no), style = MaterialTheme.typography.labelLarge)
                }
            },
        )
    }

    val session = state.session
    val metrics = state.metrics
    val search = state.searchMetrics
    val detection = state.detectionMetrics
    val changeDetection = state.changeDetectionMetrics
    val capture = state.captureMetrics
    val baseRate = state.baseRateMetrics
    val bayes = state.bayesMetrics
    val confirmation = state.confirmationMetrics
    val language = LocalConfiguration.current.locales[0].language

    ObserverScreen {
        Spacer(Modifier.height(Spacing.sm.dp))
        ObserverTopBar(
            title = stringResource(R.string.results_title),
            backLabel = stringResource(R.string.results_back),
            onBack = onBack,
            overline = stringResource(R.string.results_overline),
        )
        Spacer(Modifier.height(Spacing.sm.dp))
        ObserverSignalRule()
        Spacer(Modifier.height(Spacing.xs.dp))
        if (state.loading) {
            ResultsLoading()
            return@ObserverScreen
        }
        if (session == null) {
            ResultsMessage(
                title = stringResource(R.string.results_error_title),
                body = state.error ?: stringResource(R.string.results_empty_body),
                onBack = onBack,
            )
            return@ObserverScreen
        }
        if (metrics == null && search == null && detection == null && changeDetection == null &&
            capture == null && baseRate == null && bayes == null && confirmation == null
        ) {
            ResultsMessage(
                title = stringResource(R.string.results_empty_title),
                body = stringResource(R.string.results_empty_body),
                onBack = onBack,
            )
            return@ObserverScreen
        }

        val flags = declaredFlags(state)
        val hardIssues = hardIssueCount(state)
        val quality = qualityState(session.status, flags, hardIssues, state)

        LazyColumn(modifier = Modifier.weight(1f)) {
            item { SessionSummaryCard(session = session) }
            item { Spacer(Modifier.height(Spacing.sm.dp)) }
            item { QualityBanner(quality = quality) }
            item { Spacer(Modifier.height(Spacing.md.dp)) }
            item { SectionTitle(stringResource(R.string.results_quality_title)) }
            item { Spacer(Modifier.height(Spacing.xs.dp)) }
            item { QualityCountsCard(state) }
            item { Spacer(Modifier.height(Spacing.lg.dp)) }

            item {
                SectionTitle(
                    stringResource(
                        when {
                            capture != null -> R.string.results_p05_primary_title
                            baseRate != null -> R.string.results_r01_title
                            bayes != null -> R.string.results_r02_title
                            confirmation != null -> R.string.results_r03_title
                            else -> R.string.results_indicators_title
                        },
                    ),
                )
            }
            item { Spacer(Modifier.height(Spacing.xs.dp)) }
            when {
                metrics != null -> item { StroopResultsSection(metrics, state.responses) }
                search != null -> item { SearchResultsSection(search) }
                detection != null -> item { DetectionResultsSection(detection) }
                changeDetection != null -> item { ChangeDetectionResultsSection(changeDetection) }
                capture != null -> item { CaptureResultsSection(capture) }
                baseRate != null -> item { BaseRateResultsSection(baseRate, flags, language) }
                bayes != null -> item { BayesResultsSection(bayes, flags, language) }
                confirmation != null -> item { ConfirmationResultsSection(confirmation, flags, language) }
            }

            item { Spacer(Modifier.height(Spacing.lg.dp)) }
            item { SectionTitle(stringResource(R.string.results_interpretation_title)) }
            item { Spacer(Modifier.height(Spacing.xs.dp)) }
            item { InterpretationCard(state, language) }
            item { Spacer(Modifier.height(Spacing.md.dp)) }
            item {
                LimitationCard(
                    title = stringResource(R.string.results_limitation_title),
                    text = stringResource(limitationRes(state)),
                )
            }

            // R02 and R03 report self-report estimates/choices, not right-or-wrong answers, so the
            // binary correct/incorrect table would be misleading. Their own sections render the
            // trial-level detail.
            if (bayes == null && confirmation == null) {
                item { Spacer(Modifier.height(Spacing.lg.dp)) }
                item { SectionTitle(stringResource(R.string.results_trials_title)) }
                item { Spacer(Modifier.height(Spacing.xs.dp)) }
                item { TrialTableHeader() }
                items(state.responses) { response ->
                    TrialTableRow(state, response)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                }
                if (state.responses.isEmpty()) {
                    item { TableEmpty(stringResource(R.string.results_table_empty)) }
                }
            }

            item { Spacer(Modifier.height(Spacing.lg.dp)) }
            item { SectionTitle(stringResource(R.string.results_metadata_title)) }
            item { Spacer(Modifier.height(Spacing.xs.dp)) }
            item { MetadataCard(session) }
            item { Spacer(Modifier.height(Spacing.lg.dp)) }
            item { SectionTitle(stringResource(R.string.results_actions_title)) }
            item { Spacer(Modifier.height(Spacing.xs.dp)) }
            item {
                ActionRow(
                    title = stringResource(R.string.results_export_csv),
                    description = stringResource(R.string.results_export_csv_desc),
                    actionLabel = stringResource(R.string.results_export_action),
                    enabled = !state.exporting,
                    onClick = viewModel::exportCsv,
                )
            }
            item { Spacer(Modifier.height(Spacing.sm.dp)) }
            item {
                ActionRow(
                    title = stringResource(R.string.results_export_json),
                    description = stringResource(R.string.results_export_json_desc),
                    actionLabel = stringResource(R.string.results_export_action),
                    enabled = !state.exporting,
                    onClick = viewModel::exportJson,
                )
            }
            item { Spacer(Modifier.height(Spacing.sm.dp)) }
            item {
                ActionRow(
                    title = stringResource(R.string.results_delete),
                    description = stringResource(R.string.results_delete_desc),
                    actionLabel = stringResource(R.string.results_delete_action),
                    destructive = true,
                    onClick = viewModel::requestDelete,
                )
            }
            item { Spacer(Modifier.height(Spacing.lg.dp)) }
        }
    }
}

@Composable
private fun ColumnScope.ResultsLoading() {
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ObserverLogo(size = 40.dp)
            Spacer(Modifier.height(Spacing.md.dp))
            Text(
                stringResource(R.string.results_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ColumnScope.ResultsMessage(title: String, body: String, onBack: () -> Unit) {
    Column(Modifier.weight(1f).fillMaxWidth()) {
        Spacer(Modifier.height(Spacing.lg.dp))
        StatusBanner(title = title, body = body, tone = BannerTone.ERROR)
        Spacer(Modifier.height(Spacing.md.dp))
        QuietButton(stringResource(R.string.results_back), onBack)
    }
}

@Composable
private fun SessionSummaryCard(session: com.observer.core.model.ExperimentSession) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.panel.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(Spacing.md.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.results_session_header, session.sessionId.value.take(8)),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(Spacing.xs.dp))
                    Text(
                        formatDate(session.startedAtEpochMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ObserverStatusPill(
                    text = sessionStatusLabel(session.status),
                    tone = when (session.status) {
                        SessionStatus.COMPLETED -> StatusTone.ACTIVE
                        SessionStatus.RUNNING -> StatusTone.NEUTRAL
                        SessionStatus.ABORTED, SessionStatus.INTERRUPTED -> StatusTone.SOON
                    },
                )
            }
            Spacer(Modifier.height(Spacing.md.dp))
            ObserverSignalRule()
            Spacer(Modifier.height(Spacing.sm.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .background(accent, RoundedCornerShape(2.dp)),
                )
                Spacer(Modifier.width(Spacing.sm.dp))
                Text(
                    stringResource(
                        R.string.results_session_meta,
                        session.experimentId.value,
                        session.protocolVersion.value,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun sessionStatusLabel(status: SessionStatus): String = stringResource(
    when (status) {
        SessionStatus.COMPLETED -> R.string.results_status_completed
        SessionStatus.ABORTED -> R.string.results_status_aborted
        SessionStatus.INTERRUPTED -> R.string.results_status_interrupted
        SessionStatus.RUNNING -> R.string.results_status_running
    },
)

private data class QualityState(
    val tone: BannerTone,
    val flagCount: Int,
    val incomplete: Boolean,
    val hardIssue: Boolean,
)

private fun qualityState(
    status: SessionStatus,
    flags: List<DeclaredFlag>,
    hardIssues: Int,
    state: ResultsUiState,
): QualityState {
    val incomplete = status != SessionStatus.COMPLETED
    val insufficient = when {
        state.metrics?.insufficientData == true -> true
        state.searchMetrics?.insufficientData == true -> true
        state.detectionMetrics?.insufficientData == true -> true
        state.changeDetectionMetrics?.insufficientData == true -> true
        state.captureMetrics?.insufficientData == true -> true
        state.baseRateMetrics?.flags?.insufficientData == true -> true
        state.bayesMetrics?.flags?.insufficientData == true -> true
        state.confirmationMetrics?.flags?.insufficientData == true -> true
        else -> false
    }
    val flagError = flags.any { it.tone == MetricTone.ERROR }
    val warn = flags.isNotEmpty() || incomplete || insufficient
    return QualityState(
        tone = when {
            hardIssues > 0 || flagError -> BannerTone.ERROR
            warn -> BannerTone.WARNING
            else -> BannerTone.SUCCESS
        },
        flagCount = flags.size,
        incomplete = incomplete,
        hardIssue = hardIssues > 0 || flagError,
    )
}

@Composable
private fun QualityBanner(quality: QualityState) {
    val title = when (quality.tone) {
        BannerTone.ERROR -> stringResource(R.string.results_quality_bad_title)
        BannerTone.WARNING -> if (quality.flagCount > 0) {
            stringResource(R.string.results_quality_warn_title, quality.flagCount)
        } else {
            stringResource(R.string.results_quality_incomplete_title)
        }
        BannerTone.SUCCESS -> stringResource(R.string.results_quality_ok_title)
        BannerTone.NEUTRAL -> stringResource(R.string.results_quality_ok_title)
    }
    StatusBanner(
        title = title,
        body = stringResource(
            when (quality.tone) {
                BannerTone.ERROR -> R.string.results_quality_bad_body
                BannerTone.WARNING -> R.string.results_quality_warn_body
                else -> R.string.results_quality_ok_body
            },
        ),
        tone = quality.tone,
    )
}

private fun hardIssueCount(state: ResultsUiState): Int {
    state.metrics?.let { return it.exclusions.invalid + it.exclusions.missing }
    state.searchMetrics?.let { return it.exclusions.invalid + it.exclusions.missingPayload }
    state.detectionMetrics?.let { return it.exclusions.invalid + it.exclusions.missingPayload }
    state.changeDetectionMetrics?.let {
        return it.exclusions.invalid + it.exclusions.missingPayload + it.exclusions.inconsistentPayload
    }
    state.captureMetrics?.let { return it.exclusions.invalid + it.exclusions.missingPayload + it.exclusions.inconsistentPayload }
    state.baseRateMetrics?.let { return it.exclusions.invalid + it.exclusions.missingPayload + it.exclusions.inconsistentPayload }
    state.bayesMetrics?.let { return it.exclusions.invalidResponse + it.exclusions.missingPayload + it.exclusions.inconsistentPayload }
    state.confirmationMetrics?.let {
        return it.exclusions.invalidResponse + it.exclusions.missingPayload +
            it.exclusions.inconsistentPayload + it.exclusions.invalidSelectionSequence
    }
    return 0
}

internal data class DeclaredFlag(val labelRes: Int, val tone: MetricTone)

private fun declaredFlags(state: ResultsUiState): List<DeclaredFlag> = buildList {
    state.captureMetrics?.flags?.let { flags ->
        if (flags.missingPayloadWarning == true) add(DeclaredFlag(R.string.results_p05_flag_missing_payload, MetricTone.ERROR))
        if (flags.inconsistentPayloadWarning == true) add(DeclaredFlag(R.string.results_p05_flag_inconsistent_payload, MetricTone.ERROR))
        if (flags.invalidRt) add(DeclaredFlag(R.string.results_p05_flag_invalid_rt, MetricTone.WARNING))
        if (flags.highRtExclusion == true) add(DeclaredFlag(R.string.results_p05_flag_high_rt_exclusion, MetricTone.WARNING))
        if (flags.lowAccuracy == true) add(DeclaredFlag(R.string.results_p05_flag_low_accuracy, MetricTone.WARNING))
        if (flags.chanceAccuracy == true) add(DeclaredFlag(R.string.results_p05_flag_chance, MetricTone.WARNING))
        if (flags.ceilingAccuracyTargetPresent == true) add(DeclaredFlag(R.string.results_p05_flag_ceiling_present, MetricTone.WARNING))
        if (flags.ceilingAccuracyTargetAbsent == true) add(DeclaredFlag(R.string.results_p05_flag_ceiling_absent, MetricTone.WARNING))
        if (flags.responseBias == true) add(DeclaredFlag(R.string.results_p05_flag_response_bias, MetricTone.WARNING))
        if (flags.underpoweredCell) add(DeclaredFlag(R.string.results_p05_flag_underpowered, MetricTone.WARNING))
        if (flags.fastGuessing == true) add(DeclaredFlag(R.string.results_p05_flag_fast_guessing, MetricTone.WARNING))
        if (flags.droppedFrames == true) add(DeclaredFlag(R.string.results_p05_flag_dropped_frames, MetricTone.WARNING))
        if (flags.speedAccuracyTradeoff == true) add(DeclaredFlag(R.string.results_p05_flag_tradeoff, MetricTone.WARNING))
        if (flags.incompleteSession) add(DeclaredFlag(R.string.results_p05_flag_incomplete, MetricTone.WARNING))
        if (flags.protocolHashMismatch) add(DeclaredFlag(R.string.results_p05_flag_hash_mismatch, MetricTone.ERROR))
    }
    state.baseRateMetrics?.flags?.let { flags ->
        if (flags.insufficientData) add(DeclaredFlag(R.string.results_r01_flag_insufficient, MetricTone.WARNING))
        if (flags.incompleteSession) add(DeclaredFlag(R.string.results_r01_flag_incomplete, MetricTone.WARNING))
        if (flags.missingPayload) add(DeclaredFlag(R.string.results_r01_flag_missing_payload, MetricTone.ERROR))
        if (flags.inconsistentPayload) add(DeclaredFlag(R.string.results_r01_flag_inconsistent, MetricTone.ERROR))
        if (flags.lowAccuracy) add(DeclaredFlag(R.string.results_r01_flag_low_accuracy, MetricTone.WARNING))
        if (flags.ceilingAccuracy) add(DeclaredFlag(R.string.results_r01_flag_ceiling, MetricTone.WARNING))
        if (flags.responseBias) add(DeclaredFlag(R.string.results_r01_flag_response_bias, MetricTone.WARNING))
        if (flags.fastGuessing) add(DeclaredFlag(R.string.results_r01_flag_fast_guessing, MetricTone.WARNING))
        if (flags.protocolHashMismatch) add(DeclaredFlag(R.string.results_r01_flag_hash, MetricTone.ERROR))
    }
    state.bayesMetrics?.flags?.let { flags ->
        if (flags.insufficientData) add(DeclaredFlag(R.string.results_r02_flag_insufficient, MetricTone.WARNING))
        if (flags.incompleteSession) add(DeclaredFlag(R.string.results_r02_flag_incomplete, MetricTone.WARNING))
        if (flags.missingPayload) add(DeclaredFlag(R.string.results_r02_flag_missing, MetricTone.ERROR))
        if (flags.inconsistentPayload) add(DeclaredFlag(R.string.results_r02_flag_inconsistent, MetricTone.ERROR))
        if (flags.invalidResponse) add(DeclaredFlag(R.string.results_r02_flag_invalid, MetricTone.WARNING))
        if (flags.fixedEstimate) add(DeclaredFlag(R.string.results_r02_flag_fixed, MetricTone.WARNING))
        if (flags.fastGuessing) add(DeclaredFlag(R.string.results_r02_flag_fast, MetricTone.WARNING))
        if (flags.protocolHashMismatch) add(DeclaredFlag(R.string.results_r02_flag_hash, MetricTone.ERROR))
    }
    state.confirmationMetrics?.flags?.let { flags ->
        if (flags.insufficientData) add(DeclaredFlag(R.string.results_r03_flag_insufficient, MetricTone.WARNING))
        if (flags.incompleteSession) add(DeclaredFlag(R.string.results_r03_flag_incomplete, MetricTone.WARNING))
        if (flags.missingPayload) add(DeclaredFlag(R.string.results_r03_flag_missing, MetricTone.ERROR))
        if (flags.inconsistentPayload) add(DeclaredFlag(R.string.results_r03_flag_inconsistent, MetricTone.ERROR))
        if (flags.invalidResponse) add(DeclaredFlag(R.string.results_r03_flag_invalid, MetricTone.WARNING))
        if (flags.invalidSelectionSequence) add(DeclaredFlag(R.string.results_r03_flag_invalid_sequence, MetricTone.WARNING))
        if (flags.fixedConfidence) add(DeclaredFlag(R.string.results_r03_flag_fixed, MetricTone.WARNING))
        if (flags.fastGuessing) add(DeclaredFlag(R.string.results_r03_flag_fast, MetricTone.WARNING))
        if (flags.protocolHashMismatch) add(DeclaredFlag(R.string.results_r03_flag_hash, MetricTone.ERROR))
    }
}

@Composable
internal fun FlagsSection(flags: List<DeclaredFlag>) {
    if (flags.isEmpty()) {
        StatusBanner(
            title = stringResource(R.string.results_flags_none),
            tone = BannerTone.SUCCESS,
        )
    } else {
        InfoCard {
            ResultsTable(
                columns = listOf(
                    TableColumn(stringResource(R.string.results_flags_column), 3.2f),
                    TableColumn(stringResource(R.string.results_flags_status), 1f, TextAlign.End),
                ),
                rows = flags.map { flag ->
                    TableRowData(
                        listOf(
                            TableCell(stringResource(flag.labelRes), flag.tone),
                            TableCell(stringResource(R.string.results_p05_flag_raised), flag.tone),
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun QualityCountsCard(state: ResultsUiState) {
    InfoCard {
        val rows = qualityRows(state)
        for ((label, pair) in rows) {
            LabelValueRow(
                label = stringResource(label),
                value = pair.second.toString(),
                valueTone = pair.first,
            )
        }
    }
}

private fun qualityRows(state: ResultsUiState): List<Pair<Int, Pair<MetricTone, Int>>> {
    state.metrics?.let { m ->
        return listOf(
            R.string.results_main_presented to (MetricTone.NEUTRAL to m.mainTrialsPresented),
            R.string.results_saved_responses to (MetricTone.NEUTRAL to state.responses.size),
            R.string.results_incorrect to (MetricTone.NEUTRAL to m.exclusions.incorrect),
            R.string.results_too_fast to (MetricTone.NEUTRAL to m.exclusions.tooFast),
            R.string.results_too_slow to (MetricTone.NEUTRAL to m.exclusions.tooSlow),
            R.string.results_invalid_response to (MetricTone.WARNING to m.exclusions.invalid),
            R.string.results_practice to (MetricTone.NEUTRAL to m.exclusions.practice),
        )
    }
    state.searchMetrics?.let { m ->
        return listOf(
            R.string.results_main_presented to (MetricTone.NEUTRAL to m.mainTrialsPresented),
            R.string.results_saved_responses to (MetricTone.NEUTRAL to state.responses.size),
            R.string.results_correct_count to (MetricTone.NEUTRAL to m.correctCount),
            R.string.results_valid_rt to (MetricTone.NEUTRAL to m.validRtCount),
            R.string.results_incorrect to (MetricTone.NEUTRAL to m.exclusions.incorrect),
            R.string.results_too_fast_search to (MetricTone.NEUTRAL to m.exclusions.tooFast),
            R.string.results_too_slow_search to (MetricTone.NEUTRAL to m.exclusions.tooSlow),
            R.string.results_invalid_response to (MetricTone.WARNING to m.exclusions.invalid),
            R.string.results_missing_payload to (MetricTone.WARNING to m.exclusions.missingPayload),
            R.string.results_practice to (MetricTone.NEUTRAL to m.exclusions.practice),
        )
    }
    state.detectionMetrics?.let { m ->
        return listOf(
            R.string.results_main_presented to (MetricTone.NEUTRAL to m.mainTrialsPresented),
            R.string.results_saved_responses to (MetricTone.NEUTRAL to state.responses.size),
            R.string.results_detection_valid_present to (MetricTone.NEUTRAL to m.validPresentCount),
            R.string.results_detection_valid_absent to (MetricTone.NEUTRAL to m.validAbsentCount),
            R.string.results_incorrect to (MetricTone.NEUTRAL to (m.misses + m.falseAlarms)),
            R.string.results_too_fast_search to (MetricTone.NEUTRAL to m.exclusions.tooFast),
            R.string.results_too_slow_search to (MetricTone.NEUTRAL to m.exclusions.tooSlow),
            R.string.results_invalid_response to (MetricTone.WARNING to m.exclusions.invalid),
            R.string.results_missing_payload to (MetricTone.WARNING to m.exclusions.missingPayload),
            R.string.results_practice to (MetricTone.NEUTRAL to m.exclusions.practice),
        )
    }
    state.changeDetectionMetrics?.let { m ->
        return listOf(
            R.string.results_main_presented to (MetricTone.NEUTRAL to m.mainTrialsPresented),
            R.string.results_saved_responses to (MetricTone.NEUTRAL to state.responses.size),
            R.string.results_cd_valid_change to (MetricTone.NEUTRAL to m.validChangeCount),
            R.string.results_cd_valid_no_change to (MetricTone.NEUTRAL to m.validNoChangeCount),
            R.string.results_too_fast_search to (MetricTone.NEUTRAL to m.exclusions.tooFast),
            R.string.results_too_slow_search to (MetricTone.NEUTRAL to m.exclusions.tooSlow),
            R.string.results_invalid_response to (MetricTone.WARNING to m.exclusions.invalid),
            R.string.results_missing_payload to (MetricTone.WARNING to m.exclusions.missingPayload),
            R.string.results_inconsistent_payload to (MetricTone.ERROR to m.exclusions.inconsistentPayload),
            R.string.results_practice to (MetricTone.NEUTRAL to m.practiceCount),
        )
    }
    state.captureMetrics?.let { m ->
        return listOf(
            R.string.results_main_presented to (MetricTone.NEUTRAL to m.presentedMain),
            R.string.results_saved_responses to (MetricTone.NEUTRAL to state.responses.size),
            R.string.results_p05_eligible to (MetricTone.NEUTRAL to m.cells.values.sumOf { it.accuracyEligible }),
            R.string.results_p05_valid_rt to (MetricTone.NEUTRAL to m.exclusions.validRt),
            R.string.results_incorrect to (MetricTone.NEUTRAL to m.exclusions.incorrect),
            R.string.results_too_fast_search to (MetricTone.NEUTRAL to m.exclusions.tooFast),
            R.string.results_p05_invalid to (MetricTone.WARNING to m.exclusions.invalid),
            R.string.results_missing_payload to (MetricTone.WARNING to m.exclusions.missingPayload),
            R.string.results_inconsistent_payload to (MetricTone.ERROR to m.exclusions.inconsistentPayload),
            R.string.results_practice to (MetricTone.NEUTRAL to m.practiceTrials),
            R.string.results_p05_readiness to (MetricTone.NEUTRAL to m.readinessTrials),
        )
    }
    state.baseRateMetrics?.let { m ->
        return listOf(
            R.string.results_main_presented to (MetricTone.NEUTRAL to m.presentedMain),
            R.string.results_saved_responses to (MetricTone.NEUTRAL to state.responses.size),
            R.string.results_r01_invalid to (MetricTone.WARNING to m.exclusions.invalid),
            R.string.results_too_fast_reasoning to (MetricTone.NEUTRAL to m.exclusions.tooFast),
            R.string.results_missing_payload to (MetricTone.WARNING to m.exclusions.missingPayload),
            R.string.results_inconsistent_payload to (MetricTone.ERROR to m.exclusions.inconsistentPayload),
            R.string.results_practice to (MetricTone.NEUTRAL to m.practicePresented),
        )
    }
    state.bayesMetrics?.let { m ->
        return listOf(
            R.string.results_main_presented to (MetricTone.NEUTRAL to m.presentedMain),
            R.string.results_saved_responses to (MetricTone.NEUTRAL to state.responses.size),
            R.string.results_r01_invalid to (MetricTone.WARNING to m.exclusions.invalidResponse),
            R.string.results_too_fast_reasoning to (MetricTone.NEUTRAL to m.exclusions.tooFast),
            R.string.results_missing_payload to (MetricTone.WARNING to m.exclusions.missingPayload),
            R.string.results_inconsistent_payload to (MetricTone.ERROR to m.exclusions.inconsistentPayload),
            R.string.results_practice to (MetricTone.NEUTRAL to m.practicePresented),
        )
    }
    state.confirmationMetrics?.let { m ->
        return listOf(
            R.string.results_main_presented to (MetricTone.NEUTRAL to m.presentedMain),
            R.string.results_saved_responses to (MetricTone.NEUTRAL to state.responses.size),
            R.string.results_r03_analysed to (MetricTone.NEUTRAL to m.analysedScenarios),
            R.string.results_r01_invalid to (MetricTone.WARNING to m.exclusions.invalidResponse),
            R.string.results_r03_invalid_sequence to (MetricTone.WARNING to m.exclusions.invalidSelectionSequence),
            R.string.results_r03_too_fast to (MetricTone.NEUTRAL to m.exclusions.tooFast),
            R.string.results_missing_payload to (MetricTone.WARNING to m.exclusions.missingPayload),
            R.string.results_inconsistent_payload to (MetricTone.ERROR to m.exclusions.inconsistentPayload),
            R.string.results_r03_incomplete_scenarios to (MetricTone.NEUTRAL to m.incompleteScenarios),
            R.string.results_practice to (MetricTone.NEUTRAL to m.practicePresented),
        )
    }
    return emptyList()
}

@Composable
private fun StroopResultsSection(
    metrics: com.observer.experiments.stroop.StroopMetrics,
    responses: List<TrialResponse>,
) {
    MetricGrid(
        items = listOf(
            MetricItem(
                label = stringResource(R.string.results_accuracy),
                value = metrics.accuracy?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.accuracyCi?.let {
                    stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), metrics.mainTrialsPresented)
                },
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_delta),
                value = metrics.stroopDeltaMs?.let { formatMs(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.stroopDeltaCi?.let {
                    stringResource(R.string.results_ci_delta, formatMs(it.lower), formatMs(it.upper))
                } ?: stringResource(R.string.results_insufficient_body),
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_median_congruent),
                value = metrics.medianCongruentMs?.let { formatMs(it) } ?: "—",
                detail = stringResource(R.string.results_n, metrics.congruentN),
            ),
            MetricItem(
                label = stringResource(R.string.results_median_incongruent),
                value = metrics.medianIncongruentMs?.let { formatMs(it) } ?: "—",
                detail = stringResource(R.string.results_n, metrics.incongruentN),
            ),
            MetricItem(
                label = stringResource(R.string.results_variability),
                value = metrics.madCongruentMs?.let { formatMs(it) } ?: "—",
                detail = stringResource(
                    R.string.results_mad,
                    metrics.madCongruentMs?.let { formatMs(it) } ?: "—",
                    metrics.madIncongruentMs?.let { formatMs(it) } ?: "—",
                ),
            ),
        ),
    )
    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_distribution_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    DistributionPlot(
        congruent = responses
            .filter {
                it.block == TrialBlock.MAIN && it.isCorrect && it.validity == ResponseValidity.VALID &&
                    it.condition == StroopProtocol.CONGRUENT
            }
            .mapNotNull { it.reactionTimeMs }
            .filter {
                it in StroopProtocol.protocol.scoring.reactionTimeMinMs..StroopProtocol.protocol.scoring.reactionTimeMaxMs
            },
        incongruent = responses
            .filter {
                it.block == TrialBlock.MAIN && it.isCorrect && it.validity == ResponseValidity.VALID &&
                    it.condition == StroopProtocol.INCONGRUENT
            }
            .mapNotNull { it.reactionTimeMs }
            .filter {
                it in StroopProtocol.protocol.scoring.reactionTimeMinMs..StroopProtocol.protocol.scoring.reactionTimeMaxMs
            },
    )
}

@Composable
private fun SearchResultsSection(metrics: com.observer.experiments.visualsearch.SearchMetrics) {
    MetricGrid(
        items = listOf(
            MetricItem(
                label = stringResource(R.string.results_accuracy),
                value = metrics.accuracy?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.accuracyCi?.let {
                    stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), metrics.mainTrialsPresented)
                },
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_search_median_present),
                value = metrics.medianPresentMs?.let { formatMs(it) } ?: "—",
                detail = stringResource(R.string.results_n, metrics.presentN),
            ),
            MetricItem(
                label = stringResource(R.string.results_search_median_absent),
                value = metrics.medianAbsentMs?.let { formatMs(it) } ?: "—",
                detail = stringResource(R.string.results_n, metrics.absentN),
            ),
            MetricItem(
                label = stringResource(R.string.results_search_slope_present),
                value = metrics.slopePresentMsPerItem?.let { formatSlope(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.slopePresentCi?.let {
                    stringResource(R.string.results_ci_slope, formatSlope(it.lower), formatSlope(it.upper))
                } ?: stringResource(R.string.results_search_insufficient_body),
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_search_slope_absent),
                value = metrics.slopeAbsentMsPerItem?.let { formatSlope(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.slopeAbsentCi?.let {
                    stringResource(R.string.results_ci_slope, formatSlope(it.lower), formatSlope(it.upper))
                } ?: stringResource(R.string.results_search_insufficient_body),
            ),
        ),
    )
    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_search_cells_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    InfoCard {
        ResultsTable(
            columns = listOf(
                TableColumn(stringResource(R.string.results_condition), 1.4f),
                TableColumn(stringResource(R.string.results_search_set_size), 1f, TextAlign.End),
                TableColumn(stringResource(R.string.results_n_short), 0.7f, TextAlign.End),
                TableColumn(stringResource(R.string.results_rt_column), 1.2f, TextAlign.End),
            ),
            rows = metrics.cells.map { cell ->
                TableRowData(
                    listOf(
                        TableCell(
                            stringResource(
                                if (cell.condition == VisualSearchProtocol.PRESENT) R.string.results_search_present
                                else R.string.results_search_absent,
                            ),
                        ),
                        TableCell(cell.setSize.toString()),
                        TableCell(cell.n.toString()),
                        TableCell(cell.medianRtMs?.let { formatMs(it) } ?: "—"),
                    ),
                )
            },
            emptyText = stringResource(R.string.results_table_empty),
        )
    }
}

@Composable
private fun DetectionResultsSection(metrics: com.observer.experiments.signaldetection.DetectionMetrics) {
    MetricGrid(
        items = listOf(
            MetricItem(
                label = stringResource(R.string.results_detection_hit_rate),
                value = metrics.hitRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.hitRateCi?.let {
                    stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), metrics.validPresentCount)
                },
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_detection_false_alarm_rate),
                value = metrics.falseAlarmRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.falseAlarmRateCi?.let {
                    stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), metrics.validAbsentCount)
                },
            ),
            MetricItem(
                label = stringResource(R.string.results_detection_dprime),
                value = metrics.dPrime?.let { String.format(Locale.US, "%.2f", it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.dPrimeCi?.let {
                    stringResource(R.string.results_ci_delta, String.format(Locale.US, "%.2f", it.lower), String.format(Locale.US, "%.2f", it.upper))
                } ?: stringResource(R.string.results_detection_insufficient_body),
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_detection_criterion),
                value = metrics.criterion?.let { String.format(Locale.US, "%.2f", it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.criterionCi?.let {
                    stringResource(R.string.results_ci_delta, String.format(Locale.US, "%.2f", it.lower), String.format(Locale.US, "%.2f", it.upper))
                },
            ),
            MetricItem(
                label = stringResource(R.string.results_detection_miss_rate),
                value = metrics.missRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.missRateCi?.let {
                    stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), metrics.validPresentCount)
                },
            ),
            MetricItem(
                label = stringResource(R.string.results_detection_correct_rejection_rate),
                value = metrics.correctRejectionRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.correctRejectionRateCi?.let {
                    stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), metrics.validAbsentCount)
                },
            ),
        ),
    )
    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_detection_counts_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    InfoCard {
        ResultsTable(
            columns = listOf(
                TableColumn(stringResource(R.string.results_outcome_column), 2.2f),
                TableColumn(stringResource(R.string.results_count_column), 1f, TextAlign.End),
            ),
            rows = listOf(
                stringResource(R.string.results_detection_hits) to metrics.hits,
                stringResource(R.string.results_detection_misses) to metrics.misses,
                stringResource(R.string.results_detection_false_alarms) to metrics.falseAlarms,
                stringResource(R.string.results_detection_correct_rejections) to metrics.correctRejections,
            ).map { (label, count) -> TableRowData(listOf(TableCell(label), TableCell(count.toString()))) },
        )
    }
}

@Composable
private fun ChangeDetectionResultsSection(metrics: com.observer.experiments.changedetection.ChangeDetectionMetrics) {
    val accuracyDenominator = (metrics.mainTrialsPresented - metrics.exclusions.inconsistentPayload).coerceAtLeast(0)
    MetricGrid(
        items = listOf(
            MetricItem(
                label = stringResource(R.string.results_accuracy),
                value = metrics.accuracy?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.accuracyCi?.let {
                    stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), accuracyDenominator)
                },
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_detection_dprime),
                value = metrics.dPrime?.let { String.format(Locale.US, "%.2f", it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.dPrimeCi?.let {
                    stringResource(R.string.results_ci_delta, String.format(Locale.US, "%.2f", it.lower), String.format(Locale.US, "%.2f", it.upper))
                } ?: stringResource(R.string.results_cd_insufficient_body),
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_detection_criterion),
                value = metrics.criterion?.let { String.format(Locale.US, "%.2f", it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.criterionCi?.let {
                    stringResource(R.string.results_ci_delta, String.format(Locale.US, "%.2f", it.lower), String.format(Locale.US, "%.2f", it.upper))
                },
            ),
            MetricItem(
                label = stringResource(R.string.results_cd_k),
                value = metrics.kOverall?.let { String.format(Locale.US, "%.2f", it) } ?: stringResource(R.string.results_insufficient),
            ),
            MetricItem(
                label = stringResource(R.string.results_cd_median_rt),
                value = metrics.rtOverall.medianMs?.let { formatMs(it) } ?: "—",
                detail = stringResource(R.string.results_n, metrics.rtOverall.count),
            ),
        ),
    )
    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_cd_by_size_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    InfoCard {
        ResultsTable(
            columns = listOf(
                TableColumn(stringResource(R.string.results_search_set_size), 1f, TextAlign.End),
                TableColumn(stringResource(R.string.results_p05_presented), 1f, TextAlign.End),
                TableColumn(stringResource(R.string.results_correct_label), 1f, TextAlign.End),
                TableColumn(stringResource(R.string.results_accuracy), 1.2f, TextAlign.End),
                TableColumn(stringResource(R.string.results_accuracy_ci_short), 1.2f, TextAlign.End),
            ),
            rows = metrics.accuracyBySetSize.toSortedMap().map { (setSize, cell) ->
                TableRowData(
                    listOf(
                        TableCell(setSize.toString()),
                        TableCell(cell.presented.toString()),
                        TableCell(cell.correct.toString()),
                        TableCell(cell.accuracy?.let { formatPercent(it) } ?: "—"),
                        TableCell(
                            cell.accuracyCi?.let {
                                formatPercent(it.lower) + " – " + formatPercent(it.upper)
                            } ?: "—",
                        ),
                    ),
                )
            },
        )
    }
    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_cd_k_by_size_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    InfoCard {
        ResultsTable(
            columns = listOf(
                TableColumn(stringResource(R.string.results_search_set_size), 1f, TextAlign.End),
                TableColumn(stringResource(R.string.results_cd_k), 1.4f, TextAlign.End),
            ),
            rows = metrics.kBySetSize.toSortedMap().map { (setSize, k) ->
                TableRowData(
                    listOf(
                        TableCell(setSize.toString()),
                        TableCell(k?.let { String.format(Locale.US, "%.2f", it) } ?: "—"),
                    ),
                )
            },
            emptyText = stringResource(R.string.results_table_empty),
        )
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(R.string.results_cd_k_assumptions),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CaptureResultsSection(metrics: com.observer.experiments.capture.CaptureMetrics) {
    val accuracyTotal = metrics.cells.values.sumOf { it.accuracyEligible }
    val marginalPresentRtN = (metrics.cells[CaptureProtocol.TP_DP]?.validRtCount ?: 0) +
        (metrics.cells[CaptureProtocol.TA_DP]?.validRtCount ?: 0)
    val marginalAbsentRtN = (metrics.cells[CaptureProtocol.TP_DA]?.validRtCount ?: 0) +
        (metrics.cells[CaptureProtocol.TA_DA]?.validRtCount ?: 0)
    val marginalPresentAccN = (metrics.cells[CaptureProtocol.TP_DP]?.accuracyEligible ?: 0) +
        (metrics.cells[CaptureProtocol.TA_DP]?.accuracyEligible ?: 0)
    val marginalAbsentAccN = (metrics.cells[CaptureProtocol.TP_DA]?.accuracyEligible ?: 0) +
        (metrics.cells[CaptureProtocol.TA_DA]?.accuracyEligible ?: 0)

    if (metrics.insufficientData) {
        StatusBanner(
            title = stringResource(R.string.results_insufficient),
            body = stringResource(R.string.results_p05_insufficient_session),
            tone = BannerTone.WARNING,
        )
        Spacer(Modifier.height(Spacing.sm.dp))
    }

    MetricGrid(
        items = listOf(
            MetricItem(
                label = stringResource(R.string.results_p05_rt_cost),
                value = metrics.primaryRtCost.point?.let { formatMs(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.primaryRtCost.interval?.let {
                    stringResource(
                        R.string.results_p05_ci_counts,
                        formatMs(it.lower), formatMs(it.upper),
                        metrics.primaryRtCost.firstCount, metrics.primaryRtCost.secondCount,
                    )
                } ?: stringResource(R.string.results_p05_n_two, metrics.primaryRtCost.firstCount, metrics.primaryRtCost.secondCount),
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_p05_accuracy_cost),
                value = metrics.primaryAccuracyCost.point?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.primaryAccuracyCost.interval?.let {
                    stringResource(
                        R.string.results_p05_ci_counts,
                        formatPercent(it.lower), formatPercent(it.upper),
                        metrics.primaryAccuracyCost.firstCount, metrics.primaryAccuracyCost.secondCount,
                    )
                } ?: stringResource(R.string.results_p05_n_two, metrics.primaryAccuracyCost.firstCount, metrics.primaryAccuracyCost.secondCount),
            ),
            MetricItem(
                label = stringResource(R.string.results_p05_variability_cost),
                value = metrics.primaryVariabilityCost.point?.let { formatMs(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.primaryVariabilityCost.interval?.let {
                    stringResource(
                        R.string.results_p05_ci_counts,
                        formatMs(it.lower), formatMs(it.upper),
                        metrics.primaryVariabilityCost.firstCount, metrics.primaryVariabilityCost.secondCount,
                    )
                } ?: stringResource(R.string.results_p05_n_two, metrics.primaryVariabilityCost.firstCount, metrics.primaryVariabilityCost.secondCount),
            ),
            MetricItem(
                label = stringResource(R.string.results_p05_relative_variability),
                value = metrics.relativeVariability?.let { formatRatio(it) } ?: stringResource(R.string.results_p05_not_reported),
                detail = stringResource(R.string.results_p05_relative_variability_body),
            ),
        ),
    )

    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_p05_secondary_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    MetricGrid(
        items = listOf(
            MetricItem(
                label = stringResource(R.string.results_p05_rt_cost_absent),
                value = metrics.secondaryRtCost.point?.let { formatMs(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.secondaryRtCost.interval?.let {
                    stringResource(
                        R.string.results_p05_ci_counts,
                        formatMs(it.lower), formatMs(it.upper),
                        metrics.secondaryRtCost.firstCount, metrics.secondaryRtCost.secondCount,
                    )
                } ?: stringResource(R.string.results_p05_n_two, metrics.secondaryRtCost.firstCount, metrics.secondaryRtCost.secondCount),
            ),
            MetricItem(
                label = stringResource(R.string.results_p05_accuracy_cost_absent),
                value = metrics.secondaryAccuracyCost.point?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.secondaryAccuracyCost.interval?.let {
                    stringResource(
                        R.string.results_p05_ci_counts,
                        formatPercent(it.lower), formatPercent(it.upper),
                        metrics.secondaryAccuracyCost.firstCount, metrics.secondaryAccuracyCost.secondCount,
                    )
                } ?: stringResource(R.string.results_p05_n_two, metrics.secondaryAccuracyCost.firstCount, metrics.secondaryAccuracyCost.secondCount),
            ),
            MetricItem(
                label = stringResource(R.string.results_p05_variability_cost_absent),
                value = metrics.secondaryVariabilityCost.point?.let { formatMs(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.secondaryVariabilityCost.interval?.let {
                    stringResource(
                        R.string.results_p05_ci_counts,
                        formatMs(it.lower), formatMs(it.upper),
                        metrics.secondaryVariabilityCost.firstCount, metrics.secondaryVariabilityCost.secondCount,
                    )
                } ?: stringResource(R.string.results_p05_n_two, metrics.secondaryVariabilityCost.firstCount, metrics.secondaryVariabilityCost.secondCount),
            ),
        ),
    )

    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_p05_marginal_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    MetricGrid(
        items = listOf(
            MetricItem(
                label = stringResource(R.string.results_p05_marginal_rt),
                value = metrics.marginalRtCost?.let { formatMs(it) } ?: stringResource(R.string.results_insufficient),
                detail = stringResource(R.string.results_p05_n_two, marginalPresentRtN, marginalAbsentRtN),
            ),
            MetricItem(
                label = stringResource(R.string.results_p05_marginal_accuracy),
                value = metrics.marginalAccuracyCost?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = stringResource(R.string.results_p05_n_two, marginalPresentAccN, marginalAbsentAccN),
            ),
            MetricItem(
                label = stringResource(R.string.results_p05_marginal_variability),
                value = metrics.marginalVariabilityCost?.let { formatMs(it) } ?: stringResource(R.string.results_insufficient),
                detail = stringResource(R.string.results_p05_n_two, marginalPresentRtN, marginalAbsentRtN),
            ),
        ),
    )

    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_p05_overall_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    MetricGrid(
        items = listOf(
            MetricItem(
                label = stringResource(R.string.results_p05_overall_accuracy),
                value = metrics.overallAccuracy?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.overallAccuracyInterval?.let {
                    stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), accuracyTotal)
                } ?: stringResource(R.string.results_p05_accuracy_n, accuracyTotal),
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_p05_overall_median),
                value = metrics.overallMedianRtMs?.let { formatMs(it) } ?: "—",
                detail = stringResource(R.string.results_n, metrics.exclusions.validRt),
            ),
            MetricItem(
                label = stringResource(R.string.results_p05_overall_mad),
                value = metrics.overallMadMs?.let { formatMs(it) } ?: "—",
                detail = stringResource(R.string.results_n, metrics.exclusions.validRt),
            ),
            MetricItem(
                label = stringResource(R.string.results_p05_present_rate),
                value = metrics.presentRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = stringResource(R.string.results_p05_accuracy_n, accuracyTotal),
            ),
        ),
    )

    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_p05_cells_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    InfoCard {
        ResultsTable(
            columns = listOf(
                TableColumn(stringResource(R.string.results_condition), 2.2f),
                TableColumn(stringResource(R.string.results_n_short), 0.7f, TextAlign.End),
                TableColumn(stringResource(R.string.results_accuracy), 1f, TextAlign.End),
                TableColumn(stringResource(R.string.results_rt_column), 1.1f, TextAlign.End),
                TableColumn(stringResource(R.string.results_mad_short), 0.9f, TextAlign.End),
            ),
            rows = CaptureProtocol.CONDITIONS.mapNotNull { condition ->
                metrics.cells[condition]?.let { cell ->
                    TableRowData(
                        listOf(
                            TableCell(p05ConditionLabel(condition)),
                            TableCell(cell.accuracyEligible.toString()),
                            TableCell(cell.accuracy?.let { formatPercent(it) } ?: "—"),
                            TableCell(cell.medianRtMs?.let { formatMs(it) } ?: "—"),
                            TableCell(cell.madMs?.let { formatMs(it) } ?: "—"),
                        ),
                    )
                }
            },
            emptyText = stringResource(R.string.results_table_empty),
        )
    }
}

@Composable
private fun BaseRateResultsSection(
    metrics: com.observer.experiments.baserate.BaseRateMetrics,
    flags: List<DeclaredFlag>,
    language: String,
) {
    MetricGrid(
        items = listOf(
            MetricItem(
                label = stringResource(R.string.results_r01_accuracy),
                value = metrics.accuracyOverall?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = metrics.accuracyCi?.let {
                    stringResource(R.string.results_ci, formatPercent(it.lower), formatPercent(it.upper), metrics.accuracyOverallN)
                } ?: stringResource(R.string.results_r01_n, metrics.accuracyOverallN),
                tone = MetricTone.ACCENT,
            ),
            MetricItem(
                label = stringResource(R.string.results_r01_conflicting),
                value = metrics.conflicting.accuracy?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = stringResource(
                    R.string.results_r01_score_detail,
                    metrics.conflicting.correct,
                    metrics.conflicting.accuracyEligible,
                ),
            ),
            MetricItem(
                label = stringResource(R.string.results_r01_aligned),
                value = metrics.aligned.accuracy?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = stringResource(
                    R.string.results_r01_score_detail,
                    metrics.aligned.correct,
                    metrics.aligned.accuracyEligible,
                ),
            ),
            MetricItem(
                label = stringResource(R.string.results_r01_neglect),
                value = metrics.neglectRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = stringResource(R.string.results_r01_n, metrics.neglectN),
            ),
            MetricItem(
                label = stringResource(R.string.results_r01_gap),
                value = metrics.integrationGap?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                detail = stringResource(R.string.results_r01_gap_body),
            ),
            MetricItem(
                label = stringResource(R.string.results_r01_median_rt),
                value = metrics.medianRtOverallMs?.let { formatMs(it) } ?: "—",
                detail = stringResource(R.string.results_r01_rt_body),
            ),
        ),
    )

    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_r01_outcomes_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    InfoCard {
        ResultsTable(
            columns = listOf(
                TableColumn(stringResource(R.string.results_r01_scenario_col), 1.8f),
                TableColumn(stringResource(R.string.results_r01_family_col), 1.3f),
                TableColumn(stringResource(R.string.results_r01_choice_short), 1f, TextAlign.End),
                TableColumn(stringResource(R.string.results_correct_label), 0.9f, TextAlign.End),
                TableColumn(stringResource(R.string.results_status_column), 1f, TextAlign.End),
            ),
            rows = metrics.outcomes.map { outcome ->
                val scenario = BaseRateScenarios.byId(outcome.scenarioId)
                val excluded = outcome.exclusion != null
                val tone = when {
                    excluded -> MetricTone.WARNING
                    outcome.isCorrect == true -> MetricTone.NEUTRAL
                    else -> MetricTone.ERROR
                }
                TableRowData(
                    listOf(
                        TableCell(scenario?.scenarioId ?: outcome.scenarioId),
                        TableCell(
                            stringResource(
                                if (outcome.family == "CONFLICTING") R.string.results_r01_family_conflicting
                                else R.string.results_r01_family_aligned,
                            ),
                        ),
                        TableCell(outcome.chosenPercent?.let { "$it%" } ?: "—"),
                        TableCell("${outcome.correctPercent}%"),
                        TableCell(
                            when {
                                excluded -> stringResource(R.string.results_excluded)
                                outcome.isCorrect == true -> stringResource(R.string.results_yes)
                                else -> stringResource(R.string.results_no)
                            },
                            tone,
                        ),
                    ),
                )
            },
            emptyText = stringResource(R.string.results_table_empty),
        )
    }

    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_r01_flags_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    FlagsSection(flags)

    Spacer(Modifier.height(Spacing.md.dp))
    SectionTitle(stringResource(R.string.results_r01_explanations_title))
    Spacer(Modifier.height(Spacing.xs.dp))
    Text(
        stringResource(R.string.results_r01_explanations_body),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(Spacing.sm.dp))
    for (outcome in metrics.outcomes.filter { it.accuracyEligible }) {
        val scenario = BaseRateScenarios.byId(outcome.scenarioId)
        InfoCard {
            Text(
                scenario?.explanation(language)
                    ?: stringResource(R.string.results_r01_explanation_missing, outcome.scenarioId),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(Spacing.xs.dp))
            LabelValueRow(
                stringResource(R.string.results_r01_choice),
                (outcome.chosenPercent?.let { "$it%" } ?: "—") + " / " + outcome.correctPercent + "%",
            )
        }
        Spacer(Modifier.height(Spacing.sm.dp))
    }
}

@Composable
private fun InterpretationCard(state: ResultsUiState, language: String) {
    val metrics = state.metrics
    val search = state.searchMetrics
    val detection = state.detectionMetrics
    val changeDetection = state.changeDetectionMetrics
    val capture = state.captureMetrics
    val baseRate = state.baseRateMetrics
    val bayes = state.bayesMetrics
    val confirmation = state.confirmationMetrics

    InfoCard {
        if (capture != null) {
            val interval = capture.primaryRtCost.interval
            Text(
                stringResource(
                    R.string.results_p05_interpretation_body,
                    capture.primaryRtCost.point?.let { formatMs(it) } ?: stringResource(R.string.results_insufficient),
                    interval?.let {
                        stringResource(R.string.results_p05_ci_range, formatMs(it.lower), formatMs(it.upper))
                    } ?: stringResource(R.string.results_insufficient),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (interval != null && interval.lower <= 0.0 && interval.upper >= 0.0) {
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    stringResource(R.string.results_p05_interpretation_no_diff),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (capture.flags.ceilingAccuracyTargetPresent == true) {
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    stringResource(R.string.results_p05_interpretation_ceiling),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (capture.flags.speedAccuracyTradeoff == true) {
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    stringResource(R.string.results_p05_interpretation_tradeoff),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (capture.flags.responseBias == true) {
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    stringResource(R.string.results_p05_interpretation_bias),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (capture.flags.highRtExclusion == true) {
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    stringResource(R.string.results_p05_interpretation_exclusions),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (capture.flags.inconsistentPayloadWarning == true) {
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    stringResource(R.string.results_p05_interpretation_inconsistent),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (changeDetection != null) {
            Text(
                stringResource(
                    R.string.results_cd_interpretation_body,
                    changeDetection.accuracy?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                    changeDetection.dPrime?.let { String.format(Locale.US, "%.2f", it) }
                        ?: stringResource(R.string.results_insufficient),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else if (baseRate != null) {
            Text(
                stringResource(
                    R.string.results_r01_interpretation_body,
                    baseRate.accuracyOverall?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                    baseRate.neglectRate?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                    baseRate.integrationGap?.let { formatPercent(it) } ?: stringResource(R.string.results_insufficient),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else if (bayes != null) {
            val mae = bayes.meanAbsoluteError?.let { String.format(Locale.US, "%.1f", it) }
                ?: stringResource(R.string.results_insufficient)
            val finalError = bayes.finalPosteriorError?.let { String.format(Locale.US, "%.1f", it) }
                ?: stringResource(R.string.results_insufficient)
            Text(
                stringResource(
                    R.string.results_r02_interpretation,
                    mae,
                    bayes.estimateN,
                    finalError,
                    bayes.finalN,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else if (confirmation != null) {
            Text(
                stringResource(
                    R.string.results_r03_interpretation,
                    confirmation.confirmingSelected.toString(),
                    confirmation.disconfirmingSelected.toString(),
                    r03Signed2(confirmation.selectionRateDifference),
                    confirmation.confirmationShare?.let { r03Percent0(it) }
                        ?: stringResource(R.string.results_insufficient),
                    r03Signed2(confirmation.evaluation.strengthAdjustedDifference),
                    r03Signed1(confirmation.meanConfidenceChange),
                    confirmation.analysedScenarios.toString(),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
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
}

private fun limitationRes(state: ResultsUiState): Int = when {
    state.captureMetrics != null -> R.string.results_p05_limitation
    state.changeDetectionMetrics != null -> R.string.results_cd_limitation
    state.baseRateMetrics != null -> R.string.results_r01_limitation
    state.bayesMetrics != null -> R.string.results_r02_limitation
    state.confirmationMetrics != null -> R.string.results_r03_limitation
    state.detectionMetrics != null -> R.string.results_detection_limitation
    state.searchMetrics != null -> R.string.results_search_limitation
    else -> R.string.results_limitation
}

@Composable
private fun MetadataCard(session: com.observer.core.model.ExperimentSession) {
    InfoCard {
        LabelValueRow(
            stringResource(R.string.results_protocol),
            "${session.protocolVersion.value} / ${session.protocolHash.value.take(12)}",
        )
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

private val trialWeights = floatArrayOf(0.7f, 1f, 1.4f, 0.9f, 1f)

@Composable
private fun TrialTableHeader() {
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs.dp)) {
        listOf(
            stringResource(R.string.results_trial_index),
            stringResource(R.string.results_block_column),
            stringResource(R.string.results_condition),
            stringResource(R.string.results_result_column),
            stringResource(R.string.results_rt_column),
        ).forEachIndexed { index, header ->
            Text(
                header,
                modifier = Modifier.weight(trialWeights[index]).padding(horizontal = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
}

@Composable
private fun TrialTableRow(state: ResultsUiState, response: TrialResponse) {
    val invalid = response.validity == ResponseValidity.INVALID
    val resultTone = when {
        invalid -> MetricTone.WARNING
        !response.isCorrect -> MetricTone.ERROR
        else -> MetricTone.NEUTRAL
    }
    val values = listOf(
        TableCell(response.trialIndex.toString()),
        TableCell(blockLabel(response.block)),
        TableCell(conditionLabel(state, response.condition)),
        TableCell(
            when {
                invalid -> stringResource(R.string.results_invalid_short)
                response.isCorrect -> stringResource(R.string.results_yes)
                else -> stringResource(R.string.results_no)
            },
            resultTone,
        ),
        TableCell(response.reactionTimeMs?.let { formatMs(it) } ?: "—"),
    )
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        values.forEachIndexed { index, cell ->
            Text(
                cell.text,
                modifier = Modifier.weight(trialWeights[index]).padding(horizontal = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = com.observer.core.designsystem.metricToneColor(cell.tone),
            )
        }
    }
}

@Composable
private fun blockLabel(block: TrialBlock): String = stringResource(
    when (block) {
        TrialBlock.PRACTICE -> R.string.results_block_practice
        TrialBlock.READINESS -> R.string.results_block_readiness
        TrialBlock.MAIN -> R.string.results_block_main
    },
)

@Composable
private fun conditionLabel(state: ResultsUiState, condition: String): String = stringResource(
    when {
        state.captureMetrics != null -> p05ConditionLabelRes(condition)
        state.changeDetectionMetrics != null ->
            if (condition == ChangeDetectionProtocol.CONDITION_CHANGE) R.string.results_cd_changed
            else R.string.results_cd_unchanged
        state.detectionMetrics != null -> if (condition == SignalDetectionProtocol.SIGNAL_PRESENT) R.string.results_detection_signal
        else R.string.results_detection_noise
        state.searchMetrics != null -> if (condition == VisualSearchProtocol.PRESENT) R.string.results_search_present
        else R.string.results_search_absent
        state.baseRateMetrics != null -> if (condition == "CONFLICTING") R.string.results_r01_family_conflicting
        else R.string.results_r01_family_aligned
        condition == StroopProtocol.CONGRUENT -> R.string.results_congruent
        else -> R.string.results_incongruent
    },
)

private fun p05ConditionLabelRes(condition: String): Int = when (condition) {
    CaptureProtocol.TP_DP -> R.string.results_p05_condition_tp_dp
    CaptureProtocol.TP_DA -> R.string.results_p05_condition_tp_da
    CaptureProtocol.TA_DP -> R.string.results_p05_condition_ta_dp
    CaptureProtocol.TA_DA -> R.string.results_p05_condition_ta_da
    else -> R.string.results_p05_condition_unknown
}

@Composable
private fun p05ConditionLabel(condition: String): String = stringResource(p05ConditionLabelRes(condition))

@Composable
private fun TableEmpty(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.md.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DistributionPlot(congruent: List<Double>, incongruent: List<Double>) {
    val congruentColor = MaterialTheme.colorScheme.primary
    val incongruentColor = MaterialTheme.colorScheme.error
    val axisColor = MaterialTheme.colorScheme.outline
    InfoCard {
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
    }
    Spacer(Modifier.height(Spacing.sm.dp))
    Text(
        stringResource(R.string.results_distribution_caption),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// Isolation marks keep "448 ms" in reading order inside right-to-left Persian text.
internal fun formatMs(value: Double): String =
    "\u2066" + String.format(Locale.US, "%.0f ms", value) + "\u2069"

internal fun formatSlope(value: Double): String =
    "\u2066" + String.format(Locale.US, "%.1f ms/item", value) + "\u2069"

internal fun formatPercent(value: Double): String =
    "\u2066" + String.format(Locale.US, "%.1f%%", value * 100) + "\u2069"

internal fun formatRatio(value: Double): String =
    "\u2066" + String.format(Locale.US, "%.2f", value) + "\u2069"

private fun formatDate(epochMillis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    formatter.timeZone = TimeZone.getDefault()
    return formatter.format(Date(epochMillis))
}
