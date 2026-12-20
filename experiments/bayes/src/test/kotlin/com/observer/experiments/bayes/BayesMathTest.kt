package com.observer.experiments.bayes

import com.observer.core.model.BayesEvidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Closed-form checks for the single R02 calculation path. */
class BayesMathTest {

    private fun ev(ph: Double, pn: Double): BayesEvidence =
        BayesEvidence("شاهد", "evidence", ph, pn)

    @Test
    fun `a symmetric prior and a diagnostic test give the textbook posterior`() {
        assertEquals(0.8, BayesMath.posterior(0.5, listOf(ev(0.8, 0.2))), 1e-12)
    }

    @Test
    fun `single-step posterior matches the direct formula`() {
        assertEquals(0.5625, BayesMath.posterior(0.3, listOf(ev(0.9, 0.3))), 1e-12)
    }

    @Test
    fun `sequential updates equal the product of likelihood ratios`() {
        val evidence = listOf(ev(0.7, 0.3), ev(0.6, 0.4))
        val expected = 0.2 * 0.7 * 0.6 / (0.2 * 0.7 * 0.6 + 0.8 * 0.3 * 0.4)
        assertEquals(expected, BayesMath.posterior(0.2, evidence), 1e-12)
    }

    @Test
    fun `the posterior path records every prefix`() {
        val path = BayesMath.posteriorPath(0.3, listOf(ev(0.6, 0.2), ev(0.3, 0.7)))
        assertEquals(2, path.size)
        assertEquals(0.5625, path[0], 1e-12)
        assertEquals(0.3 * 0.6 / (0.3 * 0.6 + 0.7 * 0.2), path[0], 1e-12)
        assertTrue("the second item pushes the belief back down", path[1] < path[0])
    }

    @Test
    fun `supporting evidence raises the posterior and opposing evidence lowers it`() {
        val prior = 0.4
        assertTrue(BayesMath.posterior(prior, listOf(ev(0.8, 0.3))) > prior)
        assertTrue(BayesMath.posterior(prior, listOf(ev(0.2, 0.6))) < prior)
    }

    @Test
    fun `mixed evidence changes direction`() {
        val path = BayesMath.posteriorPath(0.3, listOf(ev(0.6, 0.24), ev(0.35, 0.70)))
        assertTrue(path[0] > 0.3)
        assertTrue(path[1] < path[0])
    }

    @Test
    fun `an extreme prior is not washed out by one moderately strong item`() {
        val posterior = BayesMath.posterior(0.01, listOf(ev(0.90, 0.10)))
        assertTrue("expected a low posterior, got $posterior", posterior < 0.10)
        assertTrue(posterior > 0.0)
    }

    @Test
    fun `rounding to percent is the only rounding step`() {
        assertEquals(51, BayesMath.percent(0.505))
        assertEquals(50, BayesMath.percent(0.5049))
        assertEquals(0, BayesMath.percent(0.0))
        assertEquals(100, BayesMath.percent(1.0))
    }

    @Test
    fun `zero likelihood under the hypothesis forces a zero posterior`() {
        assertEquals(0.0, BayesMath.posterior(0.7, listOf(ev(0.0, 0.4))), 0.0)
    }

    @Test
    fun `zero likelihood under the alternative forces a certain posterior`() {
        assertEquals(1.0, BayesMath.posterior(0.3, listOf(ev(0.4, 0.0))), 0.0)
    }

    @Test
    fun `evidence impossible under both hypotheses is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            BayesEvidence("شاهد", "evidence", 0.0, 0.0)
        }
    }

    @Test
    fun `a sequence impossible under both hypotheses is rejected`() {
        val impossible = listOf(ev(0.0, 0.5), ev(0.5, 0.0))
        assertThrows(IllegalArgumentException::class.java) {
            BayesMath.posterior(0.3, impossible)
        }
    }

    @Test
    fun `invalid priors are rejected`() {
        for (prior in listOf(0.0, 1.0, -0.1, 1.1, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertThrows("prior $prior", IllegalArgumentException::class.java) {
                BayesMath.posterior(prior, listOf(ev(0.7, 0.3)))
            }
        }
    }

    @Test
    fun `out-of-range likelihoods are rejected`() {
        for (value in listOf(-0.1, 1.1, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertThrows("likelihood $value", IllegalArgumentException::class.java) {
                ev(value, 0.5)
            }
        }
    }

    @Test
    fun `empty evidence is rejected by the posterior and empty by the path`() {
        assertThrows(IllegalArgumentException::class.java) {
            BayesMath.posterior(0.5, emptyList())
        }
        assertTrue(BayesMath.posteriorPath(0.5, emptyList()).isEmpty())
    }

    @Test
    fun `likelihood ratios are reported, including infinite ones`() {
        assertEquals(4.0, BayesMath.likelihoodRatio(ev(0.8, 0.2)), 1e-12)
        assertTrue(BayesMath.likelihoodRatio(ev(0.4, 0.0)).isInfinite())
        assertEquals(0.0, BayesMath.likelihoodRatio(ev(0.0, 0.4)), 0.0)
    }

    @Test
    fun `long sequences stay finite and inside the probability range`() {
        val evidence = List(20) { ev(0.55, 0.45) }
        val posterior = BayesMath.posterior(0.5, evidence)
        assertTrue(posterior.isFinite())
        assertTrue(posterior in 0.0..1.0)
    }
}
