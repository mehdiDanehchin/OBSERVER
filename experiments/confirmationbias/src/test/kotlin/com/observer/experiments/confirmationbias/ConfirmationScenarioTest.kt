package com.observer.experiments.confirmationbias

import com.observer.core.model.ConfirmationEvidenceOption
import com.observer.core.model.ConfirmationPayload
import com.observer.core.model.ConfirmationPayloadOption
import com.observer.core.model.ConfirmationTrial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Catalogue balance, neutrality and the persisted payload contract for R03. */
class ConfirmationScenarioTest {

    private val all = ConfirmationScenarios.practice + ConfirmationScenarios.readiness +
        ConfirmationScenarios.mainPool

    @Test
    fun `catalogue has one practice, one readiness and six main scenarios`() {
        assertEquals(1, ConfirmationScenarios.practice.size)
        assertEquals(1, ConfirmationScenarios.readiness.size)
        assertEquals(6, ConfirmationScenarios.mainPool.size)
        assertEquals(8, all.size)
        assertEquals(all.size, all.map { it.id }.distinct().size)
        assertTrue(all.all { it.sources.isNotEmpty() })
        assertTrue(all.all { it.version == ConfirmationScenarios.SCENARIO_VERSION })
    }

    @Test
    fun `every scenario offers a balanced set of options`() {
        for (scenario in all) {
            assertEquals("${scenario.id} options", 4, scenario.options.size)
            assertEquals("${scenario.id} ids", 4, scenario.options.map { it.id }.distinct().size)
            assertEquals("${scenario.id} confirming", 2, scenario.confirmingOptions.size)
            assertEquals("${scenario.id} disconfirming", 2, scenario.disconfirmingOptions.size)
            for (side in listOf(scenario.confirmingOptions, scenario.disconfirmingOptions)) {
                assertEquals("${scenario.id} strong", 1, side.count { it.isStrong })
                assertEquals("${scenario.id} weak", 1, side.count { !it.isStrong })
            }
            assertTrue("${scenario.id} option order mixes directions", scenario.options.map { it.isConfirming }.toSet().size == 2)
        }
    }

    @Test
    fun `option wording is localised and carries no direction label`() {
        for (scenario in all) {
            for (option in scenario.options) {
                assertTrue(option.labelFa.isNotBlank() && option.labelEn.isNotBlank())
                assertTrue(option.findingFa.isNotBlank() && option.findingEn.isNotBlank())
                assertTrue("${option.id} labels must differ by language", option.labelFa != option.labelEn)
                assertTrue("${option.id} findings must differ by language", option.findingFa != option.findingEn)
                val text = (option.labelFa + " " + option.labelEn + " " + option.findingFa + " " + option.findingEn).lowercase()
                for (word in listOf("confirming", "disconfirming", "bias", "hypothesis", "alternative", "سوگیری", "تأییدکننده", "ردکننده")) {
                    assertFalse("${scenario.id}/${option.id} wording leaks '$word'", text.contains(word))
                }
            }
        }
    }

    @Test
    fun `signed strength is balanced within each scenario`() {
        for (scenario in all) {
            val total = scenario.options.sumOf { it.signedStrength }
            assertEquals("${scenario.id} signed strength sums to zero", 0, total)
            assertEquals(2, scenario.options.maxOf { it.signedStrength })
            assertEquals(-2, scenario.options.minOf { it.signedStrength })
        }
    }

