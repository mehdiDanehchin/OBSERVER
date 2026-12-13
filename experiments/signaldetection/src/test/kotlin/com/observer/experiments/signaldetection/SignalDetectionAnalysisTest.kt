package com.observer.experiments.signaldetection

import com.observer.core.model.ResponseValidity
import com.observer.core.model.SearchItem
import com.observer.core.model.SearchLayout
import com.observer.core.model.SessionId
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalDetectionAnalysisTest {

    private val protocol = SignalDetectionProtocol.protocol

    private fun response(
        condition: String,
        answer: String,
        rt: Double = 500.0,
        index: Int,
        block: TrialBlock = TrialBlock.MAIN,
        payload: String? = null,
        validity: ResponseValidity = ResponseValidity.VALID,
    ): TrialResponse {
        val layout = SearchLayout(
            setSize = SignalDetectionProtocol.SET_SIZE,
            targetPresent = condition == SignalDetectionProtocol.SIGNAL_PRESENT,
            items = List(SignalDetectionProtocol.SET_SIZE) { position ->
                SearchItem(0.1f + position * 0.01f, 0.5f, isTarget = position == 0 && condition == SignalDetectionProtocol.SIGNAL_PRESENT)
            },
        )
        return TrialResponse(
            sessionId = SessionId("test"),
            trialIndex = index,
            block = block,
            condition = condition,
            stimulusWord = "",
            stimulusInk = "RED",
            correctAnswer = if (condition == SignalDetectionProtocol.SIGNAL_PRESENT) SignalDetectionProtocol.RESPONSE_PRESENT else SignalDetectionProtocol.RESPONSE_ABSENT,
            userAnswer = answer,
            isCorrect = answer == (if (condition == SignalDetectionProtocol.SIGNAL_PRESENT) SignalDetectionProtocol.RESPONSE_PRESENT else SignalDetectionProtocol.RESPONSE_ABSENT),
            reactionTimeMs = rt,
            presentedAtNanos = 1_000_000_000L,
            respondedAtNanos = 1_000_000_000L + (rt * 1_000_000).toLong(),
            droppedFrames = 0,
            validity = validity,
            invalidityReason = null,
            stimulusPayload = payload ?: layout.encode(),
        )
    }

    private fun perfectDataset(): List<TrialResponse> {
        val list = mutableListOf<TrialResponse>()
        var index = 0
        repeat(60) {
            list += response(SignalDetectionProtocol.SIGNAL_PRESENT, SignalDetectionProtocol.RESPONSE_PRESENT, index = index++)
        }
        repeat(60) {
            list += response(SignalDetectionProtocol.SIGNAL_ABSENT, SignalDetectionProtocol.RESPONSE_ABSENT, index = index++)
        }
        return list
    }

    @Test
    fun perfectPerformanceHasFiniteDprime() {
        val metrics = SignalDetectionAnalysis.analyze(perfectDataset(), protocol)
        assertEquals(120, metrics.mainTrialsPresented)
        assertEquals(60, metrics.presentCount)
        assertEquals(60, metrics.absentCount)
        assertEquals(60, metrics.validPresentCount)
        assertEquals(60, metrics.validAbsentCount)
        assertEquals(60, metrics.hits)
        assertEquals(0, metrics.misses)
        assertEquals(0, metrics.falseAlarms)
        assertEquals(60, metrics.correctRejections)
        assertEquals(1.0, metrics.hitRate!!, 1e-12)
        assertEquals(0.0, metrics.falseAlarmRate!!, 1e-12)
        assertEquals(0.0, metrics.missRate!!, 1e-12)
        assertEquals(1.0, metrics.correctRejectionRate!!, 1e-12)
        assertNotNull(metrics.dPrime)
        assertTrue(metrics.dPrime!!.isFinite())
        assertNotNull(metrics.criterion)
        assertFalse(metrics.insufficientData)
    }

    @Test
    fun logLinearCorrectionKeepsDprimeFiniteAtExtremes() {
        // d' should be finite even with 0/1 rates.
        val metrics = SignalDetectionAnalysis.analyze(perfectDataset(), protocol)
        // hr=(60.5)/(61), far=(0.5)/(61)
        val expectedHr = 60.5 / 61.0
        val expectedFar = 0.5 / 61.0
        val zHr = SignalDetectionAnalysis.normalQuantile(expectedHr)
        val zFar = SignalDetectionAnalysis.normalQuantile(expectedFar)
        assertEquals(zHr - zFar, metrics.dPrime!!, 1e-9)
        assertEquals(-(zHr + zFar) / 2.0, metrics.criterion!!, 1e-9)
    }

    @Test
    fun knownMixedRates() {
        val list = mutableListOf<TrialResponse>()
        var index = 0
        repeat(40) { list += response(SignalDetectionProtocol.SIGNAL_PRESENT, SignalDetectionProtocol.RESPONSE_PRESENT, index = index++) }
        repeat(20) { list += response(SignalDetectionProtocol.SIGNAL_PRESENT, SignalDetectionProtocol.RESPONSE_ABSENT, index = index++) }
        repeat(10) { list += response(SignalDetectionProtocol.SIGNAL_ABSENT, SignalDetectionProtocol.RESPONSE_PRESENT, index = index++) }
        repeat(50) { list += response(SignalDetectionProtocol.SIGNAL_ABSENT, SignalDetectionProtocol.RESPONSE_ABSENT, index = index++) }
        val metrics = SignalDetectionAnalysis.analyze(list, protocol)
        assertEquals(40, metrics.hits)
        assertEquals(20, metrics.misses)
        assertEquals(10, metrics.falseAlarms)
        assertEquals(50, metrics.correctRejections)
        assertEquals(40.0 / 60.0, metrics.hitRate!!, 1e-12)
        assertEquals(10.0 / 60.0, metrics.falseAlarmRate!!, 1e-12)
        assertNotNull(metrics.dPrime)
        assertTrue(metrics.dPrime!!.isFinite())
        assertNotNull(metrics.dPrimeCi)
        assertNotNull(metrics.criterionCi)
    }

    @Test
    fun exclusionsAreCountedAndSumToMainTrials() {
        val data = perfectDataset().toMutableList()
        data += response(SignalDetectionProtocol.SIGNAL_PRESENT, SignalDetectionProtocol.RESPONSE_PRESENT, rt = 150.0, index = 1000)
        data += response(SignalDetectionProtocol.SIGNAL_ABSENT, SignalDetectionProtocol.RESPONSE_ABSENT, rt = 5_000.0, index = 1001)
        data += response(SignalDetectionProtocol.SIGNAL_PRESENT, SignalDetectionProtocol.RESPONSE_PRESENT, index = 1002, validity = ResponseValidity.INVALID)
        data += response(SignalDetectionProtocol.SIGNAL_ABSENT, SignalDetectionProtocol.RESPONSE_ABSENT, index = 1003, payload = "broken")
        data += response(SignalDetectionProtocol.SIGNAL_PRESENT, SignalDetectionProtocol.RESPONSE_PRESENT, index = 1004, block = TrialBlock.PRACTICE)
        val metrics = SignalDetectionAnalysis.analyze(data, protocol)
        val e = metrics.exclusions
        assertEquals(1, e.tooFast)
        assertEquals(1, e.tooSlow)
        assertEquals(1, e.invalid)
        assertEquals(1, e.missingPayload)
        assertEquals(1, e.practice)
        assertEquals(124, metrics.mainTrialsPresented)
        assertEquals(
            metrics.mainTrialsPresented,
            metrics.validPresentCount + metrics.validAbsentCount + e.tooFast + e.tooSlow + e.invalid + e.missingPayload,
        )
    }

    @Test
    fun tooFewValidResponsesBlocksMetrics() {
        val data = perfectDataset().filterIndexed { index, _ -> index % 6 == 0 }
        val metrics = SignalDetectionAnalysis.analyze(data, protocol)
        assertTrue(metrics.insufficientData)
        assertNull(metrics.dPrimeCi)
        assertNull(metrics.criterionCi)
    }

    @Test
    fun missingPayloadIsReported() {
        val data = perfectDataset().toMutableList()
        data += response(SignalDetectionProtocol.SIGNAL_PRESENT, SignalDetectionProtocol.RESPONSE_PRESENT, index = 2000, payload = "broken")
        val metrics = SignalDetectionAnalysis.analyze(data, protocol)
        assertEquals(1, metrics.exclusions.missingPayload)
    }

    @Test
    fun bootstrapIsDeterministic() {
        val list = mutableListOf<TrialResponse>()
        var index = 0
        repeat(30) { list += response(SignalDetectionProtocol.SIGNAL_PRESENT, SignalDetectionProtocol.RESPONSE_PRESENT, index = index++) }
        repeat(30) { list += response(SignalDetectionProtocol.SIGNAL_PRESENT, SignalDetectionProtocol.RESPONSE_ABSENT, index = index++) }
        repeat(30) { list += response(SignalDetectionProtocol.SIGNAL_ABSENT, SignalDetectionProtocol.RESPONSE_PRESENT, index = index++) }
        repeat(30) { list += response(SignalDetectionProtocol.SIGNAL_ABSENT, SignalDetectionProtocol.RESPONSE_ABSENT, index = index++) }
        val first = SignalDetectionAnalysis.analyze(list, protocol)
        val second = SignalDetectionAnalysis.analyze(list, protocol)
        assertEquals(first.dPrimeCi, second.dPrimeCi)
        assertEquals(first.criterionCi, second.criterionCi)
    }

    @Test
    fun normalQuantileIsReasonable() {
        assertEquals(0.0, SignalDetectionAnalysis.normalQuantile(0.5), 1e-6)
        assertTrue(SignalDetectionAnalysis.normalQuantile(0.975) > 1.9)
        assertTrue(SignalDetectionAnalysis.normalQuantile(0.025) < -1.9)
    }

    @Test
    fun scoresComeFromTheDeclaredScoringVersion() {
        val metrics = SignalDetectionAnalysis.analyze(perfectDataset(), protocol)
        assertEquals(protocol.scoring.version.value, metrics.scoringVersion)
    }
}
