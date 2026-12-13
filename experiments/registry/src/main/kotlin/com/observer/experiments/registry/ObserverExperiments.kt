package com.observer.experiments.registry

import com.observer.experiments.stroop.StroopProtocol
import com.observer.experiments.stroop.StroopTrialGenerator
import com.observer.experiments.signaldetection.SignalDetectionProtocol
import com.observer.experiments.signaldetection.SignalDetectionTrialGenerator
import com.observer.experiments.changedetection.ChangeDetectionProtocol
import com.observer.experiments.changedetection.ChangeDetectionTrialGenerator
import com.observer.experiments.visualsearch.VisualSearchProtocol
import com.observer.experiments.visualsearch.VisualSearchTrialGenerator

/**
 * The experiments the app ships with. Add each new experiment here after its protocol
 * passes validation; the app reads protocols and generators only through this registry.
 */
object ObserverExperiments {

    const val STROOP_ANALYSIS = "P01.stroop.v1"
    const val VISUAL_SEARCH_ANALYSIS = "P02.visualsearch.v1"
    const val SIGNAL_DETECTION_ANALYSIS = "P03.signaldetection.v1"
    const val CHANGE_DETECTION_ANALYSIS = "P04.changedetection.v1"

    fun default(): ExperimentRegistry = ExperimentRegistry.of(
        RegisteredExperiment(
            protocol = StroopProtocol.protocol,
            generator = StroopTrialGenerator(),
            analysisId = STROOP_ANALYSIS,
        ),
        RegisteredExperiment(
            protocol = VisualSearchProtocol.protocol,
            generator = VisualSearchTrialGenerator(),
            analysisId = VISUAL_SEARCH_ANALYSIS,
        ),
        RegisteredExperiment(
            protocol = SignalDetectionProtocol.protocol,
            generator = SignalDetectionTrialGenerator(),
            analysisId = SIGNAL_DETECTION_ANALYSIS,
        ),
        RegisteredExperiment(
            protocol = ChangeDetectionProtocol.protocol,
            generator = ChangeDetectionTrialGenerator(),
            analysisId = CHANGE_DETECTION_ANALYSIS,
        ),
    )
}
