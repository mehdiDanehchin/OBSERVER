package com.observer.experiments.capture

import com.observer.core.experiment.ExperimentEngine
import com.observer.core.experiment.ExperimentState
import com.observer.core.experiment.SubmitResult
import com.observer.core.model.CaptureItem
import com.observer.core.model.CaptureLayout
import com.observer.core.model.CaptureRole
import com.observer.core.model.CaptureShape
import com.observer.core.model.MonoClock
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
import java.io.File

/**
 * P-17 … P-20, P-22 … P-29, P-31 … P-33, P-38, P-39 — the exclusion cascade, per-cell
 * descriptives, the flags at their exact boundaries, and the structural anti-claims.
 *
 * P-21 (hand-computed costs) and P-36 (quantile table) live in [CaptureGoldenTest].
 */
class CaptureAnalysisTest {

    private val protocol = CaptureProtocol.protocol
    private val hash = protocol.protocolHash.value
    private val bg = 0xFF0B0F14.toInt()
    private val base = 0xFF3B82F6.toInt()
    private val dist = 0xFFE5484D.toInt()

    // ------------------------------------------------------------------ fixtures

    private fun at(column: Int, row: Int) = (column + 0.5f) / 6f to (row + 0.5f) / 4f

    private fun item(column: Int, row: Int, shape: CaptureShape, role: CaptureRole): CaptureItem {
        val (x, y) = at(column, row)
        return CaptureItem(x, y, shape, role)
    }

    /** A valid nine-item layout for the condition; target (0,0) and distractor (2,1) are 2 apart. */
    private fun layoutFor(condition: String): CaptureLayout {
        val hasTarget = CaptureProtocol.targetPresent(condition)
        val hasDistractor = CaptureProtocol.distractorPresent(condition)
        val slots = listOf(
            0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0, 5 to 0, 0 to 1, 1 to 1, 2 to 1,
        )
        val items = slots.map { (column, row) ->
            val role = when {
                hasTarget && column == 0 && row == 0 -> CaptureRole.TARGET
                hasDistractor && column == 2 && row == 1 -> CaptureRole.DISTRACTOR
                else -> CaptureRole.BASE
            }
            val shape = if (role == CaptureRole.TARGET) CaptureShape.DIAMOND else CaptureShape.CIRCLE
            item(column, row, shape, role)
        }
        return CaptureLayout(
            setSize = 9,
            targetPresent = hasTarget,
            distractorPresent = hasDistractor,
            backgroundColor = bg,
            baseColor = base,
            distractorColor = dist,
            items = items,
        )
    }

    private fun answerFor(condition: String): String =
        if (condition in CaptureProtocol.CONDITIONS &&
            CaptureProtocol.targetPresent(condition)
        ) {
            CaptureProtocol.RESPONSE_PRESENT
        } else {
            CaptureProtocol.RESPONSE_ABSENT
        }

    private class Spec(
        val condition: String,
        val rt: Double?,
        val correct: Boolean = true,
        /** `null` uses the valid layout for the condition; an empty string is a truly empty payload. */
        val payload: String? = null,
        val validity: ResponseValidity = ResponseValidity.VALID,
        val answer: String = "",
        val droppedFrames: Int = 0,
    )

    private fun session(specs: List<Spec>): List<TrialResponse> = specs.mapIndexed { index, spec ->
        TrialResponse(
            sessionId = com.observer.core.model.SessionId("analysis-test"),
            trialIndex = index,
            block = TrialBlock.MAIN,
            condition = spec.condition,
            stimulusWord = "",
            stimulusInk = "RED",
            correctAnswer = answerFor(spec.condition),
            userAnswer = spec.answer.ifEmpty {
                if (spec.correct) answerFor(spec.condition) else {
                    if (answerFor(spec.condition) == CaptureProtocol.RESPONSE_PRESENT) {
                        CaptureProtocol.RESPONSE_ABSENT
                    } else {
                        CaptureProtocol.RESPONSE_PRESENT
                    }
                }
            },
            isCorrect = spec.correct,
            reactionTimeMs = spec.rt,
            presentedAtNanos = 0L,
            respondedAtNanos = 0L,
            droppedFrames = spec.droppedFrames,
            validity = spec.validity,
            stimulusPayload = spec.payload ?: layoutFor(spec.condition).encode(),
        )
    }

    private fun analyze(responses: List<TrialResponse>, sessionHash: String = hash) =
        CaptureAnalysis.analyze(responses, protocol, sessionHash)

