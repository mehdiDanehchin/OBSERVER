package com.observer.experiments.confirmationbias

import com.observer.core.model.CognitiveDomain
import com.observer.core.model.ConfirmationTrial
import com.observer.core.protocol.ProtocolHasher
import com.observer.core.protocol.ProtocolValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Conformance between `docs/protocols/R03_CONFIRMATION_BIAS.md` and the hashed protocol object.
 * Every value documented in the protocol dossier is asserted here, so a silent design edit that
 * changes behaviour without updating the document fails this test.
 */
class ConfirmationProtocolTest {

    private val protocol = ConfirmationBiasProtocol.protocol

    @Test
    fun `protocol identity and block design match the documented values`() {
        assertEquals("R03", protocol.experimentId.value)
        assertEquals("1.0.0", protocol.protocolVersion.value)
        assertEquals("1.0.0", protocol.scoring.version.value)
        assertEquals(CognitiveDomain.REASONING, protocol.domain)
        assertEquals(1, protocol.schemaVersion)
        assertEquals("آزمون سوگیری تأییدی", protocol.titleFa)
        assertEquals("Confirmation Bias Task", protocol.titleEn)

        assertEquals(6, protocol.design.practiceTrialCount)
        assertEquals(6, protocol.design.readinessTrialCount)
        assertEquals(24, protocol.design.mainTrialCount)
        assertEquals(36, protocol.totalTrials)
        assertEquals(
            mapOf(
                ConfirmationTrial.PHASE_INITIAL to 4,
                ConfirmationTrial.PHASE_SELECT to 8,
                ConfirmationTrial.PHASE_EVAL to 8,
                ConfirmationTrial.PHASE_FINAL to 4,
            ),
            protocol.design.conditionCounts,
        )
        assertEquals(24, protocol.design.conditionCounts.values.sum())
        assertEquals(2, protocol.design.maxConsecutiveSameCondition)
    }

    @Test
    fun `the eleven design parameters carry the documented values`() {
        val expected = mapOf(
            "scenarioCatalogVersion" to "1",
            "selectionAlgorithm" to "sha256-order-v1",
            "mainScenarioCount" to "4",
            "selectionBudget" to "2",
            "optionsPerScenario" to "4",
            "evidenceBalance" to "two-confirming-two-disconfirming-v1",
            "strengthBalance" to "one-strong-one-weak-per-direction-v1",
            "phaseOrder" to "initial-then-select-eval-per-round-then-final-v1",
            "confidenceFormat" to "confidence-percent-slider-v1",
            "evaluationFormat" to "diagnostic-rating-1-to-5-v1",
            "minResponseMs" to "1000",
        )
        assertEquals(expected, protocol.design.parameters)
    }

    @Test
    fun `scoring policy matches the documented values`() {
        assertEquals(1_000.0, protocol.scoring.reactionTimeMinMs, 0.0)
        assertEquals(Double.MAX_VALUE, protocol.scoring.reactionTimeMaxMs, 0.0)
        assertEquals(1, protocol.scoring.minimumCorrectTrialsPerCondition)
        assertEquals(0, protocol.scoring.bootstrapResamples)
        assertEquals(0.95, protocol.scoring.confidenceLevel, 0.0)
        assertEquals(2, protocol.scoring.minimumValidPerCell)
        assertEquals(1.0, ConfirmationBiasProtocol.CONFIDENCE_MAX.toDouble() / 100, 0.0)
        assertEquals(0, ConfirmationBiasProtocol.CONFIDENCE_MIN)
        assertEquals(1, ConfirmationBiasProtocol.EVAL_MIN)
        assertEquals(5, ConfirmationBiasProtocol.EVAL_MAX)
    }

    @Test
    fun `declared hash matches the canonical protocol and the validator is clean`() {
        assertTrue(ProtocolHasher.matchesDeclaredHash(protocol))
        assertEquals(ProtocolHasher.hash(protocol), protocol.protocolHash.value)
        assertTrue(protocol.protocolHash.value.matches(Regex("^[0-9a-f]{64}$")))
        val issues = ProtocolValidator.validate(protocol)
        assertTrue("validator issues: $issues", issues.isEmpty())
    }

    @Test
    fun `dossier is complete and names its construct, definition and references`() {
        val dossier = protocol.dossier
        assertTrue(dossier.construct.isNotBlank())
        assertTrue(dossier.operationalDefinition.isNotBlank())
        assertTrue(dossier.theoreticalBasis.isNotBlank())
        assertTrue(dossier.primaryReference.citation.isNotBlank())
        assertTrue(dossier.secondaryReferences.isNotEmpty())
        assertTrue(dossier.knownReliability.isNotBlank())
        assertTrue(dossier.knownValidity.isNotBlank())
        assertTrue(dossier.limitations.isNotEmpty())
        assertTrue(dossier.targetPopulation.isNotBlank())
        assertFalse(dossier.primaryReference.citation.contains("http"))
    }
}
