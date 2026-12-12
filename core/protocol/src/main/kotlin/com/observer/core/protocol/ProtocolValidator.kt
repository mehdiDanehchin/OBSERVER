package com.observer.core.protocol

import com.observer.core.model.ExperimentProtocol

enum class ProtocolIssueCode {
    SCHEMA_VERSION_UNSUPPORTED,
    EXPERIMENT_ID_INVALID,
    PROTOCOL_VERSION_INVALID,
    TITLE_MISSING,
    PRACTICE_NEGATIVE,
    READINESS_NEGATIVE,
    MAIN_NOT_POSITIVE,
    CONDITION_COUNTS_EMPTY,
    CONDITION_COUNT_INVALID,
    CONDITION_SUM_MISMATCH,
    MAX_RUN_INVALID,
    PARAMETER_INVALID,
    SCORING_VERSION_INVALID,
    REACTION_BOUNDS_INVALID,
    MINIMUM_CORRECT_INVALID,
    MINIMUM_CORRECT_EXCEEDS_CONDITION,
    CELL_MINIMUM_INVALID,
    BOOTSTRAP_INVALID,
    CONFIDENCE_INVALID,
    HASH_INVALID,
    HASH_MISMATCH,
    DOSSIER_INCOMPLETE,
}

data class ProtocolIssue(
    val code: ProtocolIssueCode,
    val field: String,
    val message: String,
)

/**
 * Checks a protocol before it can be registered or stored. The checks cover the schema
 * shape, the design arithmetic, the scoring bounds and the declared hash.
 */
object ProtocolValidator {

    const val SUPPORTED_SCHEMA_VERSION = 1
    private val ID_PATTERN = Regex("^[A-Z]\\d{2}$")
    private val HASH_PATTERN = Regex("^[0-9a-f]{64}$")