    /** One response per condition, all correct and valid, with the given RTs. */
    private fun full(rt: Map<String, Double>, correct: Map<String, Boolean> = emptyMap()) =
        CaptureProtocol.CONDITIONS.map { condition ->
            Spec(
                condition = condition,
                rt = rt.getValue(condition),
                correct = correct[condition] ?: true,
            )
        }

    // ------------------------------------------------------------------ P-17, P-18, P-19

    @Test
    fun cascadeCountsSumToPresentedMainTrials() {
        val good = layoutFor(CaptureProtocol.TP_DP).encode()
        val specs = listOf(
            Spec(CaptureProtocol.TP_DP, 400.0),
            Spec(CaptureProtocol.TP_DP, 410.0),
            Spec(CaptureProtocol.TP_DP, 420.0, payload = "not-a-payload"),
            Spec(CaptureProtocol.TP_DP, null, validity = ResponseValidity.INVALID),
            Spec(CaptureProtocol.TP_DP, 300.0, correct = false),
            Spec(CaptureProtocol.TP_DP, 150.0),
            Spec(CaptureProtocol.TP_DP, 430.0, payload = good.replace("|target=1", "|target=0")),
        )
        val metrics = analyze(session(specs))
        assertEquals(7, metrics.presentedMain)
        assertEquals(7, metrics.exclusions.total)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertEquals(1, metrics.exclusions.missingPayload)
        assertEquals(1, metrics.exclusions.invalid)
        assertEquals(1, metrics.exclusions.incorrect)
        assertEquals(1, metrics.exclusions.tooFast)
        assertEquals(2, metrics.exclusions.validRt)
    }

    @Test
    fun accuracyDenominatorExcludesOnlyInconsistentPayloads() {
        val specs = listOf(
            Spec(CaptureProtocol.TP_DP, 400.0),
            Spec(CaptureProtocol.TP_DP, 410.0, payload = "torn"),
            Spec(CaptureProtocol.TP_DP, null, validity = ResponseValidity.INVALID),
            Spec(CaptureProtocol.TP_DP, 420.0, correct = false),
            Spec(CaptureProtocol.TP_DP, 150.0),
            Spec(CaptureProtocol.TP_DP, 430.0, payload = layoutFor(CaptureProtocol.TP_DA).encode()),
        )
        val metrics = analyze(session(specs))
        assertEquals(6, metrics.presentedMain)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertEquals(5, metrics.presentedMain - metrics.exclusions.inconsistentPayload)
        assertEquals(5, metrics.cells.getValue(CaptureProtocol.TP_DP).accuracyEligible)
        assertEquals(4, metrics.cells.getValue(CaptureProtocol.TP_DP).correct)
        assertEquals(0.8, metrics.cells.getValue(CaptureProtocol.TP_DP).accuracy!!, 1e-12)
    }

    @Test
    fun missingInvalidIncorrectAndTooFastStayInAccuracy() {
        val specs = listOf(
            Spec(CaptureProtocol.TP_DP, 400.0),                                   // valid
            Spec(CaptureProtocol.TP_DP, 410.0, payload = "torn"),                // missing
            Spec(CaptureProtocol.TP_DP, null, validity = ResponseValidity.INVALID),
            Spec(CaptureProtocol.TP_DP, 420.0, correct = false),
            Spec(CaptureProtocol.TP_DP, 150.0),
        )
        val cell = analyze(session(specs)).cells.getValue(CaptureProtocol.TP_DP)
        assertEquals(5, cell.accuracyEligible)
        assertEquals(4, cell.correct)
        assertEquals(1, cell.validRtCount)
    }

    // ------------------------------------------------------------------ P-20, P-22

    @Test
    fun perCellEstimatesRespectTheirGates() {
        val tenRts = listOf(400.0, 410.0, 420.0, 430.0, 440.0, 450.0, 460.0, 470.0, 480.0, 500.0)
        val nine = tenRts.drop(1)
        val cell = analyze(
            session(tenRts.map { Spec(CaptureProtocol.TP_DP, it) }),
        ).cells.getValue(CaptureProtocol.TP_DP)
        assertEquals(10, cell.accuracyEligible)
        assertNotNull("accuracy from one eligible trial", cell.accuracy)
        assertNotNull("Wilson from ten", cell.accuracyInterval)
        assertEquals(445.0, cell.medianRtMs!!, 1e-12)
        assertEquals(25.0, cell.madMs!!, 1e-12)

        val below = analyze(
            session(nine.map { Spec(CaptureProtocol.TP_DP, it) }),
        ).cells.getValue(CaptureProtocol.TP_DP)
        assertNull("median needs ten valid RTs", below.medianRtMs)
        assertNull("MAD needs ten valid RTs", below.madMs)
        assertNotNull("accuracy needs one eligible trial", below.accuracy)

        val tiny = analyze(session(listOf(Spec(CaptureProtocol.TP_DP, 400.0)))).cells.getValue(CaptureProtocol.TP_DP)
        assertNotNull(tiny.accuracy)
        assertNull("Wilson needs ten eligible trials", tiny.accuracyInterval)
    }

