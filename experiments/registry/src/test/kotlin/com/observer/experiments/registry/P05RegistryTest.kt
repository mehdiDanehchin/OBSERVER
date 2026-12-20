package com.observer.experiments.registry

import com.observer.core.model.ItemGeometrySpec
import com.observer.experiments.capture.CaptureProtocol
import com.observer.experiments.changedetection.ChangeDetectionProtocol
import com.observer.experiments.signaldetection.SignalDetectionProtocol
import com.observer.experiments.stroop.StroopProtocol
import com.observer.experiments.visualsearch.VisualSearchProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * S-03 / S-04 / S-05 — P05 registration and the B3 registry hand-off.
 *
 * S-06 pins the P01–P04 hashes to external literals; S-04 only checks that the registry still
 * publishes the same protocols, hashes and analysis ids. No hash literal lives here.
 */
class P05RegistryTest {

    private val registry = ObserverExperiments.default()

    @Test
    fun `S-03 p05 is registered with its analysis id and derived geometry`() {
        val entry = registry.require("P05", "1.0.0")
        assertEquals("P05", entry.protocol.experimentId.value)
        assertEquals("1.0.0", entry.protocol.protocolVersion.value)
        assertEquals("P05.capture.v1", entry.analysisId)
        assertEquals(ObserverExperiments.CAPTURE_ANALYSIS, entry.analysisId)
        assertEquals(CaptureProtocol.protocol, entry.protocol)

        // The registry entry carries exactly what the experiment derives from its own protocol.
        val geometry = entry.itemGeometry
        assertNotNull(geometry)
        assertEquals(CaptureProtocol.itemGeometry(entry.protocol), geometry)
        assertEquals(ItemGeometrySpec(3.2, 12.0, 24.0), geometry)

        // The three values originate in the entry's hashed parameters, not in a registry literal.
        val parameters = entry.protocol.design.parameters
        assertEquals(
            parameters.getValue(CaptureProtocol.KEY_ITEM_RADIUS_PERCENT).toDouble(),
            geometry!!.percentOfShorterSide,
            0.0,
        )
        assertEquals(
            parameters.getValue(CaptureProtocol.KEY_ITEM_RADIUS_MIN_DP).toDouble(),
            geometry.minDp,
            0.0,
        )
        assertEquals(
            parameters.getValue(CaptureProtocol.KEY_ITEM_RADIUS_MAX_DP).toDouble(),
            geometry.maxDp,
            0.0,
        )

        for (id in listOf("P01", "P02", "P03", "P04")) {
            assertNull("$id must not carry capture geometry", registry.require(id).itemGeometry)
        }
    }

    @Test
    fun `S-04 p01 to p04 registrations are unchanged`() {
        val expected = listOf(
            Triple("P01", StroopProtocol.protocol, "P01.stroop.v1"),
            Triple("P02", VisualSearchProtocol.protocol, "P02.visualsearch.v1"),
            Triple("P03", SignalDetectionProtocol.protocol, "P03.signaldetection.v1"),
            Triple("P04", ChangeDetectionProtocol.protocol, "P04.changedetection.v1"),
        )
        for ((id, protocol, analysisId) in expected) {
            val entry = registry.require(id)
            assertEquals(protocol, entry.protocol)
            assertEquals(protocol.protocolHash, entry.protocol.protocolHash)
            assertEquals(analysisId, entry.analysisId)
        }
        assertEquals(
            listOf("P01", "P02", "P03", "P04", "P05", "R01", "R02", "R03"),
            registry.all().map { it.protocol.experimentId.value },
        )
    }

    @Test
    fun `S-05 duplicate p05 at version 1_0_0 is rejected`() {
        val entry = registry.require("P05", "1.0.0")
        val issues = ExperimentRegistry.inspect(listOf(entry, entry))
        val duplicate = issues.filterIsInstance<RegistryIssue.DuplicateVersion>().single()
        assertEquals("P05", duplicate.experimentId)
        assertEquals("1.0.0", duplicate.version)
        assertThrows(ExperimentRegistryException::class.java) {
            ExperimentRegistry.of(entry, entry)
        }
    }
}
