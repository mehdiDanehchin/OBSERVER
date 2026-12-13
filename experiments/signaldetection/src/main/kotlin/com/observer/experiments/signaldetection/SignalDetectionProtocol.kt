package com.observer.experiments.signaldetection

import com.observer.core.model.CognitiveDomain
import com.observer.core.model.DesignSpec
import com.observer.core.model.ExperimentId
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ProtocolHash
import com.observer.core.model.ProtocolVersion
import com.observer.core.model.ScientificDossier
import com.observer.core.model.ScientificSource
import com.observer.core.model.ScoringPolicy
import com.observer.core.model.ScoringVersion
import com.observer.core.protocol.ProtocolHasher

/**
 * P03 — signal detection.
 *
 * On each trial a fixed-size array of green circles is shown. A signal-present trial
 * contains one red circle among them; a signal-absent trial contains only green
 * circles. The participant answers "signal present" or "signal absent".
 *
 * The task is a yes/no detection task at one set size. It is scored with signal
 * detection theory: hit, miss, false alarm and correct rejection rates, sensitivity
 * (d') and response criterion (c).
 */
object SignalDetectionProtocol {

    const val EXPERIMENT_ID = "P03"
    const val PROTOCOL_VERSION = "1.0.0"
    const val SCORING_VERSION = "1.0.0"

    const val SIGNAL_PRESENT = "SIGNAL_PRESENT"
    const val SIGNAL_ABSENT = "SIGNAL_ABSENT"
    const val RESPONSE_PRESENT = "PRESENT"
    const val RESPONSE_ABSENT = "ABSENT"

    const val SET_SIZE = 12
    const val PRACTICE_TRIALS = 12
    const val READINESS_TRIALS = 8
    const val MAIN_TRIALS = 120
    const val TRIALS_PER_CONDITION = 60

    private val protocolDraft = ExperimentProtocol(
        schemaVersion = 1,
        experimentId = ExperimentId(EXPERIMENT_ID),
        protocolVersion = ProtocolVersion(PROTOCOL_VERSION),
        domain = CognitiveDomain.PERCEPTION,
        titleFa = "آزمون تشخیص سیگنال",
        titleEn = "Signal Detection Task",
        language = "fa-IR",
        design = DesignSpec(
            practiceTrialCount = PRACTICE_TRIALS,
            readinessTrialCount = READINESS_TRIALS,
            mainTrialCount = MAIN_TRIALS,
            conditionCounts = mapOf(
                SIGNAL_PRESENT to TRIALS_PER_CONDITION,
                SIGNAL_ABSENT to TRIALS_PER_CONDITION,
            ),
            maxConsecutiveSameCondition = 3,
            parameters = mapOf(
                "signal" to "RED_CIRCLE",
                "noise" to "GREEN_CIRCLE",
                "setSize" to SET_SIZE.toString(),
                "trialsPerCondition" to TRIALS_PER_CONDITION.toString(),
            ),
        ),
        scoring = ScoringPolicy(
            version = ScoringVersion(SCORING_VERSION),
            reactionTimeMinMs = 200.0,
            reactionTimeMaxMs = 4_000.0,
            minimumCorrectTrialsPerCondition = 20,
            bootstrapResamples = 1_000,
            confidenceLevel = 0.95,
            minimumValidPerCell = 20,
        ),
        dossier = ScientificDossier(
            construct = "تشخیص سیگنال در برابر نویز، با سنجه‌های نظریه تشخیص سیگنال.",
            operationalDefinition = "نرخ‌های hit، miss، false alarm و correct rejection؛ حساسیت d′ و معیار پاسخ c؛ با بازه‌های اطمینان.",
            theoreticalBasis = "نظریه تشخیص سیگنال حساسیت ادراکی را از تمایل پاسخ جدا می‌کند. نرخ hit و false alarm با هم d′ و c را تعیین می‌کنند.",
            primaryReference = ScientificSource(
                "Green, D. M., & Swets, J. A. (1966). Signal detection theory and psychophysics. Wiley.",
            ),
            secondaryReferences = listOf(
                ScientificSource(
                    "Macmillan, N. A., & Creelman, C. D. (2005). Detection theory: A user's guide (2nd ed.). Lawrence Erlbaum.",
                ),
                ScientificSource(
                    "Hautus, M. J. (1995). Corrections for extreme proportions and their biasing effects on estimated values of d'. Behavior Research Methods, Instruments, & Computers, 27(1), 46-51.",
                ),
            ),
            knownReliability = "پایایی آزمون-بازآزمون در ادبیات گزارش شده است؛ برای این پیاده‌سازی فارسی سنجیده نشده است.",
            knownValidity = "این پیاده‌سازی بر پایه الگوی منتشرشده است (سطح شواهد L0). اعتبارسنجی مستقل انجام نشده است.",
            limitations = listOf(
                "یک جلسه، سنجه پایدار ادراک نیست.",
                "اندازه، رنگ و فاصله آیتم‌ها و نرخ نوسازی نمایشگر بر پاسخ اثر می‌گذارند.",
                "این نسخه یک سطح دشواری ثابت دارد؛ کالیبراسیون تطبیقی ندارد.",
                "نسخه فارسی نیازمند اعتبارسنجی است.",
            ),
            targetPopulation = "بزرگسالان ۱۸ سال و بالاتر.",
        ),
        protocolHash = ProtocolHash("0".repeat(64)),
    )

    val protocol: ExperimentProtocol by lazy {
        protocolDraft.copy(protocolHash = ProtocolHash(ProtocolHasher.hash(protocolDraft)))
    }
}
