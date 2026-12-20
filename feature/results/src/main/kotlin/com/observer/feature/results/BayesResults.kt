package com.observer.feature.results

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.observer.core.designsystem.InfoCard
import com.observer.core.designsystem.LabelValueRow
import com.observer.core.designsystem.MetricGrid
import com.observer.core.designsystem.MetricItem
import com.observer.core.designsystem.MetricTone
import com.observer.core.designsystem.ResultsTable
import com.observer.core.designsystem.SectionTitle
import com.observer.core.designsystem.Spacing
import com.observer.core.designsystem.TableCell
import com.observer.core.designsystem.TableColumn
import com.observer.core.designsystem.TableRowData
import com.observer.core.model.BayesTrial
import com.observer.experiments.bayes.BayesMetrics
import com.observer.experiments.bayes.BayesScenarios
import java.util.Locale

/**
 * R02 results: descriptive estimation error, directional updating, scenario paths and flags.
 * All numbers come from the saved responses through [BayesMetrics]; nothing is recomputed here.
 */
@Composable
internal fun BayesResultsSection(
    metrics: BayesMetrics,
    flags: List<DeclaredFlag>,
    language: String,
) {
    Column {
        MetricGrid(
            items = listOf(
                MetricItem(
                    label = stringResource(R.string.results_r02_mae),
                    value = points(metrics.meanAbsoluteError),
                    detail = stringResource(R.string.results_r02_mae_body, metrics.estimateN),
                    tone = MetricTone.ACCENT,
                ),
                MetricItem(
                    label = stringResource(R.string.results_r02_final_error),
                    value = points(metrics.finalPosteriorError),
                    detail = stringResource(R.string.results_r02_final_body, metrics.finalN),
                ),
                MetricItem(
                    label = stringResource(R.string.results_r02_directional),
                    value = metrics.directionalAccuracy?.let { formatPercent(it) }
                        ?: stringResource(R.string.results_insufficient),
                    detail = stringResource(R.string.results_r02_directional_body, metrics.directionN),
                ),
                MetricItem(
                    label = stringResource(R.string.results_r02_prior_deviation),
                    value = points(metrics.initialPriorDeviation),
                    detail = stringResource(R.string.results_r02_prior_body, metrics.initialN),
                ),
            ),
        )
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(R.string.results_r02_units),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(Spacing.md.dp))
        SectionTitle(stringResource(R.string.results_r02_family_title))
        Spacer(Modifier.height(Spacing.xs.dp))
        InfoCard {
            ResultsTable(
                columns = listOf(
                    TableColumn(stringResource(R.string.results_r01_family_col), 1.8f),
                    TableColumn(stringResource(R.string.results_r02_family_mae_col), 0.9f, TextAlign.End),
                    TableColumn(stringResource(R.string.results_r02_family_final_col), 0.9f, TextAlign.End),
                    TableColumn(stringResource(R.string.results_n_short), 0.7f, TextAlign.End),
                ),
                rows = listOf(
                    BayesTrial.FAMILY_INCREASING,
                    BayesTrial.FAMILY_DECREASING,
                    BayesTrial.FAMILY_MIXED,
                ).map { family ->
                    val summary = metrics.byFamily[family]
                    TableRowData(
                        listOf(
                            TableCell(familyLabel(family)),
                            TableCell(points(summary?.meanAbsoluteError)),
                            TableCell(points(summary?.finalError)),
                            TableCell((summary?.estimateN ?: 0).toString()),
                        ),
                    )
                },
            )
        }

        Spacer(Modifier.height(Spacing.md.dp))
        SectionTitle(stringResource(R.string.results_r02_scenarios_title))
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(R.string.results_r02_scenarios_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.sm.dp))
        for (summary in metrics.scenarios) {
            val scenario = BayesScenarios.byId(summary.scenarioId)
            val steps = metrics.outcomes
                .filter { it.scenarioId == summary.scenarioId && it.exclusion == null }
                .sortedBy { it.stepIndex }
            InfoCard {
                Text(
                    scenario?.hypothesis(language)
                        ?: stringResource(R.string.results_r02_scenario_missing, summary.scenarioId),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(Spacing.xs.dp))
                LabelValueRow(
                    stringResource(R.string.results_r02_scenario_prior),
                    stringResource(R.string.results_r02_percent, summary.priorPercent),
                )
                LabelValueRow(
                    stringResource(R.string.results_r02_scenario_steps),
                    stringResource(
                        R.string.results_r02_steps_value,
                        summary.stepsPresented,
                        summary.totalSteps,
                    ),
                )
                if (summary.family == BayesTrial.FAMILY_MIXED) {
                    LabelValueRow(
                        stringResource(R.string.results_r02_scenario_family),
                        familyLabel(summary.family),
                    )
                }
                Spacer(Modifier.height(Spacing.sm.dp))
                ResultsTable(
                    columns = listOf(
                        TableColumn(stringResource(R.string.results_r02_evidence_col), 1f),
                        TableColumn(stringResource(R.string.results_r02_estimate_col), 0.9f, TextAlign.End),
                        TableColumn(stringResource(R.string.results_r02_normative_col), 0.9f, TextAlign.End),
                        TableColumn(stringResource(R.string.results_r02_error_col), 0.8f, TextAlign.End),
                        TableColumn(stringResource(R.string.results_r02_direction_col), 1.3f, TextAlign.End),
                    ),
                    rows = steps.map { step ->
                        val directionTone = when (step.directionCorrect) {
                            true -> MetricTone.NEUTRAL
                            false -> MetricTone.WARNING
                            null -> MetricTone.NEUTRAL
                        }
                        TableRowData(
                            listOf(
                                TableCell(stringResource(R.string.results_r02_step_row, step.stepIndex)),
                                TableCell(step.estimatePercent?.let { "$it%" } ?: "—"),
                                TableCell("${step.normativePercent}%"),
                                TableCell(step.absoluteError?.toString() ?: "—"),
                                TableCell(
                                    step.directionCorrect?.let {
                                        stringResource(
                                            if (it) R.string.results_r02_direction_ok
                                            else R.string.results_r02_direction_wrong,
                                        )
                                    } ?: "—",
                                    directionTone,
                                ),
                            ),
                        )
                    },
                    emptyText = stringResource(R.string.results_table_empty),
                )
                summary.finalError?.let {
                    Spacer(Modifier.height(Spacing.xs.dp))
                    LabelValueRow(
                        stringResource(R.string.results_r02_scenario_final),
                        stringResource(R.string.results_r02_percent, it),
                    )
                }
                if (scenario != null) {
                    Spacer(Modifier.height(Spacing.xs.dp))
                    Text(
                        scenario.explanation(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(Spacing.sm.dp))
        }

        Spacer(Modifier.height(Spacing.md.dp))
        SectionTitle(stringResource(R.string.results_r02_flags_title))
        Spacer(Modifier.height(Spacing.xs.dp))
        FlagsSection(flags)
    }
}

@Composable
private fun familyLabel(family: String): String = stringResource(
    when (family) {
        BayesTrial.FAMILY_INCREASING -> R.string.results_r02_family_increasing
        BayesTrial.FAMILY_DECREASING -> R.string.results_r02_family_decreasing
        else -> R.string.results_r02_family_mixed
    },
)

private fun points(value: Double?): String =
    value?.let { String.format(Locale.US, "%.1f", it) } ?: "—"
