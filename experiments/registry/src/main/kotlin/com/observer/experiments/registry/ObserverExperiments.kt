package com.observer.experiments.registry

import com.observer.experiments.stroop.StroopProtocol
import com.observer.experiments.stroop.StroopTrialGenerator
import com.observer.experiments.signaldetection.SignalDetectionProtocol
import com.observer.experiments.signaldetection.SignalDetectionTrialGenerator
import com.observer.experiments.changedetection.ChangeDetectionProtocol
import com.observer.experiments.changedetection.ChangeDetectionTrialGenerator
import com.observer.experiments.visualsearch.VisualSearchProtocol
import com.observer.experiments.visualsearch.VisualSearchTrialGenerator
import com.observer.experiments.capture.CaptureProtocol
import com.observer.experiments.capture.CaptureTrialGenerator
import com.observer.experiments.baserate.BaseRateProtocol
import com.observer.experiments.baserate.BaseRateTrialGenerator
import com.observer.experiments.bayes.BayesProtocol
import com.observer.experiments.bayes.BayesTrialGenerator
import com.observer.experiments.confirmationbias.ConfirmationBiasProtocol
import com.observer.experiments.confirmationbias.ConfirmationTrialGenerator

/**
 * The experiments the app ships with. Add each new experiment here after its protocol
 * passes validation; the app reads protocols and generators only through this registry.
 */
object ObserverExperiments {

    const val STROOP_ANALYSIS = "P01.stroop.v1"
    const val VISUAL_SEARCH_ANALYSIS = "P02.visualsearch.v1"
    const val SIGNAL_DETECTION_ANALYSIS = "P03.signaldetection.v1"
    const val CHANGE_DETECTION_ANALYSIS = "P04.changedetection.v1"
    const val CAPTURE_ANALYSIS = "P05.capture.v1"
    const val BASE_RATE_ANALYSIS = "R01.baserate.v1"
    const val BAYES_ANALYSIS = "R02.bayes.v1"
    const val CONFIRMATION_ANALYSIS = "R03.confirmationbias.v1"

    fun default(): ExperimentRegistry {
        // One hoisted protocol instance for P05: the entry and its geometry cannot disagree.
        val captureProtocol = CaptureProtocol.protocol
        return ExperimentRegistry.of(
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
            RegisteredExperiment(
                protocol = captureProtocol,
                generator = CaptureTrialGenerator(),
                analysisId = CAPTURE_ANALYSIS,
                itemGeometry = CaptureProtocol.itemGeometry(captureProtocol),
            ),
            RegisteredExperiment(
                protocol = BaseRateProtocol.protocol,
                generator = BaseRateTrialGenerator(),
                analysisId = BASE_RATE_ANALYSIS,
            ),
            RegisteredExperiment(
                protocol = BayesProtocol.protocol,
                generator = BayesTrialGenerator(),
                analysisId = BAYES_ANALYSIS,
            ),
            RegisteredExperiment(
                protocol = ConfirmationBiasProtocol.protocol,
                generator = ConfirmationTrialGenerator(),
                analysisId = CONFIRMATION_ANALYSIS,
            ),
        )
    }
}
