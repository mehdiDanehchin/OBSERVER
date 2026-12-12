package com.observer.experiments.visualsearch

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

class VisualSearchAnalysisTest {

    private val protocol = VisualSearchProtocol.protocol

    private fun response(
        condition: String,
        size: Int,
        rt: Double,
        index: Int,
        correct: Boolean = true,
        block: TrialBlock = TrialBlock.MAIN,
        payload: String? = null,
        validity: ResponseValidity = ResponseValidity.VALID,
    ): TrialResponse {
        val layout = SearchLayout(
            setSize = size,
            targetPresent = condition == VisualSearchProtocol.PRESENT,
            items = List(size) { position ->
                SearchItem(0.1f + position * 0.01f, 0.5f, isTarget = position == 0)
            },
        )
        return TrialResponse(
            sessionId = SessionId("test"),
            trialIndex = index,
            block = block,
            condition = condition,
            stimulusWord = "",
            stimulusInk = "RED",
            correctAnswer = condition,
            userAnswer = if (correct) condition else "OTHER",
            isCorrect = correct,
            reactionTimeMs = rt,
            presentedAtNanos = 1_000_000_000L,
            respondedAtNanos = 1_000_000_000L + (rt * 1_000_000).toLong(),
            droppedFrames = 0,
            validity = validity,
            invalidityReason = null,
            stimulusPayload = payload ?: layout.encode(),
        )
    }

    /** Present RT = 500 + 40·size, absent RT = 700 + 60·size. Slopes are 40 and 60. */
    private fun exactDataset(correct: Boolean = true): List<TrialResponse> {
        val list = mutableListOf<TrialResponse>()
        var index = 0
        for (condition in listOf(VisualSearchProtocol.PRESENT, VisualSearchProtocol.ABSENT)) {
            for (size in VisualSearchProtocol.SET_SIZES) {
                repeat(20) {
                    val rt = if (condition == VisualSearchProtocol.PRESENT) {
                        500.0 + 40.0 * size
                    } else {
                        700.0 + 60.0 * size
                    }
                    list += response(condition, size, rt, index++, correct = correct)
                }
            }
        }
        return list
    }

    @Test
    fun accuracyAndMediansAreExact() {
        val metrics = VisualSearchAnalysis.analyze(exactDataset(), protocol)
        assertEquals(120, metrics.mainTrialsPresented)
        assertEquals(120, metrics.correctCount)
        assertEquals(1.0, metrics.accuracy!!, 1e-12)
        assertEquals(60, metrics.presentN)
        assertEquals(60, metrics.absentN)
        assertEquals(980.0, metrics.medianPresentMs!!, 1e-9)
        assertEquals(1420.0, metrics.medianAbsentMs!!, 1e-9)
        assertEquals(6, metrics.cells.size)
        assertFalse(metrics.insufficientData)
    }

    @Test
    fun slopesAreExactAndBootstrapIsDeterministic() {
        val metrics = VisualSearchAnalysis.analyze(exactDataset(), protocol)
        assertEquals(40.0, metrics.slopePresentMsPerItem!!, 1e-9)
        assertEquals(60.0, metrics.slopeAbsentMsPerItem!!, 1e-9)
        // Constant RTs inside each cell make every bootstrap sample identical.
        assertEquals(40.0, metrics.slopePresentCi!!.lower, 1e-6)
        assertEquals(40.0, metrics.slopePresentCi!!.upper, 1e-6)
        assertEquals(60.0, metrics.slopeAbsentCi!!.lower, 1e-6)
    }

    @Test
    fun exclusionsAreCountedAndRemoved() {
        val data = exactDataset().toMutableList()
        data += response(VisualSearchProtocol.PRESENT, 6, 500.0, 1000, correct = false)
        data += response(VisualSearchProtocol.ABSENT, 12, 150.0, 1001)
        data += response(VisualSearchProtocol.PRESENT, 18, 5_000.0, 1002)
        data += response(VisualSearchProtocol.PRESENT, 6, 500.0, 1003, block = TrialBlock.PRACTICE)
        val metrics = VisualSearchAnalysis.analyze(data, protocol)
        assertEquals(1, metrics.exclusions.incorrect)
        assertEquals(1, metrics.exclusions.tooFast)
        assertEquals(1, metrics.exclusions.tooSlow)
        assertEquals(1, metrics.exclusions.practice)
        assertEquals(123, metrics.mainTrialsPresented)
        assertEquals(40.0, metrics.slopePresentMsPerItem!!, 1e-9)
    }

