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
import com.observer.core.model.ConfirmationEvidenceOption
import com.observer.experiments.confirmationbias.ConfirmationMetrics
import com.observer.experiments.confirmationbias.ConfirmationScenarios
import java.util.Locale

/**
 * R03 results: descriptive evidence selection, evaluated diagnostic strength and confidence
 * revision, computed from the stored responses by `ConfirmationAnalysis` and never recomputed
 * here. Every figure is descriptive: no significance test, confidence interval or bias score
 * exists in the analysis, and none is drawn here.
 */
@Composable
internal fun ConfirmationResultsSection(
    metrics: ConfirmationMetrics,
    flags: List<DeclaredFlag>,
    language: String,
) {
    Column {
        MetricGrid(
            items = listOf(
                MetricItem(
                    label = stringResource(R.string.results_r03_confirming),
                    value = metrics.confirmingSelected.toString(),
                    detail = stringResource(R.string.results_r03_confirming_body, metrics.confirmingAvailable),
                    tone = MetricTone.ACCENT,
                ),
                MetricItem(
                    label = stringResource(R.string.results_r03_disconfirming),
                    value = metrics.disconfirmingSelected.toString(),
                    detail = stringResource(R.string.results_r03_disconfirming_body, metrics.disconfirmingAvailable),
                ),
                MetricItem(
                    label = stringResource(R.string.results_r03_rate_diff),
                    value = r03Signed2(metrics.selectionRateDifference),
                    detail = stringResource(R.string.results_r03_rate_diff_body, metrics.analysedScenarios),
                ),
                MetricItem(
                    label = stringResource(R.string.results_r03_share),
                    value = metrics.confirmationShare?.let { r03Percent0(it) } ?: "—",
                    detail = stringResource(
                        R.string.results_r03_share_body,
                        metrics.confirmingSelected + metrics.disconfirmingSelected,
                    ),
                ),
                MetricItem(
                    label = stringResource(R.string.results_r03_first),
                    value = "${metrics.firstSelectionConfirming} / ${metrics.firstSelectionN}",
                    detail = stringResource(R.string.results_r03_first_body, metrics.firstSelectionN),
                ),
                MetricItem(
                    label = stringResource(R.string.results_r03_eval_diff),
                    value = r03Signed2(metrics.evaluation.strengthAdjustedDifference),
                    detail = stringResource(R.string.results_r03_eval_diff_body, metrics.evaluation.strengthAdjustedN),
                ),
            ),
        )
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(R.string.results_r03_units),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(R.string.results_r03_descriptive_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(Spacing.md.dp))
        SectionTitle(stringResource(R.string.results_r03_scenario_title))
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(R.string.results_r03_order_legend),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.sm.dp))
        InfoCard {
            ResultsTable(
                columns = listOf(
                    TableColumn(stringResource(R.string.results_r03_scenario_col), 1.9f),
                    TableColumn(stringResource(R.string.results_r03_confirming_short), 0.8f, TextAlign.End),
                    TableColumn(stringResource(R.string.results_r03_disconfirming_short), 0.8f, TextAlign.End),
                    TableColumn(stringResource(R.string.results_r03_order_col), 0.7f, TextAlign.End),
                    TableColumn(stringResource(R.string.results_r03_first_col), 1f, TextAlign.End),
                ),
                rows = metrics.scenarios.map { outcome ->
                    TableRowData(
                        listOf(
                            TableCell(scenarioHypothesis(outcome.scenarioId, language)),
                            TableCell(outcome.confirmingSelected.toString()),
                            TableCell(outcome.disconfirmingSelected.toString()),
                            TableCell(outcome.orderPattern ?: "—"),
                            TableCell(firstChoiceLabel(outcome.firstSelectionDirection)),
                        ),
                    )
                },
                emptyText = stringResource(R.string.results_table_empty),
            )
        }

        Spacer(Modifier.height(Spacing.md.dp))
        SectionTitle(stringResource(R.string.results_r03_order_title))
        Spacer(Modifier.height(Spacing.xs.dp))
        InfoCard {
            ResultsTable(
                columns = listOf(
                    TableColumn(stringResource(R.string.results_r03_pattern_col), 1.4f),
                    TableColumn(stringResource(R.string.results_r03_count_col), 0.8f, TextAlign.End),
                ),
                rows = metrics.orderPatterns.toSortedMap().map { (pattern, count) ->
                    TableRowData(listOf(TableCell(pattern), TableCell(count.toString())))
                },
                emptyText = stringResource(R.string.results_table_empty),
            )
        }

        Spacer(Modifier.height(Spacing.md.dp))
        SectionTitle(stringResource(R.string.results_r03_evaluation_title))
        Spacer(Modifier.height(Spacing.xs.dp))
        InfoCard {
            ResultsTable(
                columns = listOf(
                    TableColumn(stringResource(R.string.results_r03_strength_col), 1.5f),
                    TableColumn(stringResource(R.string.results_r03_confirming_mean_col), 1.1f, TextAlign.End),
                    TableColumn(stringResource(R.string.results_r03_disconfirming_mean_col), 1.1f, TextAlign.End),
                    TableColumn(stringResource(R.string.results_r03_diff_col), 0.8f, TextAlign.End),
                ),
                rows = listOf(
                    R.string.results_r03_all_row to metrics.evaluation.overall,
                    R.string.results_r03_strong_row to metrics.evaluation.strong,
                    R.string.results_r03_weak_row to metrics.evaluation.weak,
                ).map { (labelRes, summary) ->
                    TableRowData(
                        listOf(
                            TableCell(stringResource(labelRes)),
                            TableCell(meanWithN(summary.confirmingMean, summary.confirmingN)),
                            TableCell(meanWithN(summary.disconfirmingMean, summary.disconfirmingN)),
                            TableCell(r03Signed2(summary.difference)),
                        ),
                    )
                },
            )
        }
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(R.string.results_r03_eval_table_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(Spacing.md.dp))
        SectionTitle(stringResource(R.string.results_r03_revision_title))
        Spacer(Modifier.height(Spacing.xs.dp))
        MetricGrid(
            items = listOf(
                MetricItem(
                    label = stringResource(R.string.results_r03_initial_mean),
                    value = r03Decimal1(metrics.initialConfidenceMean),
                    detail = stringResource(R.string.results_r03_revision_body, metrics.confidenceN),
                ),
                MetricItem(
                    label = stringResource(R.string.results_r03_final_mean),
                    value = r03Decimal1(metrics.finalConfidenceMean),
                    detail = stringResource(R.string.results_r03_revision_body, metrics.confidenceN),
                ),
                MetricItem(
                    label = stringResource(R.string.results_r03_mean_change),
                    value = r03Signed1(metrics.meanConfidenceChange),
                    detail = stringResource(R.string.results_r03_revision_body, metrics.confidenceN),
                    tone = MetricTone.ACCENT,
                ),
                MetricItem(
                    label = stringResource(R.string.results_r03_revision_counts),
                    value = "${metrics.revisionUp} / ${metrics.revisionDown} / ${metrics.revisionUnchanged}",
                    detail = stringResource(R.string.results_r03_revision_body, metrics.confidenceN),
                ),
            ),
        )

        Spacer(Modifier.height(Spacing.sm.dp))
        Text(
            stringResource(R.string.results_r03_after_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.xs.dp))
        InfoCard {
            ResultsTable(
                columns = listOf(
                    TableColumn(stringResource(R.string.results_r03_type_col), 1.6f),
                    TableColumn(stringResource(R.string.results_n_short), 0.6f, TextAlign.End),
                    TableColumn(stringResource(R.string.results_r03_change_col), 1f, TextAlign.End),
                ),
                rows = listOf(
                    Triple(R.string.results_r03_after_confirming, metrics.confirmingOnlyN, metrics.meanChangeConfirmingOnly),
                    Triple(R.string.results_r03_after_disconfirming, metrics.disconfirmingOnlyN, metrics.meanChangeDisconfirmingOnly),
                    Triple(R.string.results_r03_after_mixed, metrics.mixedN, metrics.meanChangeMixed),
                ).map { (labelRes, n, mean) ->
                    TableRowData(
                        listOf(
                            TableCell(stringResource(labelRes)),
                            TableCell(n.toString()),
                            TableCell(r03Signed1(mean)),
                        ),
                    )
                },
            )
        }
        Spacer(Modifier.height(Spacing.sm.dp))
        InfoCard {
            LabelValueRow(
                stringResource(R.string.results_r03_consistency),
                "${metrics.revisionDirectionConsistent} / ${metrics.revisionDirectionN}",
            )
            Text(
                stringResource(
                    R.string.results_r03_consistency_body,
                    metrics.revisionDirectionConsistent,
                    metrics.revisionDirectionN,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(Spacing.md.dp))
        SectionTitle(stringResource(R.string.results_r03_details_title))
        Spacer(Modifier.height(Spacing.xs.dp))
        for (outcome in metrics.scenarios) {
            InfoCard {
                Text(
                    scenarioHypothesis(outcome.scenarioId, language),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(Spacing.xs.dp))
                val exclusion = outcome.exclusion
                if (exclusion != null) {
                    Text(
                        stringResource(
                            R.string.results_r03_scenario_excluded,
                            exclusionLabel(exclusion),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                } else {
                    LabelValueRow(
                        stringResource(R.string.results_r03_scenario_initial),
                        outcome.initialConfidence?.let { stringResource(R.string.results_r02_percent, it) } ?: "—",
                    )
                    LabelValueRow(
                        stringResource(R.string.results_r03_scenario_final),
                        outcome.finalConfidence?.let { stringResource(R.string.results_r02_percent, it) } ?: "—",
                    )
                    LabelValueRow(
                        stringResource(R.string.results_r03_scenario_change),
                        outcome.confidenceChange?.let { r03SignedInt(it) } ?: "—",
                    )
                    for (selection in outcome.selections) {
                        val option = ConfirmationScenarios.byId(outcome.scenarioId)
                            ?.options?.firstOrNull { it.id == selection.optionId }
                        Spacer(Modifier.height(Spacing.sm.dp))
                        Text(
                            stringResource(R.string.results_r03_selection_row, selection.order) +
                                " · " +
                                (option?.label(language) ?: selection.optionId),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(Modifier.height(2.dp))
                        val rating = selection.evaluation
                        Text(
                            if (rating != null) {
                                stringResource(
                                    R.string.results_r03_selection_meta,
                                    directionLabel(selection.direction),
                                    strengthLabel(selection.strength),
                                    rating,
                                )
                            } else {
                                stringResource(
                                    R.string.results_r03_selection_meta_plain,
                                    directionLabel(selection.direction),
                                    strengthLabel(selection.strength),
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (option != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                option.finding(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(Spacing.sm.dp))
        }

        Spacer(Modifier.height(Spacing.md.dp))
        SectionTitle(stringResource(R.string.results_r03_flags_title))
        Spacer(Modifier.height(Spacing.xs.dp))
        FlagsSection(flags)
    }
}

private fun scenarioHypothesis(scenarioId: String, language: String): String =
    ConfirmationScenarios.byId(scenarioId)?.hypothesis(language) ?: scenarioId

@Composable
private fun firstChoiceLabel(direction: String?): String = when (direction) {
    ConfirmationEvidenceOption.DIRECTION_CONFIRMING -> stringResource(R.string.results_r03_first_confirming)
    ConfirmationEvidenceOption.DIRECTION_DISCONFIRMING -> stringResource(R.string.results_r03_first_disconfirming)
    else -> "—"
}

@Composable
private fun directionLabel(direction: String): String = when (direction) {
    ConfirmationEvidenceOption.DIRECTION_CONFIRMING -> stringResource(R.string.results_r03_direction_confirming)
    else -> stringResource(R.string.results_r03_direction_disconfirming)
}

@Composable
private fun strengthLabel(strength: String): String = when (strength) {
    ConfirmationEvidenceOption.STRENGTH_STRONG -> stringResource(R.string.results_r03_strength_strong)
    else -> stringResource(R.string.results_r03_strength_weak)
}

@Composable
private fun exclusionLabel(code: String): String = stringResource(
    when (code) {
        "missingPayload" -> R.string.results_r03_excl_missing
        "inconsistentPayload" -> R.string.results_r03_excl_inconsistent
        "invalidResponse" -> R.string.results_r03_excl_invalid
        "invalidSelectionSequence" -> R.string.results_r03_excl_sequence
        "incompleteScenario" -> R.string.results_r03_excl_incomplete
        else -> R.string.results_r03_excl_unknown
    },
)

private fun meanWithN(mean: Double?, n: Int): String =
    if (mean == null) "—" else r03Isolate(String.format(Locale.US, "%.2f", mean) + " (" + n + ")")

internal fun r03Isolate(text: String): String = "\u2066" + text + "\u2069"

internal fun r03Signed2(value: Double?): String =
    value?.let { r03Isolate(String.format(Locale.US, "%+.2f", it)) } ?: "—"

internal fun r03Signed1(value: Double?): String =
    value?.let { r03Isolate(String.format(Locale.US, "%+.1f", it)) } ?: "—"

internal fun r03Decimal1(value: Double?): String =
    value?.let { r03Isolate(String.format(Locale.US, "%.1f", it)) } ?: "—"

internal fun r03Percent0(value: Double): String =
    r03Isolate(String.format(Locale.US, "%.0f%%", value * 100.0))

internal fun r03SignedInt(value: Int): String =
    r03Isolate(if (value > 0) "+$value" else value.toString())
