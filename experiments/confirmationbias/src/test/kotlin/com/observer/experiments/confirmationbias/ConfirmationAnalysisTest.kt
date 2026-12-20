package com.observer.experiments.confirmationbias

import com.observer.core.model.ConfirmationEvidenceOption
import com.observer.core.model.ConfirmationTrial
import com.observer.core.model.ResponseValidity
import com.observer.core.model.SessionId
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import com.observer.core.model.TrialSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Selection, evaluation, confidence-revision and exclusion semantics for R03. */
class ConfirmationAnalysisTest {

    private val protocol = ConfirmationBiasProtocol.protocol
    private val generator = ConfirmationTrialGenerator()
    private val mainTrials = generator.generate(protocol, seed = 2026).filter { it.block == TrialBlock.MAIN }

    private fun response(
        trial: TrialSpec,
        answer: String,
        rt: Double? = 1_500.0,
        validity: ResponseValidity = ResponseValidity.VALID,
        payload: String? = null,
    ): TrialResponse = TrialResponse(
        sessionId = SessionId("r03-test"),
        trialIndex = trial.index,
        block = trial.block,
        condition = trial.condition,
        stimulusWord = trial.stimulus.word,
        stimulusInk = trial.stimulus.ink.name,
        correctAnswer = trial.correctAnswer,
        userAnswer = answer,
        isCorrect = false,
        reactionTimeMs = rt,
        presentedAtNanos = 0L,
        respondedAtNanos = 0L,
        droppedFrames = 0,
        validity = validity,
        invalidityReason = if (validity == ResponseValidity.VALID) null else "test-invalid",
        stimulusPayload = payload ?: trial.stimulus.confirmation!!.payload().encode(),
    )

    private fun session(
        initial: Int = 50,
        final: Int = 60,
        first: String = "o1",
        second: String = "o2",
        ratings: Pair<Int, Int> = 3 to 3,
        rt: Double? = 1_500.0,
    ): List<TrialResponse> = mainTrials.map { trial ->
        val confirmation = trial.stimulus.confirmation!!
        val answer = when (confirmation.phase) {
            ConfirmationTrial.PHASE_INITIAL -> initial.toString()
            ConfirmationTrial.PHASE_SELECT -> if (confirmation.round == 1) first else second
            ConfirmationTrial.PHASE_EVAL -> (if (confirmation.round == 1) ratings.first else ratings.second).toString()
            else -> final.toString()
        }
        response(trial, answer, rt)
    }

    private fun selectTrial(scenarioId: String, round: Int): TrialSpec =
        mainTrials.first {
            it.stimulus.word == scenarioId &&
                it.stimulus.confirmation!!.phase == ConfirmationTrial.PHASE_SELECT &&
                it.stimulus.confirmation!!.round == round
        }

    /** Replaces one response in a session by trial index and returns the new list. */
    private fun replaceAnswer(
        responses: List<TrialResponse>,
        trial: TrialSpec,
        answer: String,
    ): MutableList<TrialResponse> {
        val copy = responses.toMutableList()
        val index = copy.indexOfFirst { it.trialIndex == trial.index }
        copy[index] = copy[index].copy(userAnswer = answer)
        return copy
    }

