package com.observer.experiments.visualsearch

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
 * P02 — feature visual search.
 *
 * A red circle is the target. Green circles are distractors. The participant answers
 * "present" or "absent". Set size changes how many items are shown. In feature search the
 * target differs from distractors by one feature (colour), so the classic finding is a
 * shallow set-size slope for present trials and a steeper slope for absent trials
 * (Treisman & Gelade, 1980; Treisman & Souther, 1985; Wolfe, 1994).
 */
object VisualSearchProtocol {

    const val EXPERIMENT_ID = "P02"
    const val PROTOCOL_VERSION = "1.0.0"
    const val SCORING_VERSION = "1.0.0"

    const val PRESENT = "PRESENT"
    const val ABSENT = "ABSENT"

    const val PRACTICE_TRIALS = 8
    const val READINESS_TRIALS = 4
    const val MAIN_TRIALS = 120
    const val TRIALS_PER_CONDITION = 60

    val SET_SIZES = listOf(6, 12, 18)
    const val TRIALS_PER_CELL = 20

    private val protocolDraft = ExperimentProtocol(
        schemaVersion = 1,
        experimentId = ExperimentId(EXPERIMENT_ID),
        protocolVersion = ProtocolVersion(PROTOCOL_VERSION),
        domain = CognitiveDomain.PERCEPTION,
        titleFa = "آزمون جستجوی دیداری",
        titleEn = "Visual Search Task",
        language = "fa-IR",
        design = DesignSpec(
            practiceTrialCount = PRACTICE_TRIALS,
            readinessTrialCount = READINESS_TRIALS,
            mainTrialCount = MAIN_TRIALS,
            conditionCounts = mapOf(PRESENT to TRIALS_PER_CONDITION, ABSENT to TRIALS_PER_CONDITION),
            maxConsecutiveSameCondition = 3,
            parameters = mapOf(
                "target" to "RED_CIRCLE",
                "distractor" to "GREEN_CIRCLE",
                "setSizes" to SET_SIZES.joinToString(","),
                "trialsPerCell" to TRIALS_PER_CELL.toString(),
            ),
        ),
        scoring = ScoringPolicy(
            version = ScoringVersion(SCORING_VERSION),
            reactionTimeMinMs = 200.0,
            reactionTimeMaxMs = 4_000.0,
            minimumCorrectTrialsPerCondition = 20,
            bootstrapResamples = 1_000,
            confidenceLevel = 0.95,
            minimumValidPerCell = 10,
        ),
        dossier = ScientificDossier(
            construct = "جستجوی دیداری ویژگی و تشخیص حضور هدف.",
            operationalDefinition = "دقت پاسخ حاضر/غایب و میانه زمان واکنش در هر اندازه مجموعه، و شیب زمان واکنش برحسب تعداد آیتم.",
            theoreticalBasis = "در جستجوی ویژگی، هدف با یک ویژگی از انبوه جدا می‌شود و زمان واکنش با تعداد آیتم‌ها کمتر افزایش می‌یابد. در کوشش‌های غایب، جستجو کامل می‌شود و شیب معمولاً بیشتر است.",
            primaryReference = ScientificSource(
                "Treisman, A. M., & Gelade, G. (1980). A feature-integration theory of attention. Cognitive Psychology, 12(1), 97-136.",
            ),
            secondaryReferences = listOf(
                ScientificSource(
                    "Treisman, A., & Souther, J. (1985). Search asymmetry: A diagnostic for preattentive processing of separable features. Journal of Experimental Psychology: General, 114(3), 285-310.",
                ),
                ScientificSource(
                    "Wolfe, J. M. (1994). Guided search 2.0: A revised model of visual search. Psychonomic Bulletin & Review, 1(2), 202-238.",
                ),
            ),
            knownReliability = "پایایی آزمون-بازآزمون در ادبیات گزارش شده است؛ برای این پیاده‌سازی فارسی سنجیده نشده است.",
            knownValidity = "این پیاده‌سازی بر پایه الگوی منتشرشده است (سطح شواهد L0). اعتبارسنجی مستقل انجام نشده است.",
            limitations = listOf(
                "یک جلسه، سنجه پایدار توجه نیست.",
                "اندازه و فاصله آیتم‌ها و نرخ نوسازی نمایشگر بر زمان واکنش اثر می‌گذارند.",
                "این نسخه فقط جستجوی ویژگی رنگ را می‌سنجد، نه جستجوی ترکیبی.",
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
