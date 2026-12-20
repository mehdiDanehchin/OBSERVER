package com.observer.experiments.bayes

import com.observer.core.model.BayesEvidence
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * The single normative calculation path for R02.
 *
 * For evidence items that are conditionally independent given the hypothesis, Bayes' rule gives
 *
 *     P(H | E1…En) = sigmoid( logit(P(H)) + Σ ln P(Ei|H)/P(Ei|¬H) )
 *
 * The log-odds form is algebraically the same as multiplying likelihood ratios, and it does not
 * round intermediate values. Zero likelihoods are handled explicitly: an impossible observation
 * under one hypothesis sends the posterior to 0 or 1, while a sequence impossible under *both*
 * hypotheses is rejected instead of returning a meaningless number.
 */
object BayesMath {

    /** Posterior after all [evidence], in [0, 1]. */
    fun posterior(prior: Double, evidence: List<BayesEvidence>): Double {
        require(prior.isFinite() && prior > 0.0 && prior < 1.0) { "prior must be in (0, 1)" }
        require(evidence.isNotEmpty()) { "at least one evidence item is required" }

        var impossibleUnderH = false
        var impossibleUnderNotH = false
        for (item in evidence) {
            if (item.givenHypothesis == 0.0) impossibleUnderH = true
            if (item.givenAlternative == 0.0) impossibleUnderNotH = true
        }
        require(!(impossibleUnderH && impossibleUnderNotH)) {
            "evidence sequence is impossible under both hypotheses"
        }
        if (impossibleUnderH) return 0.0
        if (impossibleUnderNotH) return 1.0

        var logOdds = ln(prior / (1.0 - prior))
        for (item in evidence) {
            logOdds += ln(item.givenHypothesis / item.givenAlternative)
        }
        return logistic(logOdds)
    }

    /** Posterior after each prefix of [evidence]; empty evidence yields an empty path. */
    fun posteriorPath(prior: Double, evidence: List<BayesEvidence>): List<Double> =
        evidence.indices.map { index -> posterior(prior, evidence.subList(0, index + 1)) }

    /** The posterior as a whole percentage. Rounding happens here and nowhere else. */
    fun percent(probability: Double): Int {
        require(probability.isFinite() && probability in 0.0..1.0) {
            "probability must be in [0, 1]"
        }
        return (probability * 100.0).roundToInt().coerceIn(0, 100)
    }

    /** Likelihood ratio P(E|H) / P(E|¬H), possibly 0 or infinite at a zero likelihood. */
    fun likelihoodRatio(evidence: BayesEvidence): Double = when {
        evidence.givenAlternative == 0.0 -> Double.POSITIVE_INFINITY
        evidence.givenHypothesis == 0.0 -> 0.0
        else -> evidence.givenHypothesis / evidence.givenAlternative
    }

    /** Stable logistic function that stays finite for large positive and negative inputs. */
    private fun logistic(x: Double): Double = when {
        x == Double.POSITIVE_INFINITY -> 1.0
        x == Double.NEGATIVE_INFINITY -> 0.0
        x >= 0.0 -> 1.0 / (1.0 + exp(-x))
        else -> exp(x) / (1.0 + exp(x))
    }
}