    fun validate(protocol: ExperimentProtocol): List<ProtocolIssue> = buildList {
        if (protocol.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.SCHEMA_VERSION_UNSUPPORTED,
                    "schemaVersion",
                    "schema ${protocol.schemaVersion} is not supported",
                ),
            )
        }
        if (!ID_PATTERN.matches(protocol.experimentId.value)) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.EXPERIMENT_ID_INVALID,
                    "experimentId",
                    "id must be one letter and two digits, for example P02",
                ),
            )
        }
        if (SemanticVersion.parseOrNull(protocol.protocolVersion.value) == null) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.PROTOCOL_VERSION_INVALID,
                    "protocolVersion",
                    "version must be major.minor.patch",
                ),
            )
        }
        if (SemanticVersion.parseOrNull(protocol.scoring.version.value) == null) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.SCORING_VERSION_INVALID,
                    "scoring.version",
                    "version must be major.minor.patch",
                ),
            )
        }
        if (protocol.titleFa.isBlank() || protocol.titleEn.isBlank()) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.TITLE_MISSING,
                    "title",
                    "both Persian and English titles are required",
                ),
            )
        }

        val design = protocol.design
        if (design.practiceTrialCount < 0) {
            add(ProtocolIssue(ProtocolIssueCode.PRACTICE_NEGATIVE, "design.practiceTrialCount", "must be >= 0"))
        }
        if (design.readinessTrialCount < 0) {
            add(ProtocolIssue(ProtocolIssueCode.READINESS_NEGATIVE, "design.readinessTrialCount", "must be >= 0"))
        }
        if (design.mainTrialCount <= 0) {
            add(ProtocolIssue(ProtocolIssueCode.MAIN_NOT_POSITIVE, "design.mainTrialCount", "must be > 0"))
        }
        if (design.conditionCounts.isEmpty()) {
            add(ProtocolIssue(ProtocolIssueCode.CONDITION_COUNTS_EMPTY, "design.conditionCounts", "at least one condition is required"))
        } else {
            for ((condition, count) in design.conditionCounts) {
                if (condition.isBlank()) {
                    add(ProtocolIssue(ProtocolIssueCode.CONDITION_COUNT_INVALID, "design.conditionCounts", "condition name is blank"))
                }
                if (count < 0) {
                    add(
                        ProtocolIssue(
                            ProtocolIssueCode.CONDITION_COUNT_INVALID,
                            "design.conditionCounts.$condition",
                            "count must be >= 0",
                        ),
                    )
                }
            }
            val sum = design.conditionCounts.values.sum()
            if (sum != design.mainTrialCount) {
                add(
                    ProtocolIssue(
                        ProtocolIssueCode.CONDITION_SUM_MISMATCH,
                        "design.conditionCounts",
                        "conditions add to $sum but main is ${design.mainTrialCount}",
                    ),
                )
            }
        }
        if (design.maxConsecutiveSameCondition <= 0) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.MAX_RUN_INVALID,
                    "design.maxConsecutiveSameCondition",
                    "must be > 0",
                ),
            )
        }
        for ((key, value) in design.parameters) {
            if (key.isBlank() || value.isBlank()) {
                add(
                    ProtocolIssue(
                        ProtocolIssueCode.PARAMETER_INVALID,
                        "design.parameters.$key",
                        "parameter names and values must not be blank",
                    ),
                )
            }
        }

        val scoring = protocol.scoring
        if (!(scoring.reactionTimeMinMs >= 0.0) || scoring.reactionTimeMaxMs <= scoring.reactionTimeMinMs) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.REACTION_BOUNDS_INVALID,
                    "scoring.reactionTime",
                    "minimum must be >= 0 and smaller than maximum",
                ),
            )
        }
        if (scoring.minimumCorrectTrialsPerCondition <= 0) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.MINIMUM_CORRECT_INVALID,
                    "scoring.minimumCorrectTrialsPerCondition",
                    "must be > 0",
                ),
            )
        } else {
            val smallest = design.conditionCounts.values.minOrNull() ?: 0
            if (scoring.minimumCorrectTrialsPerCondition > smallest) {
                add(
                    ProtocolIssue(
                        ProtocolIssueCode.MINIMUM_CORRECT_EXCEEDS_CONDITION,
                        "scoring.minimumCorrectTrialsPerCondition",
                        "minimum ${scoring.minimumCorrectTrialsPerCondition} is larger than the smallest condition ($smallest)",
                    ),
                )
            }
        }
        if (scoring.minimumValidPerCell < 0) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.CELL_MINIMUM_INVALID,
                    "scoring.minimumValidPerCell",
                    "must be >= 0",
                ),
            )
        }
        if (scoring.bootstrapResamples < 0) {
            add(ProtocolIssue(ProtocolIssueCode.BOOTSTRAP_INVALID, "scoring.bootstrapResamples", "must be >= 0"))
        }
        if (scoring.confidenceLevel <= 0.0 || scoring.confidenceLevel >= 1.0) {
            add(ProtocolIssue(ProtocolIssueCode.CONFIDENCE_INVALID, "scoring.confidenceLevel", "must be between 0 and 1"))
        }

        val declaredHash = protocol.protocolHash.value
        if (!HASH_PATTERN.matches(declaredHash)) {
            add(ProtocolIssue(ProtocolIssueCode.HASH_INVALID, "protocolHash", "must be 64 lowercase hex characters"))
        } else if (!ProtocolHasher.matchesDeclaredHash(protocol)) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.HASH_MISMATCH,
                    "protocolHash",
                    "declared hash does not match the canonical protocol",
                ),
            )
        }

        val dossier = protocol.dossier
        if (dossier.construct.isBlank() ||
            dossier.operationalDefinition.isBlank() ||
            dossier.primaryReference.citation.isBlank()
        ) {
            add(
                ProtocolIssue(
                    ProtocolIssueCode.DOSSIER_INCOMPLETE,
                    "dossier",
                    "construct, operational definition and primary reference are required",
                ),
            )
        }
    }

    fun isValid(protocol: ExperimentProtocol): Boolean = validate(protocol).isEmpty()

    /** Throws with every issue, so the caller sees all problems at once. */
    fun requireValid(protocol: ExperimentProtocol) {
        val issues = validate(protocol)
        if (issues.isNotEmpty()) {
            throw InvalidProtocolException(protocol.experimentId.value, issues)
        }
    }
}

class InvalidProtocolException(
    val experimentId: String,
    val issues: List<ProtocolIssue>,
) : IllegalArgumentException(
    "protocol $experimentId is invalid: " + issues.joinToString("; ") { "${it.code}(${it.field})" },
)
