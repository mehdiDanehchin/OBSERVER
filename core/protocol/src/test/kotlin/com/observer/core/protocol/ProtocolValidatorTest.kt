package com.observer.core.protocol

import com.observer.core.model.ProtocolHash
import com.observer.experiments.stroop.StroopProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolValidatorTest {

    @Test
    fun validProtocolHasNoIssues() {
        assertEquals(emptyList<ProtocolIssue>(), ProtocolValidator.validate(TestProtocols.valid()))
    }

    @Test
    fun existingStroopProtocolPassesWithItsLegacyHash() {
        assertEquals(emptyList<ProtocolIssue>(), ProtocolValidator.validate(StroopProtocol.protocol))
    }

    @Test
    fun wrongSchemaIsReported() {
        val issues = ProtocolValidator.validate(TestProtocols.valid().copy(schemaVersion = 99))
        assertTrue(issues.any { it.code == ProtocolIssueCode.SCHEMA_VERSION_UNSUPPORTED })
    }

    @Test
    fun badExperimentIdIsReported() {
        val issues = ProtocolValidator.validate(TestProtocols.valid(id = "p2"))
        assertTrue(issues.any { it.code == ProtocolIssueCode.EXPERIMENT_ID_INVALID })
    }

    @Test
    fun badVersionIsReported() {
        val issues = ProtocolValidator.validate(TestProtocols.valid(version = "1.0"))
        assertTrue(issues.any { it.code == ProtocolIssueCode.PROTOCOL_VERSION_INVALID })
    }

    @Test
    fun conditionSumMustEqualMainCount() {
        val issues = ProtocolValidator.validate(TestProtocols.valid(main = 50))
        assertTrue(issues.any { it.code == ProtocolIssueCode.CONDITION_SUM_MISMATCH })
    }

    @Test
    fun minimumCorrectCannotExceedASmallCondition() {
        val issues = ProtocolValidator.validate(TestProtocols.valid(minCorrect = 21))
        assertTrue(issues.any { it.code == ProtocolIssueCode.MINIMUM_CORRECT_EXCEEDS_CONDITION })
    }

    @Test
    fun negativePracticeIsReported() {
        val issues = ProtocolValidator.validate(TestProtocols.valid(practice = -1))
        assertTrue(issues.any { it.code == ProtocolIssueCode.PRACTICE_NEGATIVE })
    }

    @Test
    fun confidenceMustBeInsideTheUnitInterval() {
        val protocol = TestProtocols.valid()
        val invalid = protocol.copy(scoring = protocol.scoring.copy(confidenceLevel = 1.0))
        assertTrue(
            ProtocolValidator.validate(invalid).any { it.code == ProtocolIssueCode.CONFIDENCE_INVALID },
        )
    }

    @Test
    fun reactionBoundsMustBeOrdered() {
        val protocol = TestProtocols.valid()
        val invalid = protocol.copy(
            scoring = protocol.scoring.copy(reactionTimeMinMs = 500.0, reactionTimeMaxMs = 100.0),
        )
        assertTrue(
            ProtocolValidator.validate(invalid).any { it.code == ProtocolIssueCode.REACTION_BOUNDS_INVALID },
        )
    }

    @Test
    fun tamperedHashIsRejected() {
        val tampered = TestProtocols.valid().copy(protocolHash = ProtocolHash("a".repeat(64)))
        assertTrue(
            ProtocolValidator.validate(tampered).any { it.code == ProtocolIssueCode.HASH_MISMATCH },
        )
    }

    @Test
    fun malformedHashIsRejected() {
        val tampered = TestProtocols.valid().copy(protocolHash = ProtocolHash("not-a-hash"))
        assertTrue(
            ProtocolValidator.validate(tampered).any { it.code == ProtocolIssueCode.HASH_INVALID },
        )
    }

    @Test
    fun missingEnglishTitleIsReported() {
        val issues = ProtocolValidator.validate(TestProtocols.valid().copy(titleEn = " "))
        assertTrue(issues.any { it.code == ProtocolIssueCode.TITLE_MISSING })
    }

    @Test
    fun requireValidThrowsEveryIssue() {
        val invalid = TestProtocols.valid(main = 41, minCorrect = 50).copy(schemaVersion = 2)
        val error = assertThrows(InvalidProtocolException::class.java) {
            ProtocolValidator.requireValid(invalid)
        }
        assertEquals("P02", error.experimentId)
        assertTrue(error.issues.size >= 2)
    }
}
