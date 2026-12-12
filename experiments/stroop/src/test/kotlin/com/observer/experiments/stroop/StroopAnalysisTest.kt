package com.observer.experiments.stroop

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

private fun response(
    index: Int,
    condition: String,
    rt: Double?,
    correct: Boolean = true,
    block: TrialBlock = TrialBlock.MAIN,
    valid: Boolean = true,
) = TrialResponse(
    sessionId = SessionId("s"),
    trialIndex = index,
    block = block,
    condition = condition,
    stimulusWord = "قرمز",
    stimulusInk = "RED",
    correctAnswer = "RED",
    userAnswer = if (correct) "RED" else "BLUE",
    isCorrect = correct,
    reactionTimeMs = rt,
    presentedAtNanos = 0L,
    respondedAtNanos = (rt ?: 0.0).toLong() * 1_000_000L,
    droppedFrames = 0,
    validity = if (valid) ResponseValidity.VALID else ResponseValidity.INVALID,
    invalidityReason = if (valid) null else "test",
)

class StroopAnalysisTest {

    private fun synthetic(): List<TrialResponse> {
        val responses = mutableListOf<TrialResponse>()
        var index = 0
        repeat(20) {
            responses += response(index++, StroopProtocol.CONGRUENT, 500.0 + it)
        }
        repeat(20) {
            responses += response(index++, StroopProtocol.INCONGRUENT, 650.0 + it)
        }
        repeat(5) {
            responses += response(index++, StroopProtocol.CONGRUENT, 700.0, correct = false)
        }
        responses += response(index++, StroopProtocol.CONGRUENT, 100.0)
        responses += response(index++, StroopProtocol.INCONGRUENT, 100.0)
        responses += response(index++, StroopProtocol.CONGRUENT, 3_500.0)
        responses += response(index++, StroopProtocol.INCONGRUENT, 3_500.0)
        responses += response(index++, StroopProtocol.CONGRUENT, null, valid = false)
        responses += response(999, StroopProtocol.CONGRUENT, 500.0, block = TrialBlock.PRACTICE)
        return responses
    }

    @Test
    fun `delta uses valid correct trials and excludes the rest`() {
        val metrics = StroopAnalysis.analyze(synthetic(), StroopProtocol.protocol)
        assertEquals(20, metrics.congruentN)
        assertEquals(20, metrics.incongruentN)
        assertEquals(5, metrics.exclusions.incorrect)
        assertEquals(2, metrics.exclusions.tooFast)
        assertEquals(2, metrics.exclusions.tooSlow)
        assertEquals(1, metrics.exclusions.invalid)
        assertEquals(1, metrics.exclusions.practice)
        assertFalse(metrics.insufficientData)
        val delta = metrics.stroopDeltaMs!!
        assertEquals(150.0, delta, 1e-9)
        assertNotNull(metrics.stroopDeltaCi)
        assertTrue(metrics.accuracy!! > 0.8)
        assertNotNull(metrics.accuracyCi)
    }

    @Test
    fun `insufficient data hides the delta`() {
        val few = listOf(
            response(0, StroopProtocol.CONGRUENT, 500.0),
            response(1, StroopProtocol.INCONGRUENT, 650.0),
        )
        val metrics = StroopAnalysis.analyze(few, StroopProtocol.protocol)
        assertTrue(metrics.insufficientData)
        assertNull(metrics.stroopDeltaMs)
        assertNull(metrics.stroopDeltaCi)
        assertNotNull(metrics.accuracyCi)
    }

    @Test
    fun `empty input reports insufficient data and no delta`() {
        val metrics = StroopAnalysis.analyze(emptyList(), StroopProtocol.protocol)
        assertTrue(metrics.insufficientData)
        assertNull(metrics.accuracy)
        assertNull(metrics.stroopDeltaMs)
        assertEquals(0, metrics.mainTrialsPresented)
    }
}
