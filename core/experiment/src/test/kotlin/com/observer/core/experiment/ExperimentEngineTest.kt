package com.observer.core.experiment

import com.observer.core.model.CognitiveDomain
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
        assertTrue(engine.submit("RED") is SubmitResult.StimulusNotPresented)
        engine.present()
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
}
