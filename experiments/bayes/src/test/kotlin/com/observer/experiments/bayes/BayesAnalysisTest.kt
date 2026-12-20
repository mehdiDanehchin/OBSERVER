package com.observer.experiments.bayes

import com.observer.core.model.BayesPayload
import com.observer.core.model.ResponseValidity
import com.observer.core.model.SessionId
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import com.observer.core.model.TrialSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Scoring, exclusions and data-quality behaviour for R02. */
class BayesAnalysisTest {

    private val protocol = BayesProtocol.protocol
    private val mainTrials = BayesTrialGenerator()
        .generate(protocol, seed = 2026)
        .filter { it.block == TrialBlock.MAIN }

    private fun response(
        index: Int,
        trial: TrialSpec,
        chosen: Int,
        reactionTimeMs: Double? = 5_000.0,
        validity: ResponseValidity = ResponseValidity.VALID,
        payload: String? = null,
        condition: String = trial.condition,
    ): TrialResponse = TrialResponse(
        sessionId = SessionId("r02-test"),
        trialIndex = index,
        block = TrialBlock.MAIN,
        condition = condition,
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
        stimulusPayload = payload ?: trial.stimulus.bayes!!.payload().encode(),
    )

    private fun perfect(): List<TrialResponse> = mainTrials.mapIndexed { index, trial ->
        response(index, trial, trial.correctAnswer.toInt())
    }

    @Test
    fun `a perfect session has zero error and perfect directional updating`() {
        val metrics = BayesAnalysis.analyze(perfect(), protocol, protocol.protocolHash.value)
        assertEquals(12, metrics.presentedMain)
        assertEquals(6, metrics.scenariosPresented)
        assertEquals(12, metrics.estimateN)
        assertEquals(0.0, metrics.meanAbsoluteError!!, 1e-9)
        assertEquals(0.0, metrics.finalPosteriorError!!, 1e-9)
        assertEquals(6, metrics.finalN)
        assertEquals(1.0, metrics.directionalAccuracy!!, 1e-9)
        assertEquals(6, metrics.directionN)
        assertFalse(metrics.flags.insufficientData)
        assertFalse(metrics.flags.fixedEstimate)
        assertEquals(0, metrics.exclusions.total)
    }

    @Test
    fun `a constant prior estimate is flagged and never counts as directional updating`() {
        val responses = mainTrials.mapIndexed { index, trial ->
            response(index, trial, BayesMath.percent(trial.stimulus.bayes!!.prior))
        }
        val metrics = BayesAnalysis.analyze(responses, protocol)
        assertEquals(12, metrics.estimateN)
        assertTrue(metrics.flags.fixedEstimate)
        assertEquals(0.0, metrics.directionalAccuracy!!, 1e-9)
        assertEquals(6, metrics.directionN)
        assertTrue(metrics.meanAbsoluteError!! > 0.0)
    }

    @Test
    fun `absolute error and its mean are exact`() {
        val responses = mainTrials.mapIndexed { index, trial ->
            response(index, trial, trial.correctAnswer.toInt() + 10)
        }
        val metrics = BayesAnalysis.analyze(responses, protocol)
        assertEquals(10.0, metrics.meanAbsoluteError!!, 1e-9)
        assertEquals(10.0, metrics.finalPosteriorError!!, 1e-9)
        assertTrue(metrics.outcomes.all { it.absoluteError == 10 })
    }

    @Test
    fun `final posterior error uses only complete scenarios`() {
        val truncated = perfect().take(9) // four complete scenarios plus one lone step
        val metrics = BayesAnalysis.analyze(truncated, protocol)
        assertEquals(4, metrics.finalN)
        assertEquals(0.0, metrics.finalPosteriorError!!, 1e-9)
        assertTrue(metrics.flags.incompleteSession)
    }

    @Test
    fun `initial prior deviation measures movement away from the presented prior`() {
        val responses = mainTrials.mapIndexed { index, trial ->
            val bayes = trial.stimulus.bayes!!
            val chosen = if (bayes.stepIndex == 1) BayesMath.percent(bayes.prior) else trial.correctAnswer.toInt()
            response(index, trial, chosen)
        }
        val metrics = BayesAnalysis.analyze(responses, protocol)
        assertEquals(0.0, metrics.initialPriorDeviation!!, 1e-9)
        assertEquals(6, metrics.initialN)
    }

