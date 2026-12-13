package com.observer.core.model

data class ScientificSource(
    val citation: String,
)

data class ScientificDossier(
    val construct: String,
    val operationalDefinition: String,
    val theoreticalBasis: String,
    val primaryReference: ScientificSource,
    val secondaryReferences: List<ScientificSource>,
    val knownReliability: String,
    val knownValidity: String,
    val limitations: List<String>,
    val targetPopulation: String,
)

data class DesignSpec(
    val practiceTrialCount: Int,
    val readinessTrialCount: Int,
    val mainTrialCount: Int,
    val conditionCounts: Map<String, Int>,
    val maxConsecutiveSameCondition: Int,
    /** Extra design values, for example set sizes. Part of the protocol hash. */
    val parameters: Map<String, String> = emptyMap(),
)

/** Reads a numeric design parameter, or null when it is absent or not a number. */
fun DesignSpec.parameterLong(key: String): Long? = parameters[key]?.toLongOrNull()

data class ScoringPolicy(
    val version: ScoringVersion,
    val reactionTimeMinMs: Double,
    val reactionTimeMaxMs: Double,
    val minimumCorrectTrialsPerCondition: Int,
    val bootstrapResamples: Int,
    val confidenceLevel: Double,
    /** Minimum valid responses per condition-and-parameter cell. Zero means no cell rule. */
    val minimumValidPerCell: Int = 0,
)

data class ExperimentProtocol(
    val schemaVersion: Int,
    val experimentId: ExperimentId,
    val protocolVersion: ProtocolVersion,
    val domain: CognitiveDomain,
    val titleFa: String,
    val titleEn: String,
    val language: String,
    val design: DesignSpec,
    val scoring: ScoringPolicy,
    val dossier: ScientificDossier,
    val protocolHash: ProtocolHash,
) {
    val totalTrials: Int
        get() = design.practiceTrialCount + design.readinessTrialCount + design.mainTrialCount
}
