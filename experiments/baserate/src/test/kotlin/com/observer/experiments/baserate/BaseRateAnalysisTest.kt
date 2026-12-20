package com.observer.experiments.baserate

import com.observer.core.model.ReasoningTrial
import com.observer.core.model.ResponseValidity
import com.observer.core.model.SessionId
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Scoring and data-quality tests for R01.
 *
 * The fixtures are built from the real generated main trials, so the analysis is exercised on
 * the same payloads the app stores.
 */
class BaseRateAnalysisTest {

    private val protocol = BaseRateProtocol.protocol
    private val mainTrials = BaseRateTrialGenerator()
        .generate(protocol, seed = 2026)
        .filter { it.block == TrialBlock.MAIN }

    private fun response(
        index: Int,
        trial: com.observer.core.model.TrialSpec,
        chosen: Int,
        reactionTimeMs: Double? = 5_000.0,
        validity: ResponseValidity = ResponseValidity.VALID,
        payload: String? = null,
    ): TrialResponse = TrialResponse(
        sessionId = SessionId("r01-test"),
        trialIndex = index,
        block = TrialBlock.MAIN,
        condition = trial.condition,
        stimulusWord = trial.stimulus.word,
        stimulusInk = "BLUE",
        correctAnswer = trial.correctAnswer,
        userAnswer = chosen.toString(),
        isCorrect = chosen.toString() == trial.correctAnswer,
        reactionTimeMs = reactionTimeMs,
        presentedAtNanos = 0L,
        respondedAtNanos = 5_000_000_000L,
        droppedFrames = 0,
        validity = validity,
        stimulusPayload = payload ?: trial.stimulus.reasoning!!.payload().encode(),
    )

    private fun correctResponses(): List<TrialResponse> = mainTrials.mapIndexed { index, trial ->
        response(index, trial, trial.correctAnswer.toInt())
    }

    @Test
    fun `a perfect session scores one and shows no dissociation`() {
        val metrics = BaseRateAnalysis.analyze(correctResponses(), protocol)
        assertEquals(12, metrics.presentedMain)
        assertEquals(1.0, metrics.accuracyOverall!!, 1e-9)
        assertEquals(12, metrics.accuracyOverallN)
        assertEquals(1.0, metrics.conflicting.accuracy!!, 1e-9)
        assertEquals(1.0, metrics.aligned.accuracy!!, 1e-9)
        assertEquals(0.0, metrics.integrationGap!!, 1e-9)
        assertEquals(0.0, metrics.neglectRate!!, 1e-9)
        assertEquals(6, metrics.neglectN)
        assertTrue(metrics.flags.ceilingAccuracy)
        assertFalse(metrics.flags.insufficientData)
        assertFalse(metrics.flags.lowAccuracy)
        assertEquals(0, metrics.exclusions.missingPayload)
        assertEquals(0, metrics.exclusions.inconsistentPayload)
        assertEquals(0, metrics.exclusions.invalid)
        assertEquals(0, metrics.exclusions.tooFast)
    }

    @Test
    fun `base-rate neglect is detected on the conflicting family only`() {
        val responses = mainTrials.mapIndexed { index, trial ->
            val reasoning = trial.stimulus.reasoning!!
            val answer = if (reasoning.family == BaseRateProtocol.CONFLICTING) {
                BaseRateMath.neglectPercent(reasoning.sensitivity)
            } else {
                reasoning.correctOption
            }
            response(index, trial, answer)
        }
        val metrics = BaseRateAnalysis.analyze(responses, protocol)
        assertEquals(0.0, metrics.conflicting.accuracy!!, 1e-9)
        assertEquals(1.0, metrics.aligned.accuracy!!, 1e-9)
        assertEquals(1.0, metrics.integrationGap!!, 1e-9)
        assertEquals(1.0, metrics.neglectRate!!, 1e-9)
        assertEquals(0.5, metrics.accuracyOverall!!, 1e-9)
        assertFalse("50% is above the chance floor", metrics.flags.lowAccuracy)
    }

    @Test
    fun `exactly chance accuracy is flagged as low`() {
        // 3 of 12 correct = 25%, the chance floor for four options. The dossier defines the flag
        // as "at or below 25%", so the boundary itself must be flagged.
        val responses = mainTrials.mapIndexed { index, trial ->
            val correct = trial.correctAnswer.toInt()
            val chosen = if (index < 3) correct else trial.stimulus.reasoning!!.options.first { it != correct }
            response(index, trial, chosen)
        }
        val metrics = BaseRateAnalysis.analyze(responses, protocol)
        assertEquals(0.25, metrics.accuracyOverall!!, 1e-9)
        assertTrue("25% is at the chance floor", metrics.flags.lowAccuracy)
    }

    @Test
    fun `always picking the smallest option scores zero`() {
        val responses = mainTrials.mapIndexed { index, trial ->
            response(index, trial, trial.stimulus.reasoning!!.options.min())
        }
        val metrics = BaseRateAnalysis.analyze(responses, protocol)
        assertEquals(0.0, metrics.accuracyOverall!!, 1e-9)
        assertTrue("a position strategy must be flagged as at/below chance", metrics.flags.lowAccuracy)
    }

