package com.observer.experiments.baserate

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
 * R01 — base-rate reasoning.
 *
 * Each trial is a short scenario with an explicit population prevalence and an explicit test
 * profile (sensitivity and false-positive rate). The participant chooses the posterior
 * probability that the person actually has the condition, given a positive test, from four
 * whole-percentage options.
 *
 * Two families are interleaved:
 *  - `CONFLICTING`: the condition is rare and the test is good, so the normative posterior is
 *    low while the sensitivity is high. A participant who ignores the base rate picks the
 *    sensitivity and is wrong.
 *  - `ALIGNED`: the condition is common, so the normative posterior is high and close to the
 *    sensitivity. Here base-rate neglect does not change the answer, which keeps the task from
 *    being solvable by "always pick the small number".
 *
 * The difference in accuracy between the families is the behavioural dissociation the paradigm
 * is designed to expose. It is a task-level index, not a measure of general intelligence.
 */
object BaseRateProtocol {

    const val EXPERIMENT_ID = "R01"
    const val PROTOCOL_VERSION = "1.0.0"
    const val SCORING_VERSION = "1.0.0"

    const val CONFLICTING = "CONFLICTING"
    const val ALIGNED = "ALIGNED"

    const val PRACTICE_TRIALS = 3
    const val READINESS_TRIALS = 2
    const val MAIN_TRIALS = 12
    const val MAIN_PER_FAMILY = 6

    /** Responses faster than this are treated as anticipations for reaction-time analysis. */
    const val MIN_RESPONSE_MS = 1_000.0

    const val PARAM_CATALOG_VERSION = "scenarioCatalogVersion"
    const val PARAM_SELECTION = "selectionAlgorithm"
    const val PARAM_OPTION_ORDER = "optionOrderAlgorithm"
    const val PARAM_MAIN_PER_FAMILY = "mainPerFamily"
    const val PARAM_MIN_RESPONSE_MS = "minResponseMs"
    const val PARAM_ANSWER_FORMAT = "answerFormat"

    const val SELECTION_ALGORITHM = "sha256-order-v1"
    const val OPTION_ORDER_ALGORITHM = "sha256-option-order-v1"
    const val ANSWER_FORMAT = "percent-option-key"

    private val protocolDraft = ExperimentProtocol(
        schemaVersion = 1,
        experimentId = ExperimentId(EXPERIMENT_ID),
        protocolVersion = ProtocolVersion(PROTOCOL_VERSION),
        domain = CognitiveDomain.REASONING,
        titleFa = "آزمون نرخ پایه",
        titleEn = "Base Rate Task",
        language = "fa-IR",
        design = DesignSpec(
            practiceTrialCount = PRACTICE_TRIALS,
            readinessTrialCount = READINESS_TRIALS,
            mainTrialCount = MAIN_TRIALS,
            conditionCounts = mapOf(
                CONFLICTING to MAIN_PER_FAMILY,
                ALIGNED to MAIN_PER_FAMILY,
            ),
            maxConsecutiveSameCondition = 2,
            parameters = mapOf(
                PARAM_CATALOG_VERSION to BaseRateScenarios.CATALOG_VERSION.toString(),
                PARAM_SELECTION to SELECTION_ALGORITHM,
                PARAM_OPTION_ORDER to OPTION_ORDER_ALGORITHM,
                PARAM_MAIN_PER_FAMILY to MAIN_PER_FAMILY.toString(),
                PARAM_MIN_RESPONSE_MS to MIN_RESPONSE_MS.toInt().toString(),
                PARAM_ANSWER_FORMAT to ANSWER_FORMAT,
            ),
        ),
        scoring = ScoringPolicy(
            version = ScoringVersion(SCORING_VERSION),
            reactionTimeMinMs = MIN_RESPONSE_MS,
            // No upper cutoff: a slow but considered answer is still a valid answer.
            reactionTimeMaxMs = Double.MAX_VALUE,
            minimumCorrectTrialsPerCondition = 3,
            // R01 reports descriptive proportions; it runs no bootstrap.
            bootstrapResamples = 0,
            confidenceLevel = 0.95,
            minimumValidPerCell = 3,
        ),
        dossier = ScientificDossier(
            construct = "ادغام اطلاعات نرخ پایه با شواهد تشخیصی در قضاوت احتمال پسین.",
            operationalDefinition = "در هر کوشش، انتخاب یکی از چهار احتمال پسین از پیش تعریف‌شده؛ " +
                "دقت کلی و دقت به‌تفکیک دو خانوادهٔ هم‌سو و ناهم‌سو؛ نرخ نادیده‌گرفتن نرخ پایه؛ " +
                "شکاف دقت بین خانواده‌ها.",
            theoreticalBasis = "پژوهش‌های کلاسیک نشان می‌دهند افراد هنگام قضاوت دربارهٔ یک مورد " +
                "منفرد، نرخ پایه را کمتر از شواهد تشخیصی وزن می‌دهند (خطای نرخ پایه). ارائهٔ " +
                "اطلاعات به قالب فراوانی طبیعی، استدلال بیزی را آسان‌تر می‌کند. این آزمون " +
                "هر دو خانوادهٔ هم‌سو و ناهم‌سو را می‌سنجد تا پاسخ‌دهی صرفاً با انتخاب همیشگی " +
                "عدد کوچک یا بزرگ پاداش نگیرد.",
            primaryReference = ScientificSource(BaseRateSources.TVERSKY_KAHNEMAN_1974),
            secondaryReferences = listOf(
                ScientificSource(BaseRateSources.KAHNEMAN_TVERSKY_1973),
                ScientificSource(BaseRateSources.CASSCELLS_1978),
                ScientificSource(BaseRateSources.GIGERENZER_HOFFRAGE_1995),
                ScientificSource(BaseRateSources.COSMIDES_TOOBY_1996),
                ScientificSource(BaseRateSources.BAR_HILLEL_1980),
                ScientificSource(BaseRateSources.EDDY_1982),
            ),
            knownReliability = "برای این پیاده‌سازی فارسی سنجیده نشده است؛ هیچ ادعای پایایی ندارد.",
            knownValidity = "بر پایهٔ الگوی منتشرشده (سطح شواهد L0). اعتبارسنجی روان‌سنجی مستقل " +
                "انجام نشده و این آزمون برای اندازه‌گیری هوش یا توانایی عمومی طراحی نشده است.",
            limitations = listOf(
                "دوازده کوشش اصلی برای برآورد پایدار یک تفاوت فردی کافی نیست؛ نتیجه در سطح جلسه است.",
                "این آزمون استدلال دربارهٔ نرخ پایه را می‌سنجد، نه هوش عمومی یا استعداد تحصیلی را.",
                "قالب عددی (درصد) در برابر قالب فراوانی طبیعی می‌تواند بر عملکرد اثر بگذارد.",
                "متن سناریوها و اعداد آن‌ها نسخهٔ فارسی را نیازمند اعتبارسنجی می‌کند.",
                "هیچ بازخوردی در طول آزمون داده نمی‌شود؛ اثر یادگیری در یک جلسه سنجیده نمی‌شود.",
            ),
            targetPopulation = "بزرگسالان ۱۸ سال و بالاتر.",
        ),
        protocolHash = ProtocolHash("0".repeat(64)),
    )

    val protocol: ExperimentProtocol by lazy {
        protocolDraft.copy(protocolHash = ProtocolHash(ProtocolHasher.hash(protocolDraft)))
    }
}