    @Test
    fun bootstrapIsDeterministicAndNullWhenUnderpowered() {
        val rts = (0 until 20).map { 400.0 + it * 10 } + listOf(900.0)
        val specs = full(
            rt = mapOf(
                CaptureProtocol.TP_DP to 500.0,
                CaptureProtocol.TP_DA to 400.0,
                CaptureProtocol.TA_DP to 480.0,
                CaptureProtocol.TA_DA to 390.0,
            ),
        ) + rts.map { Spec(CaptureProtocol.TP_DP, it) } + rts.map {
            Spec(CaptureProtocol.TP_DA, it - 100.0)
        }
        val first = analyze(session(specs))
        val second = analyze(session(specs))
        assertEquals(first.primaryRtCost.interval, second.primaryRtCost.interval)
        assertNotNull(first.primaryRtCost.interval)

        val underpowered = analyze(session(specs.take(4)))
        assertNull(underpowered.primaryRtCost.point)
        assertNull(underpowered.primaryRtCost.interval)
        assertNull(underpowered.secondaryRtCost.interval)
    }

    // ------------------------------------------------------------------ P-21 is in the golden test

    // ------------------------------------------------------------------ P-23, P-31, P-38

    @Test
    fun payloadWarningsFireStrictlyAboveFivePercent() {
        fun withMissing(count: Int): CaptureMetrics {
            val specs = (0 until 120).map { index ->
                Spec(
                    CaptureProtocol.TP_DP,
                    400.0 + index,
                    payload = if (index < count) "torn" else layoutFor(CaptureProtocol.TP_DP).encode(),
                )
            }
            return analyze(session(specs))
        }
        assertEquals(false, withMissing(6).flags.missingPayloadWarning)   // exactly 5%
        assertEquals(true, withMissing(7).flags.missingPayloadWarning)    // above 5%
        assertEquals(6, withMissing(6).exclusions.missingPayload)

        val none = withMissing(0)
        assertEquals(120, none.presentedMain)
        assertEquals(0, none.exclusions.missingPayload)
        assertEquals(120, none.exclusions.total)
        assertEquals(false, none.flags.missingPayloadWarning)              // 0%
    }

    @Test
    fun inconsistentPayloadWarningsFireStrictlyAboveFivePercent() {
        fun withInconsistent(count: Int): CaptureMetrics {
            val specs = (0 until 120).map { index ->
                Spec(
                    CaptureProtocol.TP_DP,
                    400.0 + index,
                    payload = if (index < count) {
                        layoutFor(CaptureProtocol.TP_DA).encode()
                    } else {
                        layoutFor(CaptureProtocol.TP_DP).encode()
                    },
                )
            }
            return analyze(session(specs))
        }

        val none = withInconsistent(0)
        assertEquals(120, none.presentedMain)
        assertEquals(0, none.exclusions.inconsistentPayload)
        assertEquals(120, none.exclusions.total)
        assertEquals(120, none.presentedMain - none.exclusions.inconsistentPayload)
        assertEquals(false, none.flags.inconsistentPayloadWarning)        // 0%

        val exactlyFive = withInconsistent(6)
        assertEquals(120, exactlyFive.presentedMain)
        assertEquals(6, exactlyFive.exclusions.inconsistentPayload)
        assertEquals(120, exactlyFive.exclusions.total)
        assertEquals(114, exactlyFive.presentedMain - exactlyFive.exclusions.inconsistentPayload)
        assertEquals(114, exactlyFive.cells.getValue(CaptureProtocol.TP_DP).accuracyEligible)
        assertEquals(false, exactlyFive.flags.inconsistentPayloadWarning) // exactly 5%

        val aboveFive = withInconsistent(7)
        assertEquals(120, aboveFive.presentedMain)
        assertEquals(7, aboveFive.exclusions.inconsistentPayload)
        assertEquals(120, aboveFive.exclusions.total)
        assertEquals(113, aboveFive.presentedMain - aboveFive.exclusions.inconsistentPayload)
        assertEquals(113, aboveFive.cells.getValue(CaptureProtocol.TP_DP).accuracyEligible)
        assertEquals(true, aboveFive.flags.inconsistentPayloadWarning)    // above 5%
    }

