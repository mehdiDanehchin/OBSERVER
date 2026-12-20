package com.observer.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.observer.core.designsystem.InfoCard
import com.observer.core.designsystem.ObserverExperimentRow
import com.observer.core.designsystem.ObserverGlyphTile
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.ObserverStatusPill
import com.observer.core.designsystem.ObserverTopBar
import com.observer.core.designsystem.SectionTitle
import com.observer.core.designsystem.Spacing
import com.observer.core.designsystem.StatusTone
import com.observer.core.model.CognitiveDomain

@Composable
fun DomainScreen(
    domain: CognitiveDomain,
    experiments: List<ExperimentDescriptor>,
    onOpenExperiment: (String) -> Unit,
    onBack: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val language = locale.language
    val domainExperiments = experiments.filter { it.domain == domain }

    ObserverScreen {
        Spacer(Modifier.height(Spacing.sm.dp))
        ObserverTopBar(
            title = stringResource(domain.titleRes()),
            backLabel = stringResource(R.string.home_back),
            onBack = onBack,
        )
        Spacer(Modifier.height(Spacing.sm.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            InfoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    ObserverGlyphTile(
                        glyph = domain.glyph(),
                        active = domainExperiments.isNotEmpty(),
                        size = 46.dp,
                    )
                    Spacer(Modifier.width(Spacing.md.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(domain.descriptionRes()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(Spacing.md.dp))
                        ObserverStatusPill(
                            text = if (domainExperiments.isEmpty()) {
                                stringResource(R.string.home_soon)
                            } else {
                                stringResource(R.string.home_domain_active_count, domainExperiments.size)
                            },
                            tone = if (domainExperiments.isEmpty()) StatusTone.SOON else StatusTone.ACTIVE,
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.lg.dp))
            SectionTitle(stringResource(R.string.home_domain_experiments_title))
            Spacer(Modifier.height(Spacing.sm.dp))

            if (domainExperiments.isEmpty()) {
                InfoCard {
                    Text(
                        stringResource(R.string.home_soon),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                domainExperiments.forEachIndexed { index, experiment ->
                    ObserverExperimentRow(
                        title = experiment.title(language),
                        index = String.format(locale, "%02d", index + 1),
                        meta = stringResource(experimentDescriptionRes(experiment.id)),
                        status = stringResource(R.string.home_status_available),
                        onClick = { onOpenExperiment(experiment.id) },
                    )
                    if (index < domainExperiments.lastIndex) {
                        Spacer(Modifier.height(Spacing.sm.dp))
                    }
                }
            }
            Spacer(Modifier.height(Spacing.lg.dp))
        }
    }
}