    @Test
    fun `a confirming session reports complete selection, evaluation and revision metrics`() {
        val metrics = ConfirmationAnalysis.analyze(session(initial = 50, final = 70, first = "o1", second = "o4", ratings = 5 to 4))

        assertEquals(24, metrics.presentedMain)
        assertEquals(4, metrics.scenariosPresented)
        assertEquals(4, metrics.analysedScenarios)
        assertEquals(4, metrics.completeScenarios)
        assertEquals(0, metrics.incompleteScenarios)
        assertEquals(8, metrics.confirmingSelected)
        assertEquals(0, metrics.disconfirmingSelected)
        assertEquals(8, metrics.confirmingAvailable)
        assertEquals(8, metrics.disconfirmingAvailable)
        assertEquals(1.0, metrics.confirmingSelectionRate!!, 1e-9)
        assertEquals(0.0, metrics.disconfirmingSelectionRate!!, 1e-9)
        assertEquals(1.0, metrics.selectionRateDifference!!, 1e-9)
        assertEquals(1.0, metrics.confirmationShare!!, 1e-9)
        assertEquals(4, metrics.firstSelectionConfirming)
        assertEquals(4, metrics.firstSelectionN)
        assertEquals(mapOf("CC" to 4), metrics.orderPatterns)
        assertEquals(50.0, metrics.initialConfidenceMean!!, 1e-9)
        assertEquals(70.0, metrics.finalConfidenceMean!!, 1e-9)
        assertEquals(20.0, metrics.meanConfidenceChange!!, 1e-9)
        assertEquals(4, metrics.confidenceN)
        assertEquals(4, metrics.revisionUp)
        assertEquals(0, metrics.revisionDown)
        assertEquals(0, metrics.revisionUnchanged)
        assertEquals(20.0, metrics.meanChangeConfirmingOnly!!, 1e-9)
        assertEquals(4, metrics.confirmingOnlyN)
        assertEquals(0, metrics.disconfirmingOnlyN)
        assertEquals(0, metrics.mixedN)
        assertEquals(4, metrics.revisionDirectionN)
        assertEquals(4, metrics.revisionDirectionConsistent)
        assertEquals(0, metrics.exclusions.total)
        assertEquals(0, metrics.exclusions.tooFast)
        assertFalse(metrics.flags.insufficientData)
        assertFalse(metrics.flags.incompleteSession)
        assertFalse(metrics.flags.fixedConfidence)
        assertFalse(metrics.flags.fastGuessing)
        assertFalse(metrics.flags.protocolHashMismatch)
    }

    @Test
    fun `a confirming scenario keeps order, strength and evaluation per selection`() {
        val metrics = ConfirmationAnalysis.analyze(session(initial = 50, final = 70, first = "o1", second = "o4", ratings = 5 to 4))
        val scenario = metrics.scenarios.first()
        assertEquals(50, scenario.initialConfidence)
        assertEquals(70, scenario.finalConfidence)
        assertEquals(20, scenario.confidenceChange)
        assertEquals(3, scenario.netEvidenceStrength)
        assertEquals("UP", scenario.revisionDirection)
        assertEquals(true, scenario.directionConsistent)
        assertEquals(2, scenario.confirmingSelected)
        assertEquals(0, scenario.disconfirmingSelected)
        assertEquals(2, scenario.confirmingAvailable)
        assertEquals(2, scenario.disconfirmingAvailable)
        assertEquals(1.0, scenario.confirmingSelectionRate!!, 1e-9)
        assertEquals(0.0, scenario.disconfirmingSelectionRate!!, 1e-9)
        assertEquals(1.0, scenario.selectionRateDifference!!, 1e-9)
        assertEquals(ConfirmationEvidenceOption.DIRECTION_CONFIRMING, scenario.firstSelectionDirection)
        assertEquals("CC", scenario.orderPattern)
        assertTrue(scenario.complete)
        assertNull(scenario.exclusion)
        assertEquals(listOf(1, 2), scenario.selections.map { it.order })
        assertEquals(listOf("o1", "o4"), scenario.selections.map { it.optionId })
        assertEquals(
            listOf(
                ConfirmationEvidenceOption.STRENGTH_STRONG,
                ConfirmationEvidenceOption.STRENGTH_WEAK,
            ),
            scenario.selections.map { it.strength },
        )
        assertEquals(listOf(5, 4), scenario.selections.map { it.evaluation })
        assertEquals(1_500.0, scenario.selections.first().selectionRtMs!!, 1e-9)
    }

    @Test
    fun `a mixed selection has a zero rate difference and no net evidence consistency`() {
        val metrics = ConfirmationAnalysis.analyze(session(initial = 50, final = 55, first = "o1", second = "o3", ratings = 4 to 2))
        assertEquals(4, metrics.confirmingSelected)
        assertEquals(4, metrics.disconfirmingSelected)
        assertEquals(0.5, metrics.confirmingSelectionRate!!, 1e-9)
        assertEquals(0.5, metrics.disconfirmingSelectionRate!!, 1e-9)
        assertEquals(0.0, metrics.selectionRateDifference!!, 1e-9)
        assertEquals(0.5, metrics.confirmationShare!!, 1e-9)
        assertEquals(4, metrics.firstSelectionConfirming)
        assertEquals(mapOf("CD" to 4), metrics.orderPatterns)
        assertEquals(4, metrics.mixedN)
        assertEquals(5.0, metrics.meanChangeMixed!!, 1e-9)
        assertEquals(0, metrics.revisionDirectionN)
        assertEquals(0, metrics.revisionDirectionConsistent)
        for (scenario in metrics.scenarios) {
            assertEquals(0, scenario.netEvidenceStrength)
            assertNull(scenario.directionConsistent)
            assertEquals("CD", scenario.orderPattern)
            assertEquals(1, scenario.confirmingSelected)
            assertEquals(1, scenario.disconfirmingSelected)
            assertEquals(0.0, scenario.selectionRateDifference!!, 1e-9)
        }
    }

