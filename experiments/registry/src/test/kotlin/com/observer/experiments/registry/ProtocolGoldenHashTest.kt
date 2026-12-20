package com.observer.experiments.registry

import com.observer.core.protocol.ProtocolHasher
import com.observer.experiments.changedetection.ChangeDetectionProtocol
import com.observer.experiments.signaldetection.SignalDetectionProtocol
import com.observer.experiments.stroop.StroopProtocol
import com.observer.experiments.visualsearch.VisualSearchProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * S-06 — the permanent guard on the shipped P01–P04 protocol identities.
 *
 * The five constants below were measured once by U0 at baseline commit
 * `be75b159b1e32f0fcd3a4f32e5d8a98f295a1ff6` and are pasted verbatim: they are the identity of
 * protocols that already exist in shipped sessions. They are *not* derived at test time, because
 * a value derived from the current code cannot detect a change in the current code.
 *
 * **Do not update these constants to make the test pass.** A change here means a P01–P04 protocol
 * identity changed. That requires a protocol version bump, a hash update, a documented migration
 * note and explicit approval (`docs/P05_DECISION_REGISTER.md`, register rule 6). Investigate why
 * the hash moved before touching the literal.
 *
 * P01 needs two values on purpose. Its declared hash is a frozen legacy constant built from
 * `StroopProtocol`'s private `CANONICAL` string, not from its `DesignSpec`, so pinning only the
 * declared value is nearly tautological; pinning only the canonical digest would not protect the
 * stored session identity. Both are asserted separately. `ProtocolValidator` cannot catch either
 * drift on its own: for P02–P04 it recomputes the declared hash from the same draft, so a design
 * edit moves both sides together and `matchesDeclaredHash` still passes.
 *
 * Scope: these four identities only. The hasher algorithm is covered by `ProtocolHasherTest`,
 * P05's own hash by P-02, and registry parity by S-04.
 *
 * This test lives in `:experiments:registry` because it is the lowest module that already sees all
 * four protocols and `ProtocolHasher` without an inverted test dependency. It changes no
 * production behaviour and reads no file, clock, database or network.
 */
class ProtocolGoldenHashTest {

    @Test
    fun p01IdentityIsPinned() {
        val protocol = StroopProtocol.protocol
        // Stored identity: the frozen P01 v1 legacy constant.
        assertEquals(GOLDEN_P01_LEGACY, protocol.protocolHash.value)
        // Field-drift tripwire: the canonical digest of the protocol's own DesignSpec.
        assertEquals(GOLDEN_P01_CANONICAL, ProtocolHasher.hash(protocol))
        // The shipped pair must remain self-consistent.
        assertTrue(ProtocolHasher.matchesDeclaredHash(protocol))
    }

    @Test
    fun p02IdentityIsPinned() {
        val protocol = VisualSearchProtocol.protocol
        assertEquals(GOLDEN_P02, protocol.protocolHash.value)
        assertEquals(GOLDEN_P02, ProtocolHasher.hash(protocol))
    }

    @Test
    fun p03IdentityIsPinned() {
        val protocol = SignalDetectionProtocol.protocol
        assertEquals(GOLDEN_P03, protocol.protocolHash.value)
        assertEquals(GOLDEN_P03, ProtocolHasher.hash(protocol))
    }

    @Test
    fun p04IdentityIsPinned() {
        val protocol = ChangeDetectionProtocol.protocol
        assertEquals(GOLDEN_P04, protocol.protocolHash.value)
        assertEquals(GOLDEN_P04, ProtocolHasher.hash(protocol))
    }

    private companion object {
        /** U0 measurement of `StroopProtocol.protocol.protocolHash.value`. */
        const val GOLDEN_P01_LEGACY = "48345873fc1ef99fff3a342a00246a55d9c3b637839ebfdf2d8c340e8c3595f7"

        /** U0 measurement of `ProtocolHasher.hash(StroopProtocol.protocol)`. */
        const val GOLDEN_P01_CANONICAL = "99b5d5abb6c97a14bb1d64a38c15944738e3e0c31bbcc8d6e6b5a25841ba126c"

        /** U0 measurement of `VisualSearchProtocol.protocol.protocolHash.value` (= its canonical hash). */
        const val GOLDEN_P02 = "f982623746c17ad7f08d8aafdbddd58b81dc26e7baad6252b5a59799f1617fbd"

        /** U0 measurement of `SignalDetectionProtocol.protocol.protocolHash.value` (= its canonical hash). */
        const val GOLDEN_P03 = "5ac646fd76918b7e605a0662c51a89303d48a022ba894ec466b868ca9725ff9e"

        /** U0 measurement of `ChangeDetectionProtocol.protocol.protocolHash.value` (= its canonical hash). */
        const val GOLDEN_P04 = "76de90a4773165a8322964c6a3377db26fe351d42f7d46f772059e0612bca2d4"
    }
}
