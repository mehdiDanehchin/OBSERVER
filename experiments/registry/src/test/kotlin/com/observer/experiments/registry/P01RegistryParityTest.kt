package com.observer.experiments.registry

import com.observer.core.experiment.ExperimentEngine
import com.observer.core.model.MonoClock
import com.observer.core.model.SessionId
import com.observer.core.protocol.ProtocolHasher
import com.observer.experiments.stroop.StroopAnalysis
import com.observer.experiments.stroop.StroopProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

private class SteppingClock : MonoClock {
    private var now = 1_000_000_000L
    override fun nowNanos(): Long = now
    fun advance(nanos: Long) {
        now += nanos
    }
}

/**
 * P01 must behave the same whether the app asks the registry or the Stroop module.
 * The comparison covers protocol identity, generated trials, reaction times and scoring.
 */
class P01RegistryParityTest {

    private val registry = ObserverExperiments.default()

    @Test
    fun protocolIdentityIsUnchanged() {
        val registered = registry.require("P01", "1.0.0").protocol
        assertEquals(StroopProtocol.protocol, registered)
        assertEquals(StroopProtocol.protocol.protocolHash, registered.protocolHash)
        assertEquals(ProtocolHasher.legacyHashFor(registered), registered.protocolHash.value)
    }

    @Test
    fun generatedTrialsAreIdenticalForSeveralSeeds() {
        val entry = registry.require("P01")
        val direct = com.observer.experiments.stroop.StroopTrialGenerator()
        for (seed in listOf(0L, 1L, 42L, -7L, Long.MAX_VALUE, Long.MIN_VALUE)) {
            assertEquals(
                "seed $seed",
                direct.generate(StroopProtocol.protocol, seed),
                entry.generator.generate(entry.protocol, seed),
            )
        }
    }

    @Test
    fun scoringIsIdenticalForTheSameResponses() {
        val entry = registry.require("P01")
        val clock = SteppingClock()
        val engine = ExperimentEngine(
            protocol = entry.protocol,
            trials = entry.generator.generate(entry.protocol, seed = 2026),
            clock = clock,
            sessionId = SessionId("parity"),
        )
        engine.start()
        engine.beginPractice()
        // Play every trial with an answer that depends on the condition.
        while (engine.state != com.observer.core.experiment.ExperimentState.COMPLETED) {
            if (engine.state == com.observer.core.experiment.ExperimentState.READY) {
                engine.startMain()
                continue
            }
            val trial = engine.currentTrial ?: break
            engine.present(clock.nowNanos())
            val answer = if (trial.condition == StroopProtocol.CONGRUENT) {
                trial.correctAnswer
            } else if (trial.correctAnswer == "RED") "BLUE" else "RED"
            clock.advance(350_000_000L)
            engine.submit(answer, clock.nowNanos())
            engine.confirmAdvance()
        }
        val viaRegistry = StroopAnalysis.analyze(engine.responses, entry.protocol)
        val direct = StroopAnalysis.analyze(engine.responses, StroopProtocol.protocol)
        assertEquals(direct, viaRegistry)
        assertEquals(140, engine.responses.size)
    }

    @Test
    fun missingExperimentIsRejected() {
        assertThrows(NoSuchElementException::class.java) { registry.require("P99") }
    }

    @Test
    fun unsupportedVersionIsRejected() {
        assertThrows(NoSuchElementException::class.java) { registry.require("P01", "9.9.9") }
    }
}