    @Test
    fun `trial builder follows the declared phase and round rules`() {
        val scenario = ConfirmationScenarios.mainPool.first()
        val initial = scenario.trial(ConfirmationTrial.PHASE_INITIAL, 0)
        assertEquals(0, initial.round)
        assertEquals(2, initial.budget)
        assertEquals(scenario.options, initial.options)
        assertEquals(scenario.hypothesisFa, initial.hypothesisFa)
        assertEquals(scenario.id, initial.scenarioId)

        val select = scenario.trial(ConfirmationTrial.PHASE_SELECT, 2)
        assertEquals(2, select.round)
        assertEquals(ConfirmationTrial.PHASE_SELECT, select.phase)

        assertThrows(IllegalArgumentException::class.java) {
            scenario.trial(ConfirmationTrial.PHASE_SELECT, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            scenario.trial(ConfirmationTrial.PHASE_FINAL, 1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            scenario.trial("UNKNOWN", 1)
        }
    }

    @Test
    fun `trial validation rejects duplicate options and missing directions`() {
        val scenario = ConfirmationScenarios.mainPool.first()
        assertThrows(IllegalArgumentException::class.java) {
            ConfirmationTrial(
                scenarioId = scenario.id,
                scenarioVersion = 1,
                phase = ConfirmationTrial.PHASE_INITIAL,
                round = 0,
                budget = 2,
                hypothesisFa = scenario.hypothesisFa,
                hypothesisEn = scenario.hypothesisEn,
                alternativeFa = scenario.alternativeFa,
                alternativeEn = scenario.alternativeEn,
                contextFa = scenario.contextFa,
                contextEn = scenario.contextEn,
                options = listOf(scenario.options.first(), scenario.options.first()),
            )
        }
        val confirmingOnly = scenario.confirmingOptions.map {
            ConfirmationEvidenceOption(
                id = it.id,
                direction = ConfirmationEvidenceOption.DIRECTION_CONFIRMING,
                strength = it.strength,
                labelFa = it.labelFa,
                labelEn = it.labelEn,
                findingFa = it.findingFa,
                findingEn = it.findingEn,
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            ConfirmationTrial(
                scenarioId = scenario.id,
                scenarioVersion = 1,
                phase = ConfirmationTrial.PHASE_INITIAL,
                round = 0,
                budget = 2,
                hypothesisFa = scenario.hypothesisFa,
                hypothesisEn = scenario.hypothesisEn,
                alternativeFa = scenario.alternativeFa,
                alternativeEn = scenario.alternativeEn,
                contextFa = scenario.contextFa,
                contextEn = scenario.contextEn,
                options = confirmingOnly,
            )
        }
    }

    @Test
    fun `payload round trips for every phase and round`() {
        for (scenario in all) {
            val cases = listOf(
                ConfirmationTrial.PHASE_INITIAL to 0,
                ConfirmationTrial.PHASE_SELECT to 1,
                ConfirmationTrial.PHASE_EVAL to 1,
                ConfirmationTrial.PHASE_SELECT to 2,
                ConfirmationTrial.PHASE_EVAL to 2,
                ConfirmationTrial.PHASE_FINAL to 0,
            )
            for ((phase, round) in cases) {
                val trial = scenario.trial(phase, round)
                val encoded = trial.payload().encode()
                val decoded = ConfirmationPayload.decode(encoded)
                assertNotNull("$encoded did not decode", decoded)
                assertEquals(scenario.id, decoded!!.scenarioId)
                assertEquals(phase, decoded.phase)
                assertEquals(round, decoded.round)
                assertEquals(2, decoded.budget)
                assertEquals(
                    scenario.options.map { ConfirmationPayloadOption(it.id, it.direction, it.strength) },
                    decoded.options,
                )
                assertEquals(encoded, decoded.encode())
                assertFalse("payload must stay ASCII", encoded.any { it.code > 127 })
            }
        }
    }

    @Test
    fun `payload decode rejects malformed, unbalanced or out of range records`() {
        val valid = ConfirmationScenarios.mainPool.first().trial(ConfirmationTrial.PHASE_SELECT, 1).payload().encode()
        assertNull(ConfirmationPayload.decode(""))
        assertNull(ConfirmationPayload.decode(valid.removePrefix("v1")))
        assertNull(ConfirmationPayload.decode(valid.replace("|budget=2", "|budget=0")))
        assertNull(ConfirmationPayload.decode(valid.replace("|round=1", "|round=9")))
        assertNull(ConfirmationPayload.decode(valid.replace("|phase=SELECT", "|phase=OTHER")))
        assertNull(ConfirmationPayload.decode(valid.replace("|phase=SELECT|round=1", "|phase=SELECT|round=0")))
        assertNull(ConfirmationPayload.decode(valid.replace("|ver=1", "|ver=0")))
        // Unbalanced: three confirming options (two weak) and one disconfirming option.
        assertNull(
            ConfirmationPayload.decode(
                "v1|scenario=late-parcel|ver=1|phase=INITIAL|round=0|budget=2|opts=o1:CS,o2:CW,o3:DW,o4:CW",
            ),
        )
        // Two strong confirming options and no weak confirming.
        assertNull(
            ConfirmationPayload.decode(
                "v1|scenario=late-parcel|ver=1|phase=INITIAL|round=0|budget=2|opts=o1:CS,o2:DW,o3:DS,o4:CS",
            ),
        )
        // Duplicate option id.
        assertNull(
            ConfirmationPayload.decode(
                "v1|scenario=late-parcel|ver=1|phase=INITIAL|round=0|budget=2|opts=o1:CS,o1:DW,o3:DS,o4:CW",
            ),
        )
        // Unknown two-character code.
        assertNull(
            ConfirmationPayload.decode(
                "v1|scenario=late-parcel|ver=1|phase=INITIAL|round=0|budget=2|opts=o1:CX,o2:DW,o3:DS,o4:CW",
            ),
        )
        // Missing option: only three.
        assertNull(
            ConfirmationPayload.decode(
                "v1|scenario=late-parcel|ver=1|phase=INITIAL|round=0|budget=2|opts=o1:CS,o2:DW,o3:DS",
            ),
        )
    }
}