    @Test
    fun `a disconfirming session reports a negative rate difference and a downward revision`() {
        val metrics = ConfirmationAnalysis.analyze(session(initial = 60, final = 40, first = "o2", second = "o3", ratings = 2 to 1))
        assertEquals(0, metrics.confirmingSelected)
        assertEquals(8, metrics.disconfirmingSelected)
        assertEquals(0.0, metrics.confirmingSelectionRate!!, 1e-9)
        assertEquals(1.0, metrics.disconfirmingSelectionRate!!, 1e-9)
        assertEquals(-1.0, metrics.selectionRateDifference!!, 1e-9)
        assertEquals(0.0, metrics.confirmationShare!!, 1e-9)
        assertEquals(0, metrics.firstSelectionConfirming)
        assertEquals(mapOf("DD" to 4), metrics.orderPatterns)
        assertEquals(4, metrics.revisionDown)
        assertEquals(-20.0, metrics.meanChangeDisconfirmingOnly!!, 1e-9)
        assertEquals(4, metrics.disconfirmingOnlyN)
        assertEquals(4, metrics.revisionDirectionConsistent)
        assertEquals(4, metrics.revisionDirectionN)
        for (scenario in metrics.scenarios) {
            assertEquals(-3, scenario.netEvidenceStrength)
            assertEquals("DOWN", scenario.revisionDirection)
            assertEquals(true, scenario.directionConsistent)
        }
    }

    @Test
    fun `evaluation overall compares confirming with disconfirming ratings`() {
        val metrics = ConfirmationAnalysis.analyze(session(first = "o1", second = "o3", ratings = 4 to 2))
        val overall = metrics.evaluation.overall
        assertEquals(4, overall.confirmingN)
        assertEquals(4.0, overall.confirmingMean!!, 1e-9)
        assertEquals(4, overall.disconfirmingN)
        assertEquals(2.0, overall.disconfirmingMean!!, 1e-9)
        assertEquals(2.0, overall.difference!!, 1e-9)

        val strong = metrics.evaluation.strong
        assertEquals(4, strong.confirmingN)
        assertEquals(4.0, strong.confirmingMean!!, 1e-9)
        assertEquals(4, strong.disconfirmingN)
        assertEquals(2.0, strong.disconfirmingMean!!, 1e-9)
        assertEquals(2.0, strong.difference!!, 1e-9)
        assertEquals(0, metrics.evaluation.weak.confirmingN)
        assertNull(metrics.evaluation.weak.difference)
        assertEquals(2.0, metrics.evaluation.strengthAdjustedDifference!!, 1e-9)
        assertEquals(8, metrics.evaluation.strengthAdjustedN)
    }

    @Test
    fun `ratings of different strength are never adjusted against each other`() {
        // o1 is confirming-strong, o2 is disconfirming-weak: no equal-strength pair exists.
        val metrics = ConfirmationAnalysis.analyze(session(first = "o1", second = "o2", ratings = 5 to 3))
        assertEquals(2.0, metrics.evaluation.overall.difference!!, 1e-9)
        assertEquals(4, metrics.evaluation.strong.confirmingN)
        assertNull(metrics.evaluation.strong.disconfirmingMean)
        assertNull(metrics.evaluation.strong.difference)
        assertEquals(4, metrics.evaluation.weak.disconfirmingN)
        assertNull(metrics.evaluation.weak.confirmingMean)
        assertNull(metrics.evaluation.weak.difference)
        assertNull(metrics.evaluation.strengthAdjustedDifference)
        assertEquals(0, metrics.evaluation.strengthAdjustedN)
    }