    @Test
    fun tooFewObservationsPerCellBlocksTheSlope() {
        val data = exactDataset().filterIndexed { index, _ -> index % 4 == 0 }
        val metrics = VisualSearchAnalysis.analyze(data, protocol)
        assertTrue(metrics.insufficientData)
        assertNull(metrics.slopePresentMsPerItem)
        assertNull(metrics.slopeAbsentMsPerItem)
        assertNull(metrics.slopePresentCi)
        assertNull(metrics.slopeAbsentCi)
    }

    @Test
    fun missingPayloadIsReportedInsteadOfGuessed() {
        val data = exactDataset().toMutableList()
        data += response(VisualSearchProtocol.PRESENT, 6, 500.0, 1004, payload = "broken")
        val metrics = VisualSearchAnalysis.analyze(data, protocol)
        assertEquals(1, metrics.exclusions.missingPayload)
        assertNotNull(metrics.accuracyCi)
    }

    @Test
    fun exclusionsAccountForEveryMainTrial() {
        val data = exactDataset().toMutableList()
        data += response(VisualSearchProtocol.PRESENT, 6, 500.0, 2000, correct = false)
        data += response(VisualSearchProtocol.PRESENT, 12, 150.0, 2001)
        data += response(VisualSearchProtocol.ABSENT, 18, 5_000.0, 2002)
        data += response(VisualSearchProtocol.ABSENT, 6, 600.0, 2003, payload = "broken")
        data += response(VisualSearchProtocol.PRESENT, 18, 600.0, 2004, validity = ResponseValidity.INVALID)
        val metrics = VisualSearchAnalysis.analyze(data, protocol)
        val e = metrics.exclusions

        // Every main trial lands in exactly one RT bucket or is invalid.
        assertEquals(
            metrics.mainTrialsPresented,
            metrics.validRtCount + e.incorrect + e.tooFast + e.tooSlow + e.missingPayload + e.invalid,
        )
        assertEquals(125, metrics.mainTrialsPresented)
        assertEquals(120, metrics.validRtCount)
        assertEquals(1, e.incorrect)
        assertEquals(1, e.tooFast)
        assertEquals(1, e.tooSlow)
        assertEquals(1, e.missingPayload)
        assertEquals(1, e.invalid)
        assertEquals(124, metrics.correctCount)
        assertEquals(124.0 / 125.0, metrics.accuracy!!, 1e-12)
    }

    @Test
    fun accuracyKeepsAllMainTrialsWhileRtUsesValidOnly() {
        val data = exactDataset().toMutableList()
        data += response(VisualSearchProtocol.PRESENT, 12, 150.0, 3000)
        data += response(VisualSearchProtocol.ABSENT, 12, 5_000.0, 3001)
        val metrics = VisualSearchAnalysis.analyze(data, protocol)

        // Accuracy denominator: every presented main trial, including RT exclusions.
        assertEquals(122, metrics.mainTrialsPresented)
        assertEquals(122, metrics.correctCount)
        assertEquals(1.0, metrics.accuracy!!, 1e-12)
        assertNotNull(metrics.accuracyCi)

        // RT denominators: valid responses only.
        assertEquals(120, metrics.validRtCount)
        assertEquals(60, metrics.presentN)
        assertEquals(60, metrics.absentN)
        assertEquals(980.0, metrics.medianPresentMs!!, 1e-9)
        assertEquals(1420.0, metrics.medianAbsentMs!!, 1e-9)
        assertEquals(120, metrics.cells.sumOf { it.n })
    }

    @Test
    fun excludedResponsesDoNotChangeCellMediansOrSlopes() {
        val clean = VisualSearchAnalysis.analyze(exactDataset(), protocol)
        val data = exactDataset().toMutableList()
        data += response(VisualSearchProtocol.PRESENT, 6, 50.0, 4000)
        data += response(VisualSearchProtocol.ABSENT, 18, 9_000.0, 4001)
        val dirty = VisualSearchAnalysis.analyze(data, protocol)
        assertEquals(clean.cells, dirty.cells)
        assertEquals(clean.slopePresentMsPerItem, dirty.slopePresentMsPerItem)
        assertEquals(clean.slopeAbsentMsPerItem, dirty.slopeAbsentMsPerItem)
    }

    @Test
    fun scoresComeFromTheDeclaredScoringVersion() {
        val metrics = VisualSearchAnalysis.analyze(exactDataset(), protocol)
        assertEquals(protocol.scoring.version.value, metrics.scoringVersion)
    }
}