    @Test
    fun highRtExclusionFiresStrictlyAboveTwentyPercent() {
        fun withExcluded(count: Int): CaptureMetrics {
            val specs = (0 until 120).map { index ->
                if (index < count) {
                    Spec(CaptureProtocol.TP_DP, 150.0)
                } else {
                    Spec(CaptureProtocol.TP_DP, 400.0 + index)
                }
            }
            return analyze(session(specs))
        }
        assertEquals(false, withExcluded(24).flags.highRtExclusion)  // exactly 20%
        assertEquals(true, withExcluded(25).flags.highRtExclusion)
    }

    @Test
    fun accuracyFlagsUseTheirExactBoundaries() {
        fun accuracyFixture(correct: Int): CaptureMetrics {
            val specs = (0 until 120).map { index ->
                Spec(CaptureProtocol.TP_DP, 400.0 + index, correct = index < correct)
            }
            return analyze(session(specs))
        }
        assertEquals(false, accuracyFixture(72).flags.lowAccuracy)   // exactly 0.60
        assertEquals(true, accuracyFixture(71).flags.lowAccuracy)    // below 0.60
        assertNotNull(accuracyFixture(60).flags.chanceAccuracy)
        assertEquals(true, accuracyFixture(60).flags.chanceAccuracy) // 0.50 inside Wilson
        assertEquals(false, accuracyFixture(110).flags.chanceAccuracy)
    }

    @Test
    fun ceilingFlagsAreSeparateAndUseAtLeastNinetyFivePercent() {
        val specs = CaptureProtocol.CONDITIONS.flatMap { condition ->
            (0 until 30).map { index ->
                val correct = when (condition) {
                    CaptureProtocol.TP_DP -> index < 28   // 0.9333
                    else -> index < 30                    // 1.0
                }
                Spec(condition, 400.0 + index, correct = correct)
            }
        }
        val metrics = analyze(session(specs))
        assertEquals(false, metrics.flags.ceilingAccuracyTargetPresent)
        assertEquals(true, metrics.flags.ceilingAccuracyTargetAbsent)
        assertEquals(0.933333, metrics.cells.getValue(CaptureProtocol.TP_DP).accuracy!!, 1e-5)
    }

    @Test
    fun responseBiasFiresOutsideThirtyFiveToSixtyFive() {
        fun rate(present: Int): CaptureMetrics {
            val specs = (0 until 120).map { index ->
                if (index < present) {
                    Spec(CaptureProtocol.TP_DP, 400.0 + index)
                } else {
                    Spec(CaptureProtocol.TP_DP, 400.0 + index, correct = false)
                }
            }
            return analyze(session(specs))
        }
        assertEquals(false, rate(42).flags.responseBias)  // exactly 0.35
        assertEquals(true, rate(41).flags.responseBias)   // below
        assertEquals(false, rate(78).flags.responseBias)  // exactly 0.65
        assertEquals(true, rate(79).flags.responseBias)   // above
    }

    @Test
    fun droppedFramesFireStrictlyAboveTenPercent() {
        fun withDropped(count: Int): CaptureMetrics {
            val specs = (0 until 120).map { index ->
                Spec(CaptureProtocol.TP_DP, 400.0 + index, droppedFrames = if (index < count) 1 else 0)
            }
            return analyze(session(specs))
        }
        assertEquals(false, withDropped(12).flags.droppedFrames)  // exactly 10%
        assertEquals(true, withDropped(13).flags.droppedFrames)
    }

    @Test
    fun fastGuessingFiresOnEitherCondition() {
        fun fixture(rt: Double): CaptureMetrics = analyze(
            session((0 until 120).map { Spec(CaptureProtocol.TP_DP, rt) }),
        )
        assertEquals(true, fixture(299.0).flags.fastGuessing)   // median < 300
        assertEquals(false, fixture(300.0).flags.fastGuessing)  // exactly 300
        assertEquals(false, fixture(700.0).flags.fastGuessing)
    }

    @Test
    fun incompleteSessionUsesThePresentedCount() {
        val fullSession = analyze(
            session((0 until 120).map { Spec(CaptureProtocol.TP_DP, 400.0 + it) }),
        )
        assertEquals(false, fullSession.flags.incompleteSession)
        val short = analyze(session((0 until 119).map { Spec(CaptureProtocol.TP_DP, 400.0 + it) }))
        assertEquals(true, short.flags.incompleteSession)
    }