    @Test
    fun `a missing payload excludes its scenario and raises the flag`() {
        val responses = session().toMutableList()
        val target = mainTrials.first()
        val index = responses.indexOfFirst { it.trialIndex == target.index }
        responses[index] = responses[index].copy(stimulusPayload = "")
        val metrics = ConfirmationAnalysis.analyze(responses)

        assertEquals(1, metrics.exclusions.missingPayload)
        assertEquals(0, metrics.exclusions.inconsistentPayload)
        assertTrue(metrics.flags.missingPayload)
        assertEquals(24, metrics.presentedMain)
        assertEquals(4, metrics.scenariosPresented)
        assertEquals(3, metrics.analysedScenarios)
        // The default session selects o1 (confirming) and o2 (disconfirming) in every scenario.
        // The excluded scenario contributes nothing, so only the three analysed scenarios count.
        assertEquals(3, metrics.confirmingSelected)
        assertEquals(3, metrics.disconfirmingSelected)
        assertEquals(3, metrics.evaluation.overall.confirmingN)
        assertEquals(3, metrics.evaluation.overall.disconfirmingN)
        val excluded = metrics.scenarios.first { it.scenarioId == target.stimulus.word }
        assertEquals("missingPayload", excluded.exclusion)
        assertFalse(excluded.complete)
        assertTrue(excluded.selections.isEmpty())
        assertEquals(0, excluded.confirmingSelected)
        assertEquals(0, excluded.disconfirmingSelected)
        assertEquals(3, metrics.scenarios.count { it.exclusion == null })
    }

    @Test
    fun `a payload that contradicts the trial condition or catalogue is inconsistent`() {
        val responses = session().toMutableList()
        val target = mainTrials.first { it.stimulus.confirmation!!.phase == ConfirmationTrial.PHASE_SELECT }
        val index = responses.indexOfFirst { it.trialIndex == target.index }
        val tampered = target.stimulus.confirmation!!.payload().encode()
            .replace("|phase=SELECT", "|phase=EVAL")
        responses[index] = responses[index].copy(stimulusPayload = tampered)
        val metrics = ConfirmationAnalysis.analyze(responses)

        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertTrue(metrics.flags.inconsistentPayload)
        assertEquals(3, metrics.analysedScenarios)
        assertEquals(
            "inconsistentPayload",
            metrics.scenarios.first { it.scenarioId == target.stimulus.word }.exclusion,
        )
    }

    @Test
    fun `a tampered option list is inconsistent even when the payload decodes`() {
        val target = mainTrials.first()
        val payload = com.observer.core.model.ConfirmationPayload.decode(
            target.stimulus.confirmation!!.payload().encode(),
        )!!
        // Swap the two confirming strengths so the record stays balanced and decodable but no
        // longer matches the authored option order of the catalogue.
        val swapped = payload.copy(
            options = payload.options.mapIndexed { i, option ->
                when (i) {
                    0 -> option.copy(strength = ConfirmationEvidenceOption.STRENGTH_WEAK)
                    3 -> option.copy(strength = ConfirmationEvidenceOption.STRENGTH_STRONG)
                    else -> option
                }
            },
        )
        val tampered = swapped.encode()
        val responses = session().toMutableList()
        val index = responses.indexOfFirst { it.trialIndex == target.index }
        responses[index] = responses[index].copy(stimulusPayload = tampered)
        val metrics = ConfirmationAnalysis.analyze(responses)

        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertEquals(3, metrics.analysedScenarios)
    }

    @Test
    fun `an invalid response is excluded and counted`() {
        val responses = session().toMutableList()
        val target = mainTrials.first { it.stimulus.confirmation!!.phase == ConfirmationTrial.PHASE_FINAL }
        val index = responses.indexOfFirst { it.trialIndex == target.index }
        responses[index] = responses[index].copy(validity = ResponseValidity.INVALID, reactionTimeMs = null)
        val metrics = ConfirmationAnalysis.analyze(responses)

        assertEquals(1, metrics.exclusions.invalidResponse)
        assertTrue(metrics.flags.invalidResponse)
        assertEquals(3, metrics.analysedScenarios)
        assertEquals(
            "invalidResponse",
            metrics.scenarios.first { it.scenarioId == target.stimulus.word }.exclusion,
        )
    }

