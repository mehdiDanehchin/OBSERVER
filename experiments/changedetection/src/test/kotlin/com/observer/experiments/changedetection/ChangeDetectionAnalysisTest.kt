package com.observer.experiments.changedetection

import com.observer.core.model.ChangeDetectionItem
import com.observer.core.model.ChangeDetectionLayout
import com.observer.core.model.ResponseValidity
import com.observer.core.model.SessionId
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangeDetectionAnalysisTest {
    private val protocol = ChangeDetectionProtocol.protocol

    private fun layout(size: Int, changed: Boolean): ChangeDetectionLayout {
        val sample = List(size) { i -> ChangeDetectionItem(i * 0.1f, 0.5f, i % 9) }
        val test = if (changed) {
            sample.toMutableList().apply { this[0] = ChangeDetectionItem(sample[0].x, sample[0].y, 8) }
        } else sample
        return ChangeDetectionLayout(size, changed, if (changed) 0 else -1, sample, test)
    }

    private fun response(
        condition: String,
        answer: String,
        rt: Double = 500.0,
        index: Int,
        size: Int = 4,
        block: TrialBlock = TrialBlock.MAIN,
        payload: String? = null,
        validity: ResponseValidity = ResponseValidity.VALID,
    ): TrialResponse {
        val changed = condition == ChangeDetectionProtocol.CONDITION_CHANGE
        val l = layout(size, changed)
        return TrialResponse(
            sessionId = SessionId("test"),
            trialIndex = index,
            block = block,
            condition = condition,
            stimulusWord = "",
            stimulusInk = "RED",
            correctAnswer = if (changed) ChangeDetectionProtocol.RESPONSE_CHANGED else ChangeDetectionProtocol.RESPONSE_UNCHANGED,
            userAnswer = answer,
            isCorrect = answer == (if (changed) ChangeDetectionProtocol.RESPONSE_CHANGED else ChangeDetectionProtocol.RESPONSE_UNCHANGED),
            reactionTimeMs = rt,
            presentedAtNanos = 1_000_000_000L,
            respondedAtNanos = 1_000_000_000L + (rt * 1_000_000).toLong(),
            droppedFrames = 0,
            validity = validity,
            invalidityReason = null,
            stimulusPayload = payload ?: l.encode(),
        )
    }

    private fun perfectDataset(): List<TrialResponse> {
        val list = mutableListOf<TrialResponse>()
        var index = 0
        repeat(60) {
            list += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, index = index++, size = 4)
        }
        repeat(60) {
            list += response(ChangeDetectionProtocol.CONDITION_NO_CHANGE, ChangeDetectionProtocol.RESPONSE_UNCHANGED, index = index++, size = 4)
        }
        return list
    }

    @Test
    fun perfectPerformanceHasFiniteDprime() {
        val metrics = ChangeDetectionAnalysis.analyze(perfectDataset(), protocol)
        assertEquals(120, metrics.mainTrialsPresented)
        assertEquals(60, metrics.validChangeCount)
        assertEquals(60, metrics.validNoChangeCount)
        assertEquals(60, metrics.hits)
        assertEquals(0, metrics.misses)
        assertEquals(0, metrics.falseAlarms)
        assertEquals(60, metrics.correctRejections)
        assertNotNull(metrics.dPrime)
        assertTrue(metrics.dPrime!!.isFinite())
        assertTrue(!metrics.insufficientData)
    }

    @Test
    fun exclusionsSumToMainTrials() {
        val data = perfectDataset().toMutableList()
        data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, rt = 150.0, index = 1000)
        data += response(ChangeDetectionProtocol.CONDITION_NO_CHANGE, ChangeDetectionProtocol.RESPONSE_UNCHANGED, rt = 5_000.0, index = 1001)
        data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, index = 1002, validity = ResponseValidity.INVALID)
        data += response(ChangeDetectionProtocol.CONDITION_NO_CHANGE, ChangeDetectionProtocol.RESPONSE_UNCHANGED, index = 1003, payload = "broken")
        data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, index = 1004, block = TrialBlock.PRACTICE)
        val metrics = ChangeDetectionAnalysis.analyze(data, protocol)
        val e = metrics.exclusions
        assertEquals(1, e.tooFast)
        assertEquals(1, e.tooSlow)
        assertEquals(1, e.invalid)
        assertEquals(1, e.missingPayload)
        assertEquals(124, metrics.mainTrialsPresented)
        assertEquals(
            metrics.mainTrialsPresented,
            metrics.exclusions.invalid + metrics.exclusions.incorrect + metrics.exclusions.missingPayload +
                metrics.exclusions.tooFast + metrics.exclusions.tooSlow + metrics.rtOverall.count,
        )
    }

    @Test
    fun kFormulaMatchesDefinition() {
        val metrics = ChangeDetectionAnalysis.analyze(perfectDataset(), protocol)
        // hr=1, far=0 after raw rates
        val expected = 4 * ((60.0 / 60.0) - (0.0 / 60.0))
        assertEquals(expected, metrics.kBySetSize[4]!!, 1e-9)
    }

    @Test
    fun emptyInputReturnsValidResult() {
        val metrics = ChangeDetectionAnalysis.analyze(emptyList(), protocol)
        assertEquals(0, metrics.mainTrialsPresented)
        assertEquals(null, metrics.accuracy)
    }

    @Test
    fun scoringVersionIsReported() {
        val metrics = ChangeDetectionAnalysis.analyze(perfectDataset(), protocol)
        assertEquals(protocol.scoring.version.value, metrics.scoringVersion)
    }
}