    @Test
    fun underpoweredCellFiresWhenAnyCellIsBelowTheGates() {
        val specs = full(
            rt = mapOf(
                CaptureProtocol.TP_DP to 500.0,
                CaptureProtocol.TP_DA to 400.0,
                CaptureProtocol.TA_DP to 480.0,
                CaptureProtocol.TA_DA to 390.0,
            ),
        )
        assertEquals(true, analyze(session(specs)).flags.underpoweredCell)
    }

    @Test
    fun protocolHashMismatchComparesTheSessionHash() {
        val specs = (0 until 120).map { Spec(CaptureProtocol.TP_DP, 400.0 + it) }
        assertEquals(false, analyze(session(specs)).flags.protocolHashMismatch)
        assertEquals(true, analyze(session(specs), sessionHash = "0".repeat(64)).flags.protocolHashMismatch)
    }

    @Test
    fun madRatioFloorUsesAStrictlyGreaterComparison() {
        fun ratio(daMadSpread: Double): Double? {
            // TP_DA RTs alternate around 400 by daMadSpread, so its MAD is exactly that spread.
            val daRts = (0 until 20).map { index -> 400.0 + if (index % 2 == 0) daMadSpread else -daMadSpread }
            val dpRts = (0 until 20).map { index -> 500.0 + if (index % 2 == 0) 20.0 else -20.0 }
            val specs = dpRts.map { Spec(CaptureProtocol.TP_DP, it) } + daRts.map { Spec(CaptureProtocol.TP_DA, it) }
            return analyze(session(specs)).relativeVariability
        }
        assertNull("MAD_TP_DA = 4.9 is below the floor", ratio(4.9))
        assertNull("MAD_TP_DA = 5.0 is at the floor, not above", ratio(5.0))
        assertEquals(20.0 / 5.1, ratio(5.1)!!, 1e-12)
    }

    @Test
    fun zeroMadOmitsTheVariabilityInterval() {
        val constant = (0 until 20).map { Spec(CaptureProtocol.TP_DP, 500.0) } +
            (0 until 20).map { Spec(CaptureProtocol.TP_DA, 400.0) }
        val metrics = analyze(session(constant))
        assertEquals(0.0, metrics.primaryVariabilityCost.point!!, 1e-12)
        assertNull("zero-MAD resamples omit the interval", metrics.primaryVariabilityCost.interval)
        assertTrue(metrics.diagnostics.contains("zero-mad-resample"))

        // Distinct values, so a resample almost never has MAD == 0 and the interval is defined.
        val varied = (0 until 20).map { index -> Spec(CaptureProtocol.TP_DP, 500.0 + index) } +
            (0 until 20).map { index -> Spec(CaptureProtocol.TP_DA, 400.0 + index * 10.0) }
        val variedMetrics = analyze(session(varied))
        assertTrue(variedMetrics.cells.getValue(CaptureProtocol.TP_DP).madMs!! > 0.0)
        assertNotNull("a small positive MAD reports the interval", variedMetrics.primaryVariabilityCost.interval)
    }

    // ------------------------------------------------------------------ P-24, P-25, P-27, P-28, P-29

    @Test
    fun contradictoryPayloadIsInconsistent() {
        val contradictory = layoutFor(CaptureProtocol.TP_DA).encode() // no distractor
        val metrics = analyze(
            session(listOf(Spec(CaptureProtocol.TP_DP, 400.0, payload = contradictory))),
        )
        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertEquals(0, metrics.cells.getValue(CaptureProtocol.TP_DP).validRtCount)
    }

    @Test
    fun decodableButInvalidPayloadIsInconsistent() {
        val layout = layoutFor(CaptureProtocol.TP_DP)
        // Two base items share a position: the payload decodes and its flags still match TP_DP,
        // but validate() returns a stable reason code.
        val duplicate = layout.copy(
            items = layout.items.mapIndexed { index, item ->
                if (index == 2) item.copy(x = layout.items[1].x, y = layout.items[1].y) else item
            },
        )
        assertEquals("position-duplicate", duplicate.validate())
        val metrics = analyze(
            session(listOf(Spec(CaptureProtocol.TP_DP, 400.0, payload = duplicate.encode()))),
        )
        assertEquals(1, metrics.presentedMain)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertEquals(0, metrics.exclusions.missingPayload)
        assertEquals(1, metrics.exclusions.total)
        assertEquals(0, metrics.cells.getValue(CaptureProtocol.TP_DP).accuracyEligible)
        assertEquals(0, metrics.cells.getValue(CaptureProtocol.TP_DP).validRtCount)
        assertTrue(metrics.diagnostics.contains("payload-invalid:trial=0:position-duplicate"))
    }

