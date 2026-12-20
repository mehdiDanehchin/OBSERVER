package com.observer.experiments.baserate

import com.observer.core.model.ReasoningPayload
import com.observer.core.model.ReasoningTrial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Schema, normative arithmetic and boundary tests for R01.
 *
 * The catalogue is validated as data: every shipped scenario must agree with the closed-form
 * posterior, must have four unambiguous options, and must carry both languages and a source.
 */
class BaseRateScenarioTest {

    @Test
    fun `classic screening problem reproduces the normative posterior`() {
        // 1% prevalence, 95% sensitivity, 5% false-positive rate -> 16.1%, not 95%.
        val posterior = BaseRateMath.posterior(0.01, 0.95, 0.05)
        assertEquals(0.1610, posterior, 0.0005)
        assertEquals(16, BaseRateMath.normativePercent(0.01, 0.95, 0.05))
        assertEquals(listOf(5, 16, 84, 95), BaseRateMath.optionSet(0.01, 0.95, 0.05, BaseRateMath.FAMILY_CONFLICTING))
    }

    @Test
    fun `posterior is monotone in prevalence`() {
        val low = BaseRateMath.posterior(0.01, 0.90, 0.10)
        val high = BaseRateMath.posterior(0.40, 0.90, 0.10)
        assertTrue("higher prevalence must raise the posterior", high > low)
    }

