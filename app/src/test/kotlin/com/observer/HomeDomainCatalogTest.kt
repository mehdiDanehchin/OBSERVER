package com.observer

import com.observer.core.model.CognitiveDomain
import com.observer.experiments.registry.ObserverExperiments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The home hierarchy must come from the registry without dropping or duplicating an experiment. */
class HomeDomainCatalogTest {

    @Test
    fun registryExperimentsAreAssignedToExactlyOneDomain() {
        val entries = ObserverExperiments.default().all()
        val ids = entries.map { it.protocol.experimentId.value }

        assertEquals(8, entries.size)
        assertEquals(ids.size, ids.distinct().size)

        val byDomain = entries.groupBy { it.protocol.domain }
        assertEquals(
            setOf("P01", "P02", "P03", "P05"),
            byDomain[CognitiveDomain.PERCEPTION].orEmpty().map { it.protocol.experimentId.value }.toSet(),
        )
        assertEquals(
            setOf("R01", "R02", "R03"),
            byDomain[CognitiveDomain.REASONING].orEmpty().map { it.protocol.experimentId.value }.toSet(),
        )
        assertEquals(
            setOf("P04"),
            byDomain[CognitiveDomain.MEMORY].orEmpty().map { it.protocol.experimentId.value }.toSet(),
        )
        assertTrue(byDomain[CognitiveDomain.DECISION].orEmpty().isEmpty())
    }
}
