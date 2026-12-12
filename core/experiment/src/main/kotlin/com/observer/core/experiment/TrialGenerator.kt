package com.observer.core.experiment

import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.TrialSpec

interface TrialGenerator {
    /**
     * Generates the complete trial sequence before the first trial.
     * The same protocol and seed must always produce the same sequence.
     */
    fun generate(protocol: ExperimentProtocol, seed: Long): List<TrialSpec>
}