    @Test
    fun unknownConditionWithValidPayloadIsInconsistent() {
        val metrics = analyze(
            session(listOf(Spec("BOGUS", 400.0, payload = layoutFor(CaptureProtocol.TP_DP).encode()))),
        )
        assertEquals(1, metrics.presentedMain)
        assertEquals(1, metrics.exclusions.inconsistentPayload)
        assertEquals(0, metrics.exclusions.missingPayload)
        assertEquals(1, metrics.exclusions.total)
        assertEquals(0, metrics.cells.values.sumOf { it.accuracyEligible })
        assertEquals(0, metrics.cells.values.sumOf { it.validRtCount })
        assertNull(metrics.overallAccuracy)
        assertEquals(true, metrics.flags.inconsistentPayloadWarning)
    }

    @Test
    fun unknownConditionWithEmptyOrUndecodablePayloadStaysInconsistent() {
        listOf("", "torn").forEach { payload ->
            val metrics = analyze(
                session(listOf(Spec("BOGUS", 400.0, payload = payload))),
            )
            assertEquals("payload=$payload", 1, metrics.presentedMain)
            assertEquals("payload=$payload", 1, metrics.exclusions.inconsistentPayload)
            assertEquals("payload=$payload", 0, metrics.exclusions.missingPayload)
            assertEquals("payload=$payload", 1, metrics.exclusions.total)
            assertEquals("payload=$payload", 0, metrics.cells.values.sumOf { it.accuracyEligible })
            assertEquals("payload=$payload", 0, metrics.cells.values.sumOf { it.validRtCount })
        }
    }

    @Test
    fun unknownConditionContributesToDroppedFramesNumerator() {
        fun fixture(unknownCount: Int, knownCount: Int): CaptureMetrics {
            val unknown = (0 until unknownCount).map {
                Spec(
                    "BOGUS",
                    400.0,
                    payload = layoutFor(CaptureProtocol.TP_DP).encode(),
                    droppedFrames = 1,
                )
            }
            val known = (0 until knownCount).map { Spec(CaptureProtocol.TP_DP, 400.0) }
            return analyze(session(unknown + known))
        }

        val atTen = fixture(unknownCount = 1, knownCount = 9)
        assertEquals(10, atTen.presentedMain)
        assertEquals(1, atTen.exclusions.inconsistentPayload)
        assertEquals(10, atTen.exclusions.total)
        assertEquals(false, atTen.flags.droppedFrames) // 1/10 = 10%, not strictly above

        val aboveTen = fixture(unknownCount = 2, knownCount = 9)
        assertEquals(11, aboveTen.presentedMain)
        assertEquals(2, aboveTen.exclusions.inconsistentPayload)
        assertEquals(11, aboveTen.exclusions.total)
        assertEquals(true, aboveTen.flags.droppedFrames) // 2/11 > 10%
    }

    @Test
    fun emptyInputReturnsAnEmptyValidResult() {
        val metrics = analyze(emptyList())
        assertEquals(0, metrics.presentedMain)
        assertTrue(metrics.insufficientData)
        assertNull(metrics.overallAccuracy)
        assertNull(metrics.primaryRtCost.point)
        assertEquals(0, metrics.exclusions.total)
        // Absent denominators must read "not evaluated", never false.
        assertNull(metrics.flags.missingPayloadWarning)
        assertNull(metrics.flags.lowAccuracy)
        assertNull(metrics.flags.chanceAccuracy)
        assertNull(metrics.flags.responseBias)
    }

    @Test
    fun oneHourReactionTimeStaysInTheValidSet() {
        val specs = (0 until 20).map { Spec(CaptureProtocol.TP_DP, 3_600_000.0) }
        val cell = analyze(session(specs)).cells.getValue(CaptureProtocol.TP_DP)
        assertEquals(20, cell.validRtCount)
        assertEquals(3_600_000.0, cell.medianRtMs!!, 1e-9)
        assertEquals(0, analyze(session(specs)).exclusions.tooFast)
    }