    @Test
    fun `always picking the largest option reproduces the neglect dissociation`() {
        // Aligned items omit the sensitivity trap, so "trust the test" lands on the answer;
        // conflicting items punish it. This is the behavioural signature R01 is built to expose.
        val responses = mainTrials.mapIndexed { index, trial ->
            response(index, trial, trial.stimulus.reasoning!!.options.max())
        }
        val metrics = BaseRateAnalysis.analyze(responses, protocol)
        assertEquals(0.0, metrics.conflicting.accuracy!!, 1e-9)
        assertEquals(1.0, metrics.aligned.accuracy!!, 1e-9)
        assertEquals(1.0, metrics.integrationGap!!, 1e-9)
        assertEquals(0.5, metrics.accuracyOverall!!, 1e-9)
    }

    @Test
    fun `missing payload is excluded and flagged`() {
        val responses = correctResponses().mapIndexed { index, response ->
            if (index == 0) response.copy(stimulusPayload = "") else response
        }
        val metrics = BaseRateAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.missingPayload)
        assertEquals(11, metrics.accuracyOverallN)
        assertTrue(metrics.flags.missingPayload)
    }

    @Test
    fun `a payload whose arithmetic disagrees with its stored answer is inconsistent`() {
        val responses = correctResponses().mapIndexed { index, response ->
            if (index != 0) return@mapIndexed response
            // Decodable, but the false-positive rate no longer yields the stored correct option.
            val original = com.observer.core.model.ReasoningPayload.decode(response.stimulusPayload)!!
            response.copy(
                stimulusPayload = original.copy(falsePositiveRate = 0.40).encode(),
            )
        }
        val metrics = BaseRateAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertEquals(11, metrics.accuracyOverallN)
        assertTrue(metrics.flags.inconsistentPayload)
    }

    @Test
    fun `a condition that contradicts the payload is inconsistent`() {
        val responses = correctResponses().mapIndexed { index, response ->
            if (index != 0) return@mapIndexed response
            response.copy(condition = BaseRateProtocol.ALIGNED)
        }
        val metrics = BaseRateAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
    }

    @Test
    fun `invalid responses are excluded from accuracy`() {
        val responses = correctResponses().mapIndexed { index, response ->
            if (index == 0) response.copy(validity = ResponseValidity.INVALID) else response
        }
        val metrics = BaseRateAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.invalid)
        assertEquals(11, metrics.accuracyOverallN)
    }

    @Test
    fun `fast responses count for accuracy but not for reaction time`() {
        val responses = correctResponses().mapIndexed { index, response ->
            if (index == 0) response.copy(reactionTimeMs = 400.0) else response
        }
        val metrics = BaseRateAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.tooFast)
        assertEquals(12, metrics.accuracyOverallN)
        assertEquals(1.0, metrics.accuracyOverall!!, 1e-9)
        assertEquals(5_000.0, metrics.medianRtOverallMs!!, 1e-9)
        assertFalse(metrics.flags.fastGuessing)
    }

    @Test
    fun `an empty session is insufficient rather than zero`() {
        val metrics = BaseRateAnalysis.analyze(emptyList(), protocol)
        assertEquals(0, metrics.presentedMain)
        assertNull(metrics.accuracyOverall)
        assertNull(metrics.neglectRate)
        assertNull(metrics.integrationGap)
        assertTrue(metrics.flags.insufficientData)
        assertTrue(metrics.flags.incompleteSession)
    }

    @Test
    fun `an incomplete session is flagged and scored on what was presented`() {
        val metrics = BaseRateAnalysis.analyze(correctResponses().take(6), protocol)
        assertEquals(6, metrics.presentedMain)
        assertEquals(1.0, metrics.accuracyOverall!!, 1e-9)
        assertTrue(metrics.flags.incompleteSession)
    }

    @Test
    fun `a protocol hash mismatch is flagged`() {
        val metrics = BaseRateAnalysis.analyze(correctResponses(), protocol, "deadbeef")
        assertTrue(metrics.flags.protocolHashMismatch)
        val matching = BaseRateAnalysis.analyze(
            correctResponses(),
            protocol,
            protocol.protocolHash.value,
        )
        assertFalse(matching.flags.protocolHashMismatch)
    }

    @Test
    fun `a repeated answer pattern is flagged as response bias`() {
        val first = mainTrials.first().stimulus.reasoning!!.options.first()
        val responses = mainTrials.mapIndexed { index, trial -> response(index, trial, first) }
        val metrics = BaseRateAnalysis.analyze(responses, protocol)
        assertTrue(metrics.flags.responseBias)
    }

    @Test
    fun `the confidence interval brackets the point estimate`() {
        val metrics = BaseRateAnalysis.analyze(correctResponses(), protocol)
        val ci = metrics.accuracyCi!!
        assertTrue(ci.lower <= metrics.accuracyOverall!!)
        assertTrue(ci.upper >= metrics.accuracyOverall!!)
        assertEquals(6, metrics.conflicting.correct)
        assertEquals(6, metrics.aligned.correct)
    }

    @Test
    fun `no general-ability or signal-detection field is produced`() {
        val names = BaseRateMetrics::class.java.declaredFields.map { it.name.lowercase() }
        assertFalse(names.any { it.contains("iq") || it.contains("dprime") || it.contains("d_prime") })
        assertFalse(names.any { it.contains("composite") || it.contains("percentile") })
    }

    @Test
    fun `per-trial outcomes preserve the scenario and the chosen option`() {
        val metrics = BaseRateAnalysis.analyze(correctResponses(), protocol)
        assertEquals(12, metrics.outcomes.size)
        for (outcome in metrics.outcomes) {
            assertNotNull(BaseRateScenarios.byId(outcome.scenarioId))
            assertTrue(outcome.correctPercent in 0..100)
            assertNotNull(outcome.chosenPercent)
            assertTrue(outcome.isCorrect == true)
            assertNull(outcome.exclusion)
        }
    }
}