    @Test
    fun `out of range confidence and evaluation answers are invalid`() {
        val confidence = session().toMutableList()
        val initial = mainTrials.first { it.stimulus.confirmation!!.phase == ConfirmationTrial.PHASE_INITIAL }
        val initialIndex = confidence.indexOfFirst { it.trialIndex == initial.index }
        confidence[initialIndex] = confidence[initialIndex].copy(userAnswer = "150")
        val confidenceMetrics = ConfirmationAnalysis.analyze(confidence)
        assertEquals(1, confidenceMetrics.exclusions.invalidResponse)
        assertEquals(3, confidenceMetrics.analysedScenarios)

        val ratings = session().toMutableList()
        val eval = mainTrials.first { it.stimulus.confirmation!!.phase == ConfirmationTrial.PHASE_EVAL }
        val evalIndex = ratings.indexOfFirst { it.trialIndex == eval.index }
        ratings[evalIndex] = ratings[evalIndex].copy(userAnswer = "6")
        val ratingMetrics = ConfirmationAnalysis.analyze(ratings)
        assertEquals(1, ratingMetrics.exclusions.invalidResponse)
        assertEquals(3, ratingMetrics.analysedScenarios)
    }

    @Test
    fun `selecting the same option twice is an invalid sequence`() {
        // One scenario repeats its first option on round 2; the other three stay valid. The
        // defect is a scenario-level property, so only that scenario is excluded and counted.
        val scenarioId = mainTrials.first().stimulus.word
        val responses = replaceAnswer(session(first = "o1", second = "o2"), selectTrial(scenarioId, 2), "o1")
        val metrics = ConfirmationAnalysis.analyze(responses)

        assertEquals(1, metrics.exclusions.invalidSelectionSequence)
        assertTrue(metrics.flags.invalidSelectionSequence)
        assertEquals(0, metrics.exclusions.invalidResponse)
        assertEquals(3, metrics.analysedScenarios)
        val excluded = metrics.scenarios.first { it.scenarioId == scenarioId }
        assertEquals("invalidSelectionSequence", excluded.exclusion)
        assertFalse(excluded.complete)
        assertTrue(excluded.selections.isEmpty())
        // Three intact scenarios remain: one confirming and one disconfirming selection each.
        assertEquals(3, metrics.confirmingSelected)
        assertEquals(3, metrics.disconfirmingSelected)
        assertEquals(3, metrics.evaluation.overall.confirmingN)
        assertEquals(3, metrics.evaluation.overall.disconfirmingN)
        assertEquals(3, metrics.revisionDirectionN)
    }

    @Test
    fun `selecting an option that was never offered is an invalid sequence`() {
        val scenarioId = mainTrials.first().stimulus.word
        val responses = replaceAnswer(session(first = "o1", second = "o2"), selectTrial(scenarioId, 1), "zz")
        val metrics = ConfirmationAnalysis.analyze(responses)

        assertEquals(1, metrics.exclusions.invalidSelectionSequence)
        assertEquals(0, metrics.exclusions.invalidResponse)
        assertEquals(3, metrics.analysedScenarios)
        assertEquals(
            "invalidSelectionSequence",
            metrics.scenarios.first { it.scenarioId == scenarioId }.exclusion,
        )
        // The intact scenarios keep their original selection counts.
        assertEquals(3, metrics.confirmingSelected)
        assertEquals(3, metrics.disconfirmingSelected)
    }

    @Test
    fun `an incomplete scenario is not an exclusion error`() {
        val responses = session().filterNot { it.trialIndex == mainTrials[5].index }
        val metrics = ConfirmationAnalysis.analyze(responses)
        assertEquals(0, metrics.exclusions.total)
        assertEquals(1, metrics.incompleteScenarios)
        assertEquals(3, metrics.analysedScenarios)
        assertTrue(metrics.flags.incompleteSession)
        assertFalse(metrics.flags.missingPayload)
        assertEquals(1, metrics.scenarios.count { it.exclusion == "incompleteScenario" })
    }

    @Test
    fun `a fixed confidence across scenarios is flagged but still reported`() {
        val metrics = ConfirmationAnalysis.analyze(session(initial = 60, final = 60))
        assertTrue(metrics.flags.fixedConfidence)
        assertEquals(4, metrics.revisionUnchanged)
        assertEquals(0.0, metrics.meanConfidenceChange!!, 1e-9)
        assertEquals(4, metrics.analysedScenarios)
    }

    @Test
    fun `fast responses are counted and stay in the descriptive metrics`() {
        // Fast responses are not excluded from the descriptive metrics: all four scenarios and
        // their confidence change (50 -> 60 by default) remain analysable.
        val metrics = ConfirmationAnalysis.analyze(session(rt = 500.0))
        assertEquals(24, metrics.exclusions.tooFast)
        assertTrue(metrics.flags.fastGuessing)
        assertEquals(4, metrics.analysedScenarios)
        assertEquals(4, metrics.confirmingSelected)
        assertEquals(4, metrics.disconfirmingSelected)
        assertEquals(10.0, metrics.meanConfidenceChange!!, 1e-9)
        assertEquals(0, metrics.exclusions.total)
    }

