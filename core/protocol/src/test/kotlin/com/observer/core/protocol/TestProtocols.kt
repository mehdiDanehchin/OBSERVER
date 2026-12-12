package com.observer.core.protocol

import com.observer.core.model.CognitiveDomain
import com.observer.core.model.DesignSpec
import com.observer.core.model.ExperimentId
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ProtocolHash
import com.observer.core.model.ProtocolVersion
import com.observer.core.model.ScientificDossier
import com.observer.core.model.ScientificSource
import com.observer.core.model.ScoringPolicy
import com.observer.core.model.ScoringVersion

/** Builds a valid synthetic protocol with the real canonical hash attached. */
object TestProtocols {

    fun valid(
        id: String = "P02",
        version: String = "1.0.0",
        practice: Int = 6,
        readiness: Int = 4,
        main: Int = 40,
        conditions: Map<String, Int> = mapOf("ABSENT" to 20, "PRESENT" to 20),
        minCorrect: Int = 5,
    ): ExperimentProtocol {
        val draft = ExperimentProtocol(
            schemaVersion = 1,
            experimentId = ExperimentId(id),
            protocolVersion = ProtocolVersion(version),
            domain = CognitiveDomain.PERCEPTION,
            titleFa = "آزمون نمونه",
            titleEn = "Sample task",
            language = "fa-IR",
            design = DesignSpec(
                practiceTrialCount = practice,
                readinessTrialCount = readiness,
                mainTrialCount = main,
                conditionCounts = conditions,
                maxConsecutiveSameCondition = 3,
            ),
            scoring = ScoringPolicy(
                version = ScoringVersion("1.0.0"),
                reactionTimeMinMs = 150.0,
                reactionTimeMaxMs = 3_000.0,
                minimumCorrectTrialsPerCondition = minCorrect,
                bootstrapResamples = 1_000,
                confidenceLevel = 0.95,
            ),
            dossier = ScientificDossier(
                construct = "سازه نمونه",
                operationalDefinition = "تعریف عملیاتی نمونه",
                theoreticalBasis = "پایه نظری نمونه",
                primaryReference = ScientificSource("Sample, A. (2000). A sample paper."),
                secondaryReferences = emptyList(),
                knownReliability = "نامشخص",
                knownValidity = "L0",
                limitations = listOf("نمونه"),
                targetPopulation = "بزرگسالان",
            ),
            protocolHash = ProtocolHash("0".repeat(64)),
        )
        return draft.copy(protocolHash = ProtocolHash(ProtocolHasher.hash(draft)))
    }
}
