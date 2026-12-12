package com.observer.core.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolHasherTest {

    @Test
    fun canonicalTextIsStable() {
        val protocol = TestProtocols.valid()
        assertEquals(ProtocolHasher.canonical(protocol), ProtocolHasher.canonical(protocol))
        assertEquals(ProtocolHasher.hash(protocol), ProtocolHasher.hash(protocol))
        assertTrue(ProtocolHasher.hash(protocol).matches(Regex("^[0-9a-f]{64}$")))
    }

    @Test
    fun conditionOrderDoesNotChangeTheHash() {
        val first = TestProtocols.valid(
            conditions = linkedMapOf("PRESENT" to 20, "ABSENT" to 20),
        )
        val second = TestProtocols.valid(
            conditions = linkedMapOf("ABSENT" to 20, "PRESENT" to 20),
        )
        assertEquals(ProtocolHasher.hash(first), ProtocolHasher.hash(second))
    }

    @Test
    fun designChangesChangeTheHash() {
        val base = TestProtocols.valid()
        val longer = TestProtocols.valid(main = 60, conditions = mapOf("ABSENT" to 30, "PRESENT" to 30))
        assertNotEquals(ProtocolHasher.hash(base), ProtocolHasher.hash(longer))
    }

    @Test
    fun localizedTextDoesNotChangeTheHash() {
        val base = TestProtocols.valid()
        val translated = base.copy(titleFa = "عنوان دیگر", titleEn = "Another title")
        assertEquals(ProtocolHasher.hash(base), ProtocolHasher.hash(translated))
    }

    @Test
    fun legacyP01HashIsAcceptedWithoutChangingIt() {
        val declared = ProtocolHasher.legacyHashFor(TestProtocols.valid())
        // The helper is keyed to P01@1.0.0 only.
        assertEquals(null, declared)

        val p01 = TestProtocols.valid(id = "P01")
        assertEquals(ProtocolHasher.LEGACY_P01_V1_HASH, ProtocolHasher.legacyHashFor(p01))
    }
}
