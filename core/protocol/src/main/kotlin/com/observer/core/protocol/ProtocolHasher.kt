package com.observer.core.protocol

import com.observer.core.model.ExperimentProtocol
import java.security.MessageDigest

/**
 * Builds the canonical text of a protocol and hashes it with SHA-256.
 *
 * The canonical text contains only the parts that change the trials or the scoring:
 * schema, id, version, domain, design counts, scoring policy and version. Titles, language
 * and dossier text are left out, because a translation must not create a new protocol
 * identity.
 *
 * Lines are joined with `\n` and ordered explicitly. Condition names are sorted, so map
 * iteration order cannot change the hash.
 */
object ProtocolHasher {

    const val LEGACY_P01_V1_HASH =
        "48345873fc1ef99fff3a342a00246a55d9c3b637839ebfdf2d8c340e8c3595f7"

    private const val SCHEMA_LINE = "OBSERVER-PROTOCOL"

    fun canonical(protocol: ExperimentProtocol): String {
        val design = protocol.design
        val scoring = protocol.scoring
        val conditions = design.conditionCounts.entries
            .sortedBy { it.key }
            .joinToString("\n") { "condition.${it.key}=${it.value}" }
        return buildString {
            appendLine(SCHEMA_LINE)
            appendLine("schema=${protocol.schemaVersion}")
            appendLine("id=${protocol.experimentId.value}")
            appendLine("version=${protocol.protocolVersion.value}")
            appendLine("domain=${protocol.domain.name}")
            appendLine("practice=${design.practiceTrialCount}")
            appendLine("readiness=${design.readinessTrialCount}")
            appendLine("main=${design.mainTrialCount}")
            appendLine(conditions)
            appendLine("maxRun=${design.maxConsecutiveSameCondition}")
            for ((key, value) in design.parameters.entries.sortedBy { it.key }) {
                appendLine("parameter.$key=$value")
            }
            appendLine("scoring=${scoring.version.value}")
            appendLine("rtMin=${scoring.reactionTimeMinMs}")
            appendLine("rtMax=${scoring.reactionTimeMaxMs}")
            appendLine("minCorrect=${scoring.minimumCorrectTrialsPerCondition}")
            appendLine("bootstrap=${scoring.bootstrapResamples}")
            appendLine("minCell=${scoring.minimumValidPerCell}")
            append("ci=${scoring.confidenceLevel}")
        }
    }

    fun hash(protocol: ExperimentProtocol): String = sha256(canonical(protocol))

    fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /**
     * P01 v1.0.0 was released before this canonical format. Its stored hash is kept so
     * existing sessions still resume. New protocols must use [hash].
     */
    fun legacyHashFor(protocol: ExperimentProtocol): String? =
        if (protocol.experimentId.value == "P01" && protocol.protocolVersion.value == "1.0.0") {
            LEGACY_P01_V1_HASH
        } else {
            null
        }

    fun matchesDeclaredHash(protocol: ExperimentProtocol): Boolean {
        val declared = protocol.protocolHash.value
        return declared == hash(protocol) || declared == legacyHashFor(protocol)
    }
}
