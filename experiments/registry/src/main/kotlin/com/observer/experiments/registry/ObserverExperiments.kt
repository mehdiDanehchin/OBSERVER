package com.observer.experiments.registry

import com.observer.experiments.stroop.StroopProtocol
import com.observer.experiments.stroop.StroopTrialGenerator

/**
 * The experiments the app ships with. Add each new experiment here after its protocol
 * passes validation; the app reads protocols and generators only through this registry.
 */
object ObserverExperiments {

    const val STROOP_ANALYSIS = "P01.stroop.v1"

    fun default(): ExperimentRegistry = ExperimentRegistry.of(
        RegisteredExperiment(
            protocol = StroopProtocol.protocol,
            generator = StroopTrialGenerator(),
            analysisId = STROOP_ANALYSIS,
        ),
    )
}