    @Test
    fun classificationPrecedenceIsIncorrectThenInvalidThenTooFast() {
        val specs = listOf(
            Spec(CaptureProtocol.TP_DP, 150.0, correct = false),                  // incorrect wins
            Spec(CaptureProtocol.TP_DP, 100.0, correct = false, validity = ResponseValidity.INVALID),
        )
        val metrics = analyze(session(specs))
        // incorrect+tooFast -> incorrect; invalid+incorrect -> invalid.
        assertEquals(1, metrics.exclusions.incorrect)
        assertEquals(1, metrics.exclusions.invalid)
        assertEquals(0, metrics.exclusions.tooFast)

        val fastButCorrect = analyze(session(listOf(Spec(CaptureProtocol.TP_DP, 199.0))))
        assertEquals(1, fastButCorrect.exclusions.tooFast)
    }

    @Test
    fun speedAccuracyTradeoffFiresOnDivergingSigns() {
        // 20 valid DP + 2 incorrect DP, 20 valid DA: DP is faster but less accurate, so the two
        // costs diverge and the caution must fire.
        val diverging = (0 until 20).map { Spec(CaptureProtocol.TP_DP, 400.0 + it) } +
            (0 until 2).map { Spec(CaptureProtocol.TP_DP, 450.0 + it, correct = false) } +
            (0 until 20).map { Spec(CaptureProtocol.TP_DA, 500.0 + it) }
        val tradeoff = analyze(session(diverging))
        assertTrue("RT cost must be negative", tradeoff.primaryRtCost.point!! < 0.0)
        assertTrue("accuracy cost must be positive", tradeoff.primaryAccuracyCost.point!! > 0.05)
        assertEquals(true, tradeoff.flags.speedAccuracyTradeoff)

        // Same direction on both costs: no trade-off caution.
        val aligned = (0 until 20).map { Spec(CaptureProtocol.TP_DP, 500.0 + it) } +
            (0 until 20).map { Spec(CaptureProtocol.TP_DA, 400.0 + it) }
        assertEquals(false, analyze(session(aligned)).flags.speedAccuracyTradeoff)
    }

    // ------------------------------------------------------------------ P-26, P-32, P-33

    @Test
    fun metricsExposeNoForbiddenConstruct() {
        val forbidden = listOf("dprime", "criterion", "composite", "percentile", "pvalue", "cowan", "capacity")
        val fields = CaptureMetrics::class.java.declaredFields.map { it.name.lowercase() }
        for (name in fields) {
            assertTrue("forbidden metric exposed: $name", forbidden.none { name.contains(it) })
        }
        val numbers = CaptureMetrics::class.java.declaredFields.map { it.name }
        assertTrue(numbers.none { it.contains("tooSlow") })
    }

    @Test
    fun zeroDenominatorFlagsAreAbsentNotFalse() {
        val metrics = analyze(emptyList())
        assertEquals(0, metrics.presentedMain)
        assertEquals(0, metrics.exclusions.total)
        assertEquals(0, metrics.exclusions.inconsistentPayload)
        assertEquals(0, metrics.exclusions.missingPayload)
        assertEquals(0, metrics.exclusions.invalid)
        assertEquals(0, metrics.exclusions.incorrect)
        assertEquals(0, metrics.exclusions.tooFast)
        assertEquals(0, metrics.exclusions.validRt)
        assertNull(metrics.flags.missingPayloadWarning)
        assertNull(metrics.flags.inconsistentPayloadWarning)
        assertNull(metrics.flags.highRtExclusion)
        assertNull(metrics.flags.droppedFrames)
        assertNull(metrics.flags.fastGuessing)
        assertNull(metrics.flags.ceilingAccuracyTargetPresent)
        assertTrue(metrics.flags.notEvaluatedCount > 0)
        // With no data, `underpoweredCell` and `incompleteSession` do fire: they are defined on
        // counts, not on a denominator. No metric flag may fire.
        assertEquals(2, metrics.flags.raisedCount)
        assertEquals(true, metrics.flags.underpoweredCell)
        assertEquals(true, metrics.flags.incompleteSession)
    }

    @Test
    fun analysisNeverReadsTheUpperCutoffOrClassifiesTooSlow() {
        val source = File("src/main/kotlin/com/observer/experiments/capture/CaptureAnalysis.kt")
        assertTrue("analysis source not found at ${source.absolutePath}", source.isFile)
        val text = source.readText()
        assertFalse("analysis reads reactionTimeMaxMs", text.contains("reactionTimeMaxMs"))
        assertFalse("analysis mentions tooSlow", text.contains("tooSlow"))
        assertEquals(
            CaptureProtocol.NO_UPPER_RT_CUTOFF,
            protocol.scoring.reactionTimeMaxMs,
            0.0,
        )
        assertTrue(CaptureProtocol.NO_UPPER_RT_CUTOFF == Double.MAX_VALUE)
    }

    // ------------------------------------------------------------------ S-07

    /**
     * S-07 — D14 behavioural proof across the real chain. A correct one-hour RT is submitted
     * through `ExperimentEngine`, stored by `confirmAdvance`, and analysed by `CaptureAnalysis`.
     * It must stay in `R_c`: there is no upper cutoff, so the cell's valid-RT count and median
     * include it (plan §10.2, §13.1).
     */
    @Test
    fun `S-07 a one hour correct RT survives submit storage and analysis`() {
        val trials = CaptureTrialGenerator().generate(protocol, 2026L)
        val engine = ExperimentEngine(
            protocol = protocol,
            trials = trials,
            clock = object : MonoClock {
                override fun nowNanos(): Long = 0L
            },
            sessionId = SessionId("s-07"),
        )
        assertTrue(engine.start())
        assertTrue(engine.beginPractice())

        var presentedAt = 1_000_000_000L
        var mainTrials = 0
        var guard = 0
        while (engine.state != ExperimentState.COMPLETED) {
            check(guard++ < 200) { "engine did not complete: ${engine.state}" }
            if (engine.state == ExperimentState.READY) {
                assertTrue(engine.startMain())
                continue
            }
            val trial = engine.currentTrial ?: error("state ${engine.state} has no current trial")
            val responseMs = if (trial.block == TrialBlock.MAIN) ONE_HOUR_MS else 400L
            val presented = engine.present(presentedAt)!!
            val result = engine.submit(
                trial.correctAnswer,
                presented + responseMs * 1_000_000L,
            )
            assertTrue(result is SubmitResult.Accepted)
            if (trial.block == TrialBlock.MAIN) {
                mainTrials++
                val response = (result as SubmitResult.Accepted).response
                assertEquals(ONE_HOUR_MS.toDouble(), response.reactionTimeMs!!, 1e-9)
                assertEquals(presented, response.presentedAtNanos)
                assertEquals(presented + ONE_HOUR_MS * 1_000_000L, response.respondedAtNanos)
            }
            assertTrue(engine.confirmAdvance())
            presentedAt += 2 * ONE_HOUR_MS * 1_000_000L
        }
        assertEquals(ExperimentState.COMPLETED, engine.state)
        assertEquals(120, mainTrials)
        assertEquals(140, engine.responses.size)

        // The stored payload is the capture layout on every main trial, and it still agrees with
        // the recorded condition: nothing in the chain drops or rewrites it.
        val storedMain = engine.responses.filter { it.block == TrialBlock.MAIN }
        assertEquals(120, storedMain.size)
        storedMain.forEach { response ->
            assertEquals(ONE_HOUR_MS.toDouble(), response.reactionTimeMs!!, 1e-9)
            val layout = CaptureLayout.decode(response.stimulusPayload)
            assertNotNull("payload must decode: ${response.trialIndex}", layout)
            assertNull("payload must validate: ${response.trialIndex}", layout!!.validate())
            assertEquals(
                response.condition,
                CaptureProtocol.conditionOf(layout.targetPresent, layout.distractorPresent),
            )
        }

        val metrics = CaptureAnalysis.analyze(engine.responses, protocol, hash)
        assertEquals(120, metrics.presentedMain)
        assertEquals(120, metrics.exclusions.validRt)
        assertEquals(0, metrics.exclusions.tooFast)
        assertEquals(0, metrics.exclusions.invalid)
        assertEquals(0, metrics.exclusions.incorrect)
        assertEquals(0, metrics.exclusions.missingPayload)
        assertEquals(0, metrics.exclusions.inconsistentPayload)
        assertEquals(ONE_HOUR_MS.toDouble(), metrics.overallMedianRtMs!!, 1e-9)
        CaptureProtocol.CONDITIONS.forEach { condition ->
            val cell = metrics.cells.getValue(condition)
            assertEquals(30, cell.presented)
            assertEquals(30, cell.validRtCount)
            assertEquals(ONE_HOUR_MS.toDouble(), cell.medianRtMs!!, 1e-9)
        }
        assertEquals(false, metrics.flags.incompleteSession)
        assertEquals(false, metrics.flags.highRtExclusion)
    }

    private companion object {
        /** One hour, in whole milliseconds — the RT D14 forbids excluding. */
        const val ONE_HOUR_MS = 3_600_000L
    }
}