    @Test
    fun `a missing payload is excluded and flagged`() {
        val responses = perfect().mapIndexed { index, response ->
            if (index == 0) response.copy(stimulusPayload = "") else response
        }
        val metrics = BayesAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.missingPayload)
        assertEquals(11, metrics.estimateN)
        assertTrue(metrics.flags.missingPayload)
    }

    @Test
    fun `a tampered posterior is inconsistent and excluded`() {
        val responses = perfect().mapIndexed { index, response ->
            if (index != 0) return@mapIndexed response
            val payload = BayesPayload.decode(response.stimulusPayload)!!
            response.copy(stimulusPayload = payload.copy(normativeProbability = 0.99).encode())
        }
        val metrics = BayesAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertEquals(11, metrics.estimateN)
        assertTrue(metrics.flags.inconsistentPayload)
    }

    @Test
    fun `evidence that disagrees with the shipped catalogue is inconsistent`() {
        val responses = perfect().mapIndexed { index, response ->
            if (index != 0) return@mapIndexed response
            val payload = BayesPayload.decode(response.stimulusPayload)!!
            val changed = payload.evidence.mapIndexed { itemIndex, item ->
                if (itemIndex == 0) item.copy(givenHypothesis = 0.91) else item
            }
            val recomputed = BayesMath.posterior(payload.prior, changed)
            response.copy(
                stimulusPayload = payload.copy(
                    evidence = changed,
                    normativeProbability = recomputed,
                ).encode(),
            )
        }
        val metrics = BayesAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
    }

    @Test
    fun `a condition that contradicts the payload is inconsistent`() {
        val responses = perfect().mapIndexed { index, response ->
            if (index != 0) return@mapIndexed response
            response.copy(condition = BayesProtocol.MIXED)
        }
        val metrics = BayesAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
    }

    @Test
    fun `invalid responses are excluded from estimation error`() {
        val responses = perfect().mapIndexed { index, response ->
            if (index == 0) response.copy(validity = ResponseValidity.INVALID) else response
        }
        val metrics = BayesAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.invalidResponse)
        assertEquals(11, metrics.estimateN)
        assertTrue(metrics.flags.invalidResponse)
    }

    @Test
    fun `a non-numeric or out-of-range estimate is invalid`() {
        val nonNumeric = perfect().mapIndexed { index, response ->
            if (index == 0) response.copy(userAnswer = "abc") else response
        }
        assertEquals(1, BayesAnalysis.analyze(nonNumeric, protocol).exclusions.invalidResponse)

        val outOfRange = perfect().mapIndexed { index, response ->
            if (index == 0) response.copy(userAnswer = "101") else response
        }
        assertEquals(1, BayesAnalysis.analyze(outOfRange, protocol).exclusions.invalidResponse)
    }

    @Test
    fun `fast steps are counted but remain in the error metrics`() {
        val responses = perfect().mapIndexed { index, response ->
            if (index == 0) response.copy(reactionTimeMs = 400.0) else response
        }
        val metrics = BayesAnalysis.analyze(responses, protocol)
        assertEquals(1, metrics.exclusions.tooFast)
        assertEquals(12, metrics.estimateN)
        assertEquals(0.0, metrics.meanAbsoluteError!!, 1e-9)
        assertFalse(metrics.flags.fastGuessing)
    }

    @Test
    fun `a missing step does not invalidate the surviving sibling step`() {
        val responses = perfect().drop(1) // remove step 1 of the first scenario
        val metrics = BayesAnalysis.analyze(responses, protocol)
        assertEquals(0, metrics.exclusions.inconsistentPayload)
        assertEquals(11, metrics.estimateN)
        assertEquals(5, metrics.finalN)
        assertTrue(metrics.flags.incompleteSession)
    }

    @Test
    fun `a six-decimal posterior near a half-percent boundary stays consistent`() {
        // outbreak-control step 1 computes to just below 37.5%, so the answer key is 37 while
        // the six-decimal audit value is 0.375000. The key must follow the recomputation, not
        // the rounded stored value.
        val bayes = BayesScenarios.byId("outbreak-control")!!.trial(1)
        val correct = BayesMath.percent(bayes.normativeProbability)
        val trial = TrialSpec(
            index = 0,
            block = TrialBlock.MAIN,
            condition = bayes.family,
            stimulus = com.observer.core.model.Stimulus(
                word = bayes.scenarioId,
                ink = com.observer.core.model.InkColor.BLUE,
                bayes = bayes,
            ),
            correctAnswer = correct.toString(),
        )
        val metrics = BayesAnalysis.analyze(listOf(response(0, trial, 60)), protocol)
        assertEquals(0, metrics.exclusions.inconsistentPayload)
        assertEquals(1, metrics.estimateN)
        val outcome = metrics.outcomes.single()
        assertEquals(correct, outcome.normativePercent)
        assertEquals(kotlin.math.abs(60 - correct), outcome.absoluteError)
    }

    @Test
    fun `too few main steps raise the incomplete-session flag`() {
        val metrics = BayesAnalysis.analyze(perfect().take(6), protocol)
        assertEquals(6, metrics.presentedMain)
        assertTrue(metrics.flags.incompleteSession)
        assertEquals(3, metrics.scenariosPresented)
    }

    @Test
    fun `empty input is explicit rather than a fabricated score`() {
        val metrics = BayesAnalysis.analyze(emptyList(), protocol)
        assertNull(metrics.meanAbsoluteError)
        assertNull(metrics.finalPosteriorError)
        assertNull(metrics.directionalAccuracy)
        assertTrue(metrics.flags.insufficientData)
        assertTrue(metrics.flags.incompleteSession)
        assertEquals(0, metrics.estimateN)
    }

    @Test
    fun `a protocol hash mismatch is flagged`() {
        val metrics = BayesAnalysis.analyze(perfect(), protocol, "deadbeef")
        assertTrue(metrics.flags.protocolHashMismatch)
    }

    @Test
    fun `family summaries expose presented and eligible steps`() {
        val metrics = BayesAnalysis.analyze(perfect(), protocol)
        for (family in listOf(BayesProtocol.INCREASING, BayesProtocol.DECREASING, BayesProtocol.MIXED)) {
            val summary = metrics.byFamily.getValue(family)
            assertEquals(4, summary.presented)
            assertEquals(4, summary.estimateN)
            assertEquals(2, summary.finalN)
            assertEquals(0.0, summary.meanAbsoluteError!!, 1e-9)
        }
    }

    @Test
    fun `every analysed outcome carries its step metadata`() {
        val metrics = BayesAnalysis.analyze(perfect(), protocol)
        for (outcome in metrics.outcomes) {
            assertNotNull(outcome.estimatePercent)
            assertNotNull(outcome.absoluteError)
            assertEquals(2, outcome.totalSteps)
            assertTrue(outcome.stepIndex in 1..outcome.totalSteps)
            assertNotNull(BayesScenarios.byId(outcome.scenarioId))
            assertNull(outcome.exclusion)
        }
    }
}
