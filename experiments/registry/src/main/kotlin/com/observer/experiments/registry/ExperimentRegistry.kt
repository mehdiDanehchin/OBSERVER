package com.observer.experiments.registry

import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.ExperimentId
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ItemGeometrySpec
import com.observer.core.protocol.ProtocolIssue
import com.observer.core.protocol.ProtocolValidator
import com.observer.core.protocol.SemanticVersion

/**
 * One experiment as the app sees it: its protocol, its deterministic trial generator, the
 * identifier of its scoring module and the optional presentation geometry its protocol
 * declares. The registry does not run trials, score them or interpret the geometry.
 */
data class RegisteredExperiment(
    val protocol: ExperimentProtocol,
    val generator: TrialGenerator,
    val analysisId: String,
    /**
     * Immutable presentation geometry derived from the protocol's hashed parameters by the
     * experiment module; `null` when the experiment declares none. The registry only carries
     * the value: it does not parse parameters, resolve pixels or apply a clamp.
     */
    val itemGeometry: ItemGeometrySpec? = null,
) {
    val experimentId: ExperimentId get() = protocol.experimentId
    val version: SemanticVersion
        get() = SemanticVersion.parseOrNull(protocol.protocolVersion.value)
            ?: SemanticVersion(0, 0, 0)
}

sealed interface RegistryIssue {
    data class DuplicateVersion(
        val experimentId: String,
        val version: String,
    ) : RegistryIssue

    data class InvalidProtocol(
        val experimentId: String,
        val issues: List<ProtocolIssue>,
    ) : RegistryIssue

    data class EmptyAnalysisId(
        val experimentId: String,
    ) : RegistryIssue
}

class ExperimentRegistryException(val issues: List<RegistryIssue>) : IllegalArgumentException(
    "experiment registry is invalid: " +
        issues.joinToString("; ") {
            when (it) {
                is RegistryIssue.DuplicateVersion -> "duplicate ${it.experimentId}@${it.version}"
                is RegistryIssue.InvalidProtocol -> "invalid ${it.experimentId}"
                is RegistryIssue.EmptyAnalysisId -> "empty analysis id for ${it.experimentId}"
            }
        },
)

/**
 * Immutable set of experiments. Registration validates every protocol and rejects a
 * repeated `id@version`. Two versions of one experiment may coexist; [find] returns the
 * highest version unless a version is given.
 */
class ExperimentRegistry private constructor(
    private val entries: List<RegisteredExperiment>,
) {

    fun all(): List<RegisteredExperiment> = entries

    fun protocols(): List<ExperimentProtocol> = entries.map { it.protocol }

    fun find(experimentId: String, version: String? = null): RegisteredExperiment? {
        val candidates = entries.filter { it.experimentId.value == experimentId }
        if (version != null) return candidates.firstOrNull { it.protocol.protocolVersion.value == version }
        return candidates.maxByOrNull { it.version }
    }

    fun require(experimentId: String, version: String? = null): RegisteredExperiment =
        find(experimentId, version)
            ?: throw NoSuchElementException("experiment $experimentId${version?.let { "@$it" } ?: ""} is not registered")

    fun ids(): Set<String> = entries.map { it.experimentId.value }.toSet()

    companion object {
        fun inspect(entries: List<RegisteredExperiment>): List<RegistryIssue> = buildList {
            val seen = mutableSetOf<String>()
            for (entry in entries) {
                val id = entry.protocol.experimentId.value
                val version = entry.protocol.protocolVersion.value
                val key = "$id@$version"
                if (!seen.add(key)) {
                    add(RegistryIssue.DuplicateVersion(id, version))
                }
                if (entry.analysisId.isBlank()) {
                    add(RegistryIssue.EmptyAnalysisId(id))
                }
                val protocolIssues = ProtocolValidator.validate(entry.protocol)
                if (protocolIssues.isNotEmpty()) {
                    add(RegistryIssue.InvalidProtocol(id, protocolIssues))
                }
            }
        }

        fun of(vararg entries: RegisteredExperiment): ExperimentRegistry {
            val issues = inspect(entries.toList())
            if (issues.isNotEmpty()) throw ExperimentRegistryException(issues)
            return ExperimentRegistry(entries.toList())
        }

        fun of(entries: List<RegisteredExperiment>): ExperimentRegistry {
            val issues = inspect(entries)
            if (issues.isNotEmpty()) throw ExperimentRegistryException(issues)
            return ExperimentRegistry(entries.toList())
        }
    }
}
