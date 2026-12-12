package com.observer.core.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemanticVersionTest {

    @Test
    fun parsesThreeParts() {
        assertEquals(SemanticVersion(1, 2, 3), SemanticVersion.parseOrNull("1.2.3"))
    }

    @Test
    fun rejectsInvalidText() {
        assertNull(SemanticVersion.parseOrNull("1.2"))
        assertNull(SemanticVersion.parseOrNull("01.2.3"))
        assertNull(SemanticVersion.parseOrNull("1.2.3-beta"))
        assertNull(SemanticVersion.parseOrNull("1.2.9999999"))
        assertNull(SemanticVersion.parseOrNull(""))
    }

    @Test
    fun comparesByMajorThenMinorThenPatch() {
        assertTrue(SemanticVersion(2, 0, 0) > SemanticVersion(1, 9, 9))
        assertTrue(SemanticVersion(1, 2, 0) > SemanticVersion(1, 1, 9))
        assertTrue(SemanticVersion(1, 1, 2) > SemanticVersion(1, 1, 1))
        assertEquals(0, SemanticVersion(1, 1, 1).compareTo(SemanticVersion(1, 1, 1)))
    }

    @Test
    fun compatibilityNeedsTheSameMajor() {
        assertTrue(SemanticVersion(1, 0, 0).isCompatibleWith(SemanticVersion(1, 7, 4)))
        assertFalse(SemanticVersion(2, 0, 0).isCompatibleWith(SemanticVersion(1, 7, 4)))
    }
}
