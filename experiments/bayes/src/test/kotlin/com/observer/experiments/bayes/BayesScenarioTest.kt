package com.observer.experiments.bayes

import com.observer.core.model.BayesPayload
import com.observer.core.model.BayesTrial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Scenario catalogue, derivation and payload integrity for R02. */
class BayesScenarioTest {

    private val all = BayesScenarios.practice + BayesScenarios.readiness + BayesScenarios.mainPool

    @Test
    fun `the catalogue has unique slugs and positive versions`() {
        assertEquals(all.size, all.map { it.id }.distinct().size)
        assertTrue(all.all { it.version >= 1 })
        assertEquals(12, all.size)
    }

    @Test
    fun `every scenario carries two evidence items and both languages`() {
        for (scenario in all) {
            assertEquals(scenario.id, 2, scenario.evidence.size)
            assertTrue(scenario.hypothesisFa.isNotBlank() && scenario.hypothesisEn.isNotBlank())
            assertTrue(scenario.alternativeFa.isNotBlank() && scenario.alternativeEn.isNotBlank())
            assertTrue(scenario.contextFa.isNotBlank() && scenario.contextEn.isNotBlank())
            assertTrue(scenario.sources.isNotEmpty())
        }
    }

    @Test
    fun `the three families are populated as declared`() {
        assertEquals(3, BayesScenarios.mainPool.count { it.family == BayesTrial.FAMILY_INCREASING })
        assertEquals(3, BayesScenarios.mainPool.count { it.family == BayesTrial.FAMILY_DECREASING })
        assertEquals(3, BayesScenarios.mainPool.count { it.family == BayesTrial.FAMILY_MIXED })
        assertEquals(BayesTrial.FAMILY_INCREASING, BayesScenarios.practice[0].family)
        assertEquals(BayesTrial.FAMILY_DECREASING, BayesScenarios.practice[1].family)
        assertEquals(BayesTrial.FAMILY_MIXED, BayesScenarios.readiness.single().family)
    }

    @Test
    fun `family membership agrees with the direction of every item`() {
        for (scenario in all) {
            val directions = scenario.evidence.map { it.direction }
            when (scenario.family) {
                BayesTrial.FAMILY_INCREASING -> assertTrue(directions.all { it > 0 })
                BayesTrial.FAMILY_DECREASING -> assertTrue(directions.all { it < 0 })
                BayesTrial.FAMILY_MIXED -> {
                    assertTrue(directions.any { it > 0 })
                    assertTrue(directions.any { it < 0 })
                    assertTrue(directions.zipWithNext().any { (a, b) -> a != b })
                }
            }
        }
    }

    @Test
    fun `the normative path is derived from the same calculation engine`() {
        for (scenario in all) {
            assertEquals(
                BayesMath.posteriorPath(scenario.prior, scenario.evidence),
                scenario.posteriorPath,
            )
            assertEquals(scenario.posteriorPath.map(BayesMath::percent), scenario.posteriorPercents)
            assertTrue(scenario.posteriorPercents.all { it in 5..95 })
        }
    }

    @Test
    fun `a step carries only the evidence revealed so far`() {
        val scenario = BayesScenarios.mainPool.first()
        val first = scenario.trial(1)
        assertEquals(1, first.evidence.size)
        assertEquals(scenario.evidence.first(), first.evidence.first())
        assertEquals(scenario.posteriorPercents[0], BayesMath.percent(first.normativeProbability))

        val second = scenario.trial(2)
        assertEquals(2, second.evidence.size)
        assertEquals(scenario.evidence, second.evidence)
        assertEquals(scenario.posteriorPercents[1], BayesMath.percent(second.normativeProbability))
    }

    @Test
    fun `trial labels and context are localized`() {
        val scenario = all.first()
        assertEquals(scenario.hypothesisFa, scenario.trial(1).hypothesis("fa"))
        assertEquals(scenario.hypothesisEn, scenario.trial(1).hypothesis("en"))
        assertEquals(scenario.alternativeEn, scenario.trial(1).alternative("en"))
        assertEquals(scenario.contextFa, scenario.trial(1).context("fa"))
    }

    @Test
    fun `out-of-range steps are rejected`() {
        val scenario = BayesScenarios.mainPool.first()
        assertThrows(IllegalArgumentException::class.java) { scenario.trial(0) }
        assertThrows(IllegalArgumentException::class.java) { scenario.trial(3) }
    }

    @Test
    fun `payload round-trips at both steps`() {
        for (scenario in all) {
            for (step in 1..scenario.evidence.size) {
                val trial = scenario.trial(step)
                val decoded = BayesPayload.decode(trial.payload().encode())
                assertNotNull("$scenario step $step did not decode", decoded)
                assertEquals(trial.scenarioId, decoded!!.scenarioId)
                assertEquals(trial.scenarioVersion, decoded.scenarioVersion)
                assertEquals(trial.family, decoded.family)
                assertEquals(trial.stepIndex, decoded.stepIndex)
                assertEquals(trial.totalSteps, decoded.totalSteps)
                assertEquals(trial.prior, decoded.prior, 1e-9)
                assertEquals(trial.evidence.size, decoded.evidence.size)
                for (index in trial.evidence.indices) {
                    assertEquals(
                        trial.evidence[index].givenHypothesis,
                        decoded.evidence[index].givenHypothesis,
                        1e-6,
                    )
                    assertEquals(
                        trial.evidence[index].givenAlternative,
                        decoded.evidence[index].givenAlternative,
                        1e-6,
                    )
                }
                assertEquals(trial.normativeProbability, decoded.normativeProbability, 1e-6)
            }
        }
    }

    @Test
    fun `payload decoding rejects malformed or inconsistent records`() {
        val encoded = BayesScenarios.mainPool.first().trial(1).payload().encode()
        assertNull(BayesPayload.decode(""))
        assertNull(BayesPayload.decode("v2|anything"))
        assertNull(BayesPayload.decode(encoded.replace("|family=INCREASING", "|family=OTHER")))
        assertNull(BayesPayload.decode(encoded.replace("|step=1|steps=2", "|step=3|steps=2")))
        assertNull(BayesPayload.decode(encoded.replace("|prior=0.180000", "|prior=1.2")))
        assertNull(BayesPayload.decode(encoded.replaceFirst("|ev=0.720000:0.240000", "|ev=0.0:0.0")))
        assertNull(BayesPayload.decode(encoded.replaceAfter("|post=", "2.0")))
    }

    @Test
    fun `decoded payload does not require scenario wording`() {
        val trial = BayesScenarios.mainPool.first().trial(2)
        val decoded = BayesPayload.decode(trial.payload().encode())!!
        assertEquals("evidence", decoded.evidence.first().labelEn)
        assertFalse(decoded.evidence.any { it.direction == 0 })
    }

    @Test
    fun `explanations are generated from the computed path in both languages`() {
        for (scenario in all) {
            val fa = scenario.explanation("fa")
            val en = scenario.explanation("en")
            assertTrue(fa.contains("${BayesMath.percent(scenario.prior)}٪"))
            assertTrue(en.contains("${BayesMath.percent(scenario.prior)}%"))
            assertTrue(fa.contains("${scenario.posteriorPercents.last()}٪"))
            assertTrue(en.contains("${scenario.posteriorPercents.last()}%"))
            assertTrue(fa.contains("شرطی مستقل"))
            assertTrue(en.contains("conditionally independent"))
        }
    }
}