    @Test
    fun `invalid rates are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { BaseRateMath.posterior(0.0, 0.9, 0.1) }
        assertThrows(IllegalArgumentException::class.java) { BaseRateMath.posterior(1.0, 0.9, 0.1) }
        assertThrows(IllegalArgumentException::class.java) { BaseRateMath.posterior(0.1, 0.0, 0.1) }
        assertThrows(IllegalArgumentException::class.java) { BaseRateMath.posterior(0.1, 1.1, 0.1) }
        assertThrows(IllegalArgumentException::class.java) { BaseRateMath.posterior(0.1, 0.2, 0.2) }
        assertThrows(IllegalArgumentException::class.java) { BaseRateMath.posterior(Double.NaN, 0.9, 0.1) }
    }

    @Test
    fun `colliding option sets are reported as ambiguous`() {
        // At a 50% base rate with sensitivity 0.90 and FPR 0.10, the posterior equals the
        // sensitivity: the two candidate answers are indistinguishable.
        assertNull(BaseRateMath.optionSet(0.50, 0.90, 0.10, BaseRateMath.FAMILY_CONFLICTING))
    }

    @Test
    fun `every shipped scenario agrees with the closed form and has unambiguous options`() {
        assertTrue("catalogue must ship scenarios", BaseRateScenarios.all.isNotEmpty())
        for (scenario in BaseRateScenarios.all) {
            val expected = BaseRateMath.normativePercent(
                scenario.prevalence,
                scenario.sensitivity,
                scenario.falsePositiveRate,
            )
            assertEquals("${scenario.scenarioId}: wrong normative answer", expected, scenario.correctOption)
            assertEquals(
                "${scenario.scenarioId}: option set does not match the arithmetic",
                BaseRateMath.optionSet(
                    scenario.prevalence,
                    scenario.sensitivity,
                    scenario.falsePositiveRate,
                    scenario.family,
                ),
                scenario.options.sorted(),
            )
            assertEquals("${scenario.scenarioId}: four options", 4, scenario.options.size)
            assertEquals("${scenario.scenarioId}: distinct options", 4, scenario.options.distinct().size)

            if (scenario.family == ReasoningTrial.FAMILY_CONFLICTING) {
                val sensitivityOption = BaseRateMath.neglectPercent(scenario.sensitivity)
                assertTrue(
                    "${scenario.scenarioId}: the neglect option must be at least 8 points from the answer",
                    abs(sensitivityOption - scenario.correctOption) >= 8,
                )
                assertTrue(
                    "${scenario.scenarioId}: a conflicting item must show the sensitivity trap",
                    scenario.options.contains(sensitivityOption),
                )
            } else {
                assertEquals(
                    "${scenario.scenarioId}: an aligned item's answer must be the highest option",
                    scenario.options.max(),
                    scenario.correctOption,
                )
                assertFalse(
                    "${scenario.scenarioId}: an aligned item must not contain the sensitivity trap",
                    scenario.options.contains(BaseRateMath.neglectPercent(scenario.sensitivity)),
                )
            }
            val sorted = scenario.options.sorted()
            for (index in 0 until sorted.size - 1) {
                assertTrue(
                    "${scenario.scenarioId}: options must be at least 6 points apart",
                    sorted[index + 1] - sorted[index] >= 6,
                )
            }
        }
    }

    @Test
    fun `every scenario carries both languages, an explanation and a source`() {
        for (scenario in BaseRateScenarios.all) {
            for ((label, text) in listOf(
                "promptFa" to scenario.promptFa,
                "promptEn" to scenario.promptEn,
                "populationFa" to scenario.populationFa,
                "populationEn" to scenario.populationEn,
                "evidenceFa" to scenario.evidenceFa,
                "evidenceEn" to scenario.evidenceEn,
                "explanationFa" to scenario.explanationFa,
                "explanationEn" to scenario.explanationEn,
            )) {
                assertTrue("${scenario.scenarioId}: $label is blank", text.isNotBlank())
            }
            assertNotEquals(scenario.promptFa, scenario.promptEn)
            assertTrue("${scenario.scenarioId}: a citation is required", scenario.sources.isNotEmpty())
            assertTrue(
                "${scenario.scenarioId}: citation must look like a reference",
                scenario.sources.all { it.length > 30 && it.contains("(") },
            )
            assertTrue("${scenario.scenarioId}: difficulty", scenario.difficulty in 1..3)
        }
    }

    @Test
    fun `the explanation arithmetic agrees with the option within one point`() {
        for (scenario in BaseRateScenarios.all) {
            val explanation = scenario.explanationEn
            val percent = Regex("""≈ ([0-9.]+)%""").find(explanation)?.groupValues?.get(1)?.toDoubleOrNull()
            assertNotNull("${scenario.scenarioId}: the explanation must state a percentage", percent)
            val exact = 100.0 * BaseRateMath.posterior(
                scenario.prevalence,
                scenario.sensitivity,
                scenario.falsePositiveRate,
            )
            assertTrue(
                "${scenario.scenarioId}: the natural-frequency explanation ($percent) contradicts " +
                    "the closed form ($exact)",
                abs(percent!! - exact) <= 1.0,
            )
        }
    }

    @Test
    fun `payload round trips every scenario and preserves the shown option order`() {
        for (scenario in BaseRateScenarios.all) {
            val payload = scenario.payload()
            val decoded = ReasoningPayload.decode(payload.encode())
            assertEquals(scenario.scenarioId, decoded?.scenarioId)
            assertEquals(scenario.scenarioVersion, decoded?.scenarioVersion)
            assertEquals(scenario.family, decoded?.family)
            assertEquals(scenario.options, decoded?.options)
            assertEquals(scenario.correctOption, decoded?.correctOption)
            assertEquals(scenario.prevalence, decoded?.prevalence ?: -1.0, 1e-9)
            assertEquals(scenario.sensitivity, decoded?.sensitivity ?: -1.0, 1e-9)
            assertEquals(
                scenario.falsePositiveRate,
                decoded?.falsePositiveRate ?: -1.0,
                1e-9,
            )
        }
    }

    @Test
    fun `payload decoding rejects malformed and inconsistent records`() {
        val valid = BaseRateScenarios.conflictingPool.first().payload().encode()
        val withoutCorrect = valid.split('|').dropLast(1).joinToString("|")
        assertNull(ReasoningPayload.decode(""))
        assertNull(ReasoningPayload.decode("v2|" + valid.removePrefix("v1|")))
        assertNull(ReasoningPayload.decode(withoutCorrect))
        assertNull(ReasoningPayload.decode(valid.replaceAfterLast("correct=", "100")))
        assertNull(ReasoningPayload.decode(valid.replace("opts=", "opts=1,1,2,3|junk=")))
        assertNull(ReasoningPayload.decode(valid.replace("pr=0.010000", "pr=1.500000")))
        assertNull(ReasoningPayload.decode(valid.replace("family=CONFLICTING", "family=UNKNOWN")))
        assertNull(ReasoningPayload.decode(valid.replace("scenario=", "scenario=Bad Id ")))
    }

    @Test
    fun `conflicting scenarios make the neglect answer wrong and aligned scenarios confirm it`() {
        for (scenario in BaseRateScenarios.conflictingPool) {
            assertNotEquals(
                "${scenario.scenarioId}: a conflicting item must penalise base-rate neglect",
                scenario.correctOption,
                BaseRateMath.neglectPercent(scenario.sensitivity),
            )
        }
        for (scenario in BaseRateScenarios.alignedPool) {
            assertTrue(
                "${scenario.scenarioId}: an aligned item must have a high normative answer",
                scenario.correctOption >= 60,
            )
            assertEquals(
                "${scenario.scenarioId}: an aligned answer must be the highest option",
                scenario.options.max(),
                scenario.correctOption,
            )
        }
    }

    @Test
    fun `catalogue ids are unique and resolvable`() {
        val ids = BaseRateScenarios.all.map { it.scenarioId }
        assertEquals(ids.size, ids.distinct().size)
        for (id in ids) {
            assertNotNull(BaseRateScenarios.byId(id))
        }
        assertNotNull(BaseRateScenarios.byId("med-rare-lung"))
        assertNull(BaseRateScenarios.byId("no-such-scenario"))
    }

    @Test
    fun `reasoning trial rejects structurally invalid content`() {
        val base = BaseRateScenarios.practiceTrials.first()
        assertThrows(IllegalArgumentException::class.java) {
            base.copy(options = listOf(1, 2, 3))
        }
        assertThrows(IllegalArgumentException::class.java) {
            base.copy(options = listOf(10, 10, 20, 30))
        }
        assertThrows(IllegalArgumentException::class.java) {
            base.copy(correctOption = 999)
        }
        assertThrows(IllegalArgumentException::class.java) {
            base.copy(sources = emptyList())
        }
        assertThrows(IllegalArgumentException::class.java) {
            base.copy(prevalence = 0.0)
        }
    }
}
