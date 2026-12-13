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

    @Test
    fun sdtRatesIncludeIncorrectButValidResponses() {
        val data = mutableListOf<TrialResponse>()
        var index = 0
        repeat(30) {
            data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, index = index++)
        }
        repeat(30) {
            data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_UNCHANGED, index = index++)
        }
        repeat(60) {
            data += response(ChangeDetectionProtocol.CONDITION_NO_CHANGE, ChangeDetectionProtocol.RESPONSE_UNCHANGED, index = index++)
        }
        val metrics = ChangeDetectionAnalysis.analyze(data, protocol)
        // SDT counts every valid-RT trial, not only correct ones.
        assertEquals(60, metrics.validChangeCount)
        assertEquals(60, metrics.validNoChangeCount)
        assertEquals(0.5, metrics.hitRate!!, 1e-9)
        assertEquals(0.0, metrics.falseAlarmRate!!, 1e-9)
        // Errors still count toward accuracy but are excluded from reaction times.
        assertEquals(30, metrics.exclusions.incorrect)
        assertEquals(90.0 / 120.0, metrics.accuracy!!, 1e-9)
        assertEquals(90, metrics.rtOverall.count)
    }

    @Test
    fun reactionTimeWindowIsInclusiveAtItsBoundaries() {
        val data = mutableListOf<TrialResponse>()
        var index = 0
        repeat(20) {
            data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, index = index++)
        }
        repeat(20) {
            data += response(ChangeDetectionProtocol.CONDITION_NO_CHANGE, ChangeDetectionProtocol.RESPONSE_UNCHANGED, index = index++)
        }
        data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, rt = 200.0, index = index++)
        data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, rt = 4_000.0, index = index++)
        data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, rt = 199.99, index = index++)
        data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, rt = 4_000.01, index = index++)
        val metrics = ChangeDetectionAnalysis.analyze(data, protocol)
        assertEquals(1, metrics.exclusions.tooFast)
        assertEquals(1, metrics.exclusions.tooSlow)
        assertEquals(42, metrics.rtOverall.count)
        assertEquals(22, metrics.validChangeCount)
    }

    @Test
    fun dPrimeUsesLogLinearCorrection() {
        val data = mutableListOf<TrialResponse>()
        var index = 0
        repeat(30) {
            data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, index = index++)
        }
        repeat(30) {
            data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_UNCHANGED, index = index++)
        }
        repeat(10) {
            data += response(ChangeDetectionProtocol.CONDITION_NO_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, index = index++)
        }
        repeat(50) {
            data += response(ChangeDetectionProtocol.CONDITION_NO_CHANGE, ChangeDetectionProtocol.RESPONSE_UNCHANGED, index = index++)
        }
        val metrics = ChangeDetectionAnalysis.analyze(data, protocol)
        // hr = 30.5/61 = 0.5, far = 10.5/61 = 0.17213 -> z = 0 and -0.94578.
        assertEquals(0.9458, metrics.dPrime!!, 0.01)
        assertEquals(0.4729, metrics.criterion!!, 0.01)
    }

    @Test
    fun inconsistentPayloadIsExcludedFromEveryMetric() {
        val data = perfectDataset().toMutableList()
        // The condition says CHANGE but the stored payload is a no-change trial.
        data += response(
            ChangeDetectionProtocol.CONDITION_CHANGE,
            ChangeDetectionProtocol.RESPONSE_CHANGED,
            index = 500,
            payload = layout(4, changed = false).encode(),
        )
        val metrics = ChangeDetectionAnalysis.analyze(data, protocol)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertEquals(121, metrics.mainTrialsPresented)
        // Excluded from accuracy: the denominator stays at the 120 consistent records.
        assertEquals(1.0, metrics.accuracy!!, 1e-9)
        // Excluded from SDT and from reaction times.
        assertEquals(60, metrics.validChangeCount)
        assertEquals(120, metrics.rtOverall.count)
        assertEquals(
            metrics.mainTrialsPresented,
            metrics.exclusions.inconsistentPayload + metrics.exclusions.invalid +
                metrics.exclusions.incorrect + metrics.exclusions.missingPayload +
                metrics.exclusions.tooFast + metrics.exclusions.tooSlow + metrics.rtOverall.count,
        )
    }

    @Test
    fun structurallyCorruptPayloadIsCountedNotScored() {
        val data = perfectDataset().toMutableList()
        val doubledChange = ChangeDetectionLayout(
            setSize = 4,
            changed = true,
            changeIndex = 0,
            sample = List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
            test = List(4) { i -> ChangeDetectionItem(i * 0.1f, 0.5f, if (i == 0 || i == 2) 8 else i) },
        )
        data += response(
            ChangeDetectionProtocol.CONDITION_CHANGE,
            ChangeDetectionProtocol.RESPONSE_CHANGED,
            index = 501,
            payload = doubledChange.encode(),
        )
        val metrics = ChangeDetectionAnalysis.analyze(data, protocol)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertEquals(1.0, metrics.accuracy!!, 1e-9)
        assertEquals(60, metrics.validChangeCount)
    }

    @Test
    fun kThresholdComesFromTheProtocol() {
        val data = mutableListOf<TrialResponse>()
        var index = 0
        repeat(4) { data += response(ChangeDetectionProtocol.CONDITION_CHANGE, ChangeDetectionProtocol.RESPONSE_CHANGED, index = index++) }
        repeat(4) { data += response(ChangeDetectionProtocol.CONDITION_NO_CHANGE, ChangeDetectionProtocol.RESPONSE_UNCHANGED, index = index++) }
        // The default protocol needs 10 valid trials per cell, so K is not reported.
        assertEquals(null, ChangeDetectionAnalysis.analyze(data, protocol).kBySetSize[4])
        // Lowering the hashed threshold in the protocol makes the same data scorable.
        val relaxed = protocol.copy(
            design = protocol.design.copy(
                parameters = protocol.design.parameters + ("kMinimumValidPerCell" to "4"),
            ),
        )
        assertEquals(4.0, ChangeDetectionAnalysis.analyze(data, relaxed).kBySetSize[4]!!, 1e-9)
    }

    @Test
    fun normalQuantileStaysWithinItsDocumentedError() {
        // Reference values from a high-precision normal quantile implementation.
        val references = mapOf(
            0.001 to -3.090232, 0.025 to -1.959964, 0.1 to -1.281552,
            0.3 to -0.524401, 0.5 to 0.0, 0.7 to 0.524401,
            0.9 to 1.281552, 0.975 to 1.959964, 0.999 to 3.090232,
        )
        for ((p, expected) in references) {
            assertEquals("p=$p", expected, ChangeDetectionAnalysis.normalQuantile(p), 5e-4)
        }
    }
}