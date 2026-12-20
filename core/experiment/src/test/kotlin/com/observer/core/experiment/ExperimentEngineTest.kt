package com.observer.core.experiment

import com.observer.core.model.CognitiveDomain
import com.observer.core.model.CaptureItem
import com.observer.core.model.CaptureLayout
import com.observer.core.model.CaptureRole
import com.observer.core.model.CaptureShape
import com.observer.core.model.ChangeDetectionItem
import com.observer.core.model.ChangeDetectionLayout
import com.observer.core.model.DesignSpec
import com.observer.core.model.ExperimentId
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.InkColor
import com.observer.core.model.MonoClock
import com.observer.core.model.ProtocolHash
import com.observer.core.model.ProtocolVersion
import com.observer.core.model.ScientificDossier
import com.observer.core.model.ScientificSource
import com.observer.core.model.ScoringPolicy
import com.observer.core.model.ScoringVersion
import com.observer.core.model.SessionId
import com.observer.core.model.Stimulus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import com.observer.core.model.TrialSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeClock(var now: Long = 1_000_000_000L) : MonoClock {
    override fun nowNanos(): Long = now
}

private fun testProtocol() = ExperimentProtocol(
    schemaVersion = 1,
    experimentId = ExperimentId("TEST"),
    protocolVersion = ProtocolVersion("1"),
    domain = CognitiveDomain.PERCEPTION,
    titleFa = "آزمون",
    titleEn = "Test",
    language = "fa-IR",
    design = DesignSpec(
        practiceTrialCount = 2,
        readinessTrialCount = 1,
        mainTrialCount = 4,
        conditionCounts = mapOf("A" to 2, "B" to 2),
        maxConsecutiveSameCondition = 3,
    ),
    scoring = ScoringPolicy(ScoringVersion("1"), 150.0, 3000.0, 1, 100, 0.95),
    dossier = ScientificDossier(
        construct = "c",
        operationalDefinition = "o",
        theoreticalBasis = "t",
        primaryReference = ScientificSource("ref"),
        secondaryReferences = emptyList(),
        knownReliability = "r",
        knownValidity = "v",
        limitations = listOf("l"),
        targetPopulation = "adults",
    ),
    protocolHash = ProtocolHash("hash"),
)

private fun trial(index: Int, block: TrialBlock, condition: String) = TrialSpec(
    index = index,
    block = block,
    condition = condition,
    stimulus = Stimulus("قرمز", InkColor.RED),
    correctAnswer = "RED",
)

private fun testTrials(): List<TrialSpec> = listOf(
    trial(0, TrialBlock.PRACTICE, "A"),
    trial(1, TrialBlock.PRACTICE, "B"),
    trial(2, TrialBlock.READINESS, "A"),
    trial(3, TrialBlock.MAIN, "A"),
    trial(4, TrialBlock.MAIN, "B"),
    trial(5, TrialBlock.MAIN, "A"),
    trial(6, TrialBlock.MAIN, "B"),
)

/** A valid nine-item capture array: diamond target at (0,0), circle distractor at (3,1). */
private fun captureLayout(): CaptureLayout {
    fun item(column: Int, row: Int, shape: CaptureShape, role: CaptureRole) = CaptureItem(
        x = (column + 0.5f) / 6f,
        y = (row + 0.5f) / 4f,
        shape = shape,
        role = role,
    )
    return CaptureLayout(
        setSize = 9,
        targetPresent = true,
        distractorPresent = true,
        backgroundColor = 0xFF0B0F14.toInt(),
        baseColor = 0xFF3B82F6.toInt(),
        distractorColor = 0xFFE5484D.toInt(),
        items = listOf(
            item(0, 0, CaptureShape.DIAMOND, CaptureRole.TARGET),
            item(3, 1, CaptureShape.CIRCLE, CaptureRole.DISTRACTOR),
            item(1, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(2, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(4, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(5, 0, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(0, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(1, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
            item(2, 1, CaptureShape.CIRCLE, CaptureRole.BASE),
        ),
    )
}

class ExperimentEngineTest {

    private fun engine(clock: FakeClock = FakeClock()) = ExperimentEngine(
        protocol = testProtocol(),
        trials = testTrials(),
        clock = clock,
        sessionId = SessionId("session-1"),
    )

    @Test
    fun `state machine follows practice readiness ready running completed`() {
        val engine = engine()
        assertEquals(ExperimentState.IDLE, engine.state)
        assertTrue(engine.start())
        assertEquals(ExperimentState.INSTRUCTIONS, engine.state)
        assertTrue(engine.beginPractice())
        assertEquals(ExperimentState.PRACTICE, engine.state)
        assertEquals(0, engine.currentTrial?.index)

        playBlock(engine)
        assertEquals(ExperimentState.READINESS, engine.state)
        playBlock(engine)
        assertEquals(ExperimentState.READY, engine.state)
        assertNull(engine.currentTrial)
        assertTrue(engine.startMain())
        assertEquals(ExperimentState.RUNNING, engine.state)
        playBlock(engine)
        assertEquals(ExperimentState.COMPLETED, engine.state)
        assertEquals(7, engine.responses.size)
    }

    @Test
    fun `abort is accepted while instructions are showing`() {
        val engine = engine()
        assertEquals(ExperimentState.IDLE, engine.state)
        assertFalse(engine.abort("before-start"))
        assertTrue(engine.start())
        assertEquals(ExperimentState.INSTRUCTIONS, engine.state)
        assertTrue(engine.abort("user-abort"))
        assertEquals(ExperimentState.ABORTED, engine.state)
        assertNull(engine.currentTrial)
        assertFalse(engine.startMain())
    }

    @Test
    fun `reaction time is monotonic difference in milliseconds`() {
        val clock = FakeClock(1_000_000_000L)
        val engine = engine(clock)
        engine.start()
        engine.beginPractice()
        val presented = engine.present()
        assertEquals(1_000_000_000L, presented)
        val result = engine.submit("RED", 1_450_000_000L)
        val response = (result as SubmitResult.Accepted).response
        assertEquals(450.0, response.reactionTimeMs!!, 1e-9)
        assertTrue(response.isCorrect)
        assertFalse(response.presentedAtNanos == response.respondedAtNanos)
    }

    @Test
    fun `duplicate submission is rejected and advance needs explicit confirmation`() {
        val engine = engine()
        engine.start()
        engine.beginPractice()
        engine.present(1_000_000_000L)
        assertTrue(engine.submit("RED", 1_100_000_000L) is SubmitResult.Accepted)
        assertTrue(engine.submit("RED", 1_200_000_000L) is SubmitResult.DuplicateSubmission)
        assertEquals(0, engine.currentTrial?.index)
        assertTrue(engine.confirmAdvance())
        assertEquals(1, engine.currentTrial?.index)
        assertEquals(1, engine.responses.size)
    }

    @Test
    fun `submit without presentation is rejected`() {
        val engine = engine()
        engine.start()
        engine.beginPractice()
        assertFalse(engine.isStimulusPresented)
        assertTrue(engine.submit("RED") is SubmitResult.StimulusNotPresented)
        engine.present()
        assertTrue(engine.isStimulusPresented)
        assertTrue(engine.submit("") is SubmitResult.EmptyAnswer)
    }

    @Test
    fun `pause and resume re-present the same trial`() {
        val engine = engine()
        engine.start()
        engine.beginPractice()
        playBlock(engine)
        playBlock(engine)
        engine.startMain()
        val runningTrial = engine.currentTrial?.index
        engine.present(1_000_000_000L)
        assertTrue(engine.pause())
        assertEquals(ExperimentState.PAUSED, engine.state)
        assertNull(engine.present(2_000_000_000L))
        assertTrue(engine.resume())
        assertEquals(ExperimentState.READY, engine.state)
        assertTrue(engine.resumeRunning())
        assertEquals(ExperimentState.RUNNING, engine.state)
        assertEquals(runningTrial, engine.currentTrial?.index)
    }

    @Test
    fun `pause works in the practice block and returns to practice`() {
        val engine = engine()
        engine.start()
        engine.beginPractice()
        engine.present(1_000_000_000L)
        assertTrue(engine.pause())
        assertEquals(ExperimentState.PAUSED, engine.state)
        assertTrue(engine.resume())
        assertTrue(engine.resumeRunning())
        assertEquals(ExperimentState.PRACTICE, engine.state)
        assertEquals(0, engine.currentTrial?.index)
    }

    @Test
    fun `restore replays persisted responses without creating new ones`() {
        val engine = engine()
        engine.start()
        engine.beginPractice()
        engine.present(1_000_000_000L)
        val response = (engine.submit("RED", 1_200_000_000L) as SubmitResult.Accepted).response
        engine.confirmAdvance()
        engine.present(2_000_000_000L)
        val second = (engine.submit("RED", 2_200_000_000L) as SubmitResult.Accepted).response
        engine.confirmAdvance()

        val clock = FakeClock(3_000_000_000L)
        val restored = ExperimentEngine(testProtocol(), testTrials(), clock, SessionId("session-1"))
        assertTrue(restored.restore(listOf(response, second)))
        assertEquals(2, restored.responses.size)
        assertEquals(ExperimentState.READINESS, restored.state)
        assertEquals(2, restored.currentTrial?.index)
    }

    @Test
    fun `invalid trial sequence fails the engine`() {
        val engine = ExperimentEngine(
            protocol = testProtocol(),
            trials = testTrials().dropLast(1),
            clock = FakeClock(),
            sessionId = SessionId("s"),
        )
        assertFalse(engine.start())
        assertEquals(ExperimentState.FAILED, engine.state)
    }

    private fun playBlock(engine: ExperimentEngine) {
        val block = engine.currentTrial?.block ?: return
        var guard = 0
        while (engine.currentTrial?.block == block && guard++ < 100) {
            val presented = engine.present()
            val answered = engine.submit("RED", (presented ?: 0L) + 400_000_000L)
            assertTrue(answered is SubmitResult.Accepted)
            engine.confirmAdvance()
        }
    }

    @Test
    fun `change detection stimulus is persisted and the plain stimulus stays empty`() {
        val layout = ChangeDetectionLayout(
            setSize = 4,
            changed = false,
            changeIndex = -1,
            sample = List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
            test = List(4) { ChangeDetectionItem(it * 0.1f, 0.5f, it) },
        )
        val withLayout = TrialSpec(
            index = 0,
            block = TrialBlock.PRACTICE,
            condition = "A",
            stimulus = Stimulus("", InkColor.RED, changeDetection = layout),
            correctAnswer = "UNCHANGED",
        )
        val plain = withLayout.copy(index = 1, stimulus = Stimulus("", InkColor.RED))
        // The engine validates that the trial list matches the protocol's block counts.
        val base = testProtocol()
        val protocol = base.copy(
            design = base.design.copy(
                practiceTrialCount = 2,
                readinessTrialCount = 0,
                mainTrialCount = 0,
                conditionCounts = emptyMap(),
            ),
        )
        val engine = ExperimentEngine(
            protocol,
            listOf(withLayout, plain),
            FakeClock(),
            SessionId("session-payload"),
        )
        assertTrue(engine.start())
        assertTrue(engine.beginPractice())

        val firstPresented = engine.present(1_000_000_000L)!!
        val first = engine.submit("UNCHANGED", firstPresented + 400_000_000L)
        val firstResponse = (first as SubmitResult.Accepted).response
        assertTrue(firstResponse.stimulusPayload.startsWith("v2|size=4|"))
        assertEquals(layout, ChangeDetectionLayout.decode(firstResponse.stimulusPayload))
        engine.confirmAdvance()

        val secondPresented = engine.present(2_000_000_000L)!!
        val second = engine.submit("UNCHANGED", secondPresented + 400_000_000L)
        val secondResponse = (second as SubmitResult.Accepted).response
        assertEquals("", secondResponse.stimulusPayload)
    }

    /**
     * S-01 — the P05 branch of the payload chain (protocol §14.3, plan §10.2). A capture trial
     * submitted through the engine must store the encoded layout, and decoding it must reproduce
     * every field. A dropped, rebuilt or partially copied payload would make the trial
     * `missingPayload` in analysis and no capture metric could be verified.
     */
    @Test
    fun `S-01 p05 capture trial stores a non-empty decodable valid payload`() {
        val layout = captureLayout()
        val trial = TrialSpec(
            index = 0,
            block = TrialBlock.PRACTICE,
            condition = "TP_DP",
            stimulus = Stimulus("", InkColor.RED, capture = layout),
            correctAnswer = "PRESENT",
        )
        val stored = playOnlyPracticeTrial(trial, "PRESENT", "s-01")

        assertTrue(stored.stimulusPayload.isNotEmpty())
        assertEquals(layout.encode(), stored.stimulusPayload)

        val decoded = CaptureLayout.decode(stored.stimulusPayload)
        assertNotNull(decoded)
        assertNull(decoded!!.validate())
        assertEquals(layout.setSize, decoded.setSize)
        assertEquals(layout.targetPresent, decoded.targetPresent)
        assertEquals(layout.distractorPresent, decoded.distractorPresent)
        assertEquals(layout.backgroundColor, decoded.backgroundColor)
        assertEquals(layout.baseColor, decoded.baseColor)
        assertEquals(layout.distractorColor, decoded.distractorColor)
        assertEquals(9, decoded.items.size)
        assertEquals(CaptureShape.DIAMOND, decoded.items.single { it.role == CaptureRole.TARGET }.shape)
        assertEquals(CaptureShape.CIRCLE, decoded.items.single { it.role == CaptureRole.DISTRACTOR }.shape)
        // Coordinates are quantised to four decimals by the v1 payload, so they round-trip within
        // 1e-3; shape and role are exact.
        layout.items.zip(decoded.items).forEach { (want, got) ->
            assertEquals(want.x, got.x, 1e-3f)
            assertEquals(want.y, got.y, 1e-3f)
            assertEquals(want.shape, got.shape)
            assertEquals(want.role, got.role)
        }
    }

    /**
     * S-02 — a stimulus that carries no layout of any kind still stores the empty payload.
     * Adding the capture branch must not turn an unverifiable trial into a fabricated one.
     */
    @Test
    fun `S-02 a stimulus without a layout still stores an empty payload`() {
        val trial = TrialSpec(
            index = 0,
            block = TrialBlock.PRACTICE,
            condition = "A",
            stimulus = Stimulus("قرمز", InkColor.RED),
            correctAnswer = "RED",
        )
        val stored = playOnlyPracticeTrial(trial, "RED", "s-02")

        assertEquals("", stored.stimulusPayload)
        assertNull(CaptureLayout.decode(stored.stimulusPayload))
    }

    /**
     * Runs one practice trial of a one-practice-trial protocol through submit and confirms the
     * advance, so the assertion is made on the stored response, not on the pending one.
     */
    private fun playOnlyPracticeTrial(trial: TrialSpec, answer: String, sessionId: String): TrialResponse {
        val base = testProtocol()
        val protocol = base.copy(
            design = base.design.copy(
                practiceTrialCount = 1,
                readinessTrialCount = 0,
                mainTrialCount = 0,
                conditionCounts = emptyMap(),
            ),
        )
        val engine = ExperimentEngine(protocol, listOf(trial), FakeClock(), SessionId(sessionId))
        assertTrue(engine.start())
        assertTrue(engine.beginPractice())
        val presented = engine.present(1_000_000_000L)!!
        assertTrue(engine.submit(answer, presented + 400_000_000L) is SubmitResult.Accepted)
        assertTrue(engine.confirmAdvance())
        assertEquals(1, engine.responses.size)
        return engine.responses.single()
    }
}