    @Test
    fun `practice-only responses produce insufficient data and no metrics`() {
        val practiceTrials = generator.generate(protocol, seed = 2026)
            .filter { it.block == TrialBlock.PRACTICE }
        val responses = practiceTrials.map { trial ->
            val confirmation = trial.stimulus.confirmation!!
            val answer = when (confirmation.phase) {
                ConfirmationTrial.PHASE_INITIAL, ConfirmationTrial.PHASE_FINAL -> "50"
                ConfirmationTrial.PHASE_SELECT -> if (confirmation.round == 1) "o1" else "o2"
                else -> "3"
            }
            response(trial, answer)
        }
        val metrics = ConfirmationAnalysis.analyze(responses)
        assertEquals(0, metrics.presentedMain)
        assertEquals(6, metrics.practicePresented)
        assertEquals(0, metrics.scenariosPresented)
        assertEquals(0, metrics.analysedScenarios)
        assertTrue(metrics.flags.insufficientData)
        assertTrue(metrics.flags.incompleteSession)
        assertFalse(metrics.flags.fixedConfidence)
        assertNull(metrics.selectionRateDifference)
        assertNull(metrics.evaluation.overall.confirmingMean)
    }

    @Test
    fun `fast responses in a scenario excluded for sequence stay in the too-fast count`() {
        // tooFast is counted at response level before scenario assembly: the excluded scenario's
        // six fast responses still increment it, while its selections are removed from metrics.
        val scenarioId = mainTrials.first().stimulus.word
        val responses = replaceAnswer(
            session(first = "o1", second = "o2", rt = 500.0),
            selectTrial(scenarioId, 2),
            "o1",
        )
        val metrics = ConfirmationAnalysis.analyze(responses)
        assertEquals(1, metrics.exclusions.invalidSelectionSequence)
        assertEquals(24, metrics.exclusions.tooFast)
        assertEquals(3, metrics.analysedScenarios)
        assertEquals(3, metrics.confirmingSelected)
        assertEquals(3, metrics.disconfirmingSelected)
    }

    @Test
    fun `empty input is explicit rather than a fabricated score`() {
        val metrics = ConfirmationAnalysis.analyze(emptyList())
        assertEquals(0, metrics.presentedMain)
        assertEquals(0, metrics.analysedScenarios)
        assertTrue(metrics.flags.insufficientData)
        assertNull(metrics.confirmingSelectionRate)
        assertNull(metrics.selectionRateDifference)
        assertNull(metrics.meanConfidenceChange)
        assertNull(metrics.evaluation.overall.confirmingMean)
        assertNull(metrics.evaluation.strengthAdjustedDifference)
        assertTrue(metrics.scenarios.isEmpty())
    }

    @Test
    fun `too few main responses raise the incomplete-session flag`() {
        val metrics = ConfirmationAnalysis.analyze(session().take(6))
        assertEquals(6, metrics.presentedMain)
        assertTrue(metrics.flags.incompleteSession)
        assertEquals(1, metrics.analysedScenarios)
        assertEquals(0, metrics.exclusions.total)
    }

    @Test
    fun `a protocol hash mismatch is flagged`() {
        val metrics = ConfirmationAnalysis.analyze(
            session(),
            protocol,
            sessionProtocolHash = "0".repeat(64),
        )
        assertTrue(metrics.flags.protocolHashMismatch)
        val matching = ConfirmationAnalysis.analyze(
            session(),
            protocol,
            sessionProtocolHash = protocol.protocolHash.value,
        )
        assertFalse(matching.flags.protocolHashMismatch)
    }

    @Test
    fun `scenarios are reported in a stable order with their availability`() {
        val metrics = ConfirmationAnalysis.analyze(session())
        assertEquals(metrics.scenarios.map { it.scenarioId }.sorted(), metrics.scenarios.map { it.scenarioId })
        assertTrue(metrics.scenarios.all { it.confirmingAvailable == 2 && it.disconfirmingAvailable == 2 })
        assertTrue(metrics.scenarios.all { it.selections.size == 2 })
    }
}
