package com.observer.experiments.bayes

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
 * R02 — sequential Bayesian updating.
 *
 * A scenario states a hypothesis, its alternative and a prior. Evidence items are revealed one
 * at a time; after each item the participant gives a probability estimate for the hypothesis.
 * Each evidence item is explicitly a conditionally independent diagnostic observation, so the
 * normative update is the product of likelihood ratios applied to the prior odds.
 *
 * Three families are used:
 *  - `INCREASING`: every item favours the hypothesis.
 *  - `DECREASING`: every item favours the alternative.
 *  - `MIXED`: the sequence changes direction, so the estimate must move up and then down (or
 *    the reverse). This is what separates sequential updating from a one-shot judgement.
 */
object BayesProtocol {

    const val EXPERIMENT_ID = "R02"
    const val PROTOCOL_VERSION = "1.0.0"
    const val SCORING_VERSION = "1.0.0"

    const val INCREASING = "INCREASING"
    const val DECREASING = "DECREASING"
    const val MIXED = "MIXED"

    const val PRACTICE_TRIALS = 4
    const val READINESS_TRIALS = 2
    const val MAIN_SCENARIOS = 6
    const val MAIN_SCENARIOS_PER_FAMILY = 2
    const val EVIDENCE_PER_SCENARIO = 2
    const val MAIN_TRIALS = MAIN_SCENARIOS * EVIDENCE_PER_SCENARIO
    const val MAIN_PER_FAMILY = MAIN_SCENARIOS_PER_FAMILY * EVIDENCE_PER_SCENARIO

    const val MIN_RESPONSE_MS = 1_000.0

    const val PARAM_CATALOG_VERSION = "scenarioCatalogVersion"
    const val PARAM_SELECTION = "selectionAlgorithm"
    const val PARAM_SEQUENCE_LENGTH = "evidencePerScenario"
    const val PARAM_MAIN_SCENARIOS = "mainScenarioCount"
    const val PARAM_ANSWER_FORMAT = "answerFormat"
    const val PARAM_INDEPENDENCE = "conditionalIndependence"
    const val PARAM_MIN_RESPONSE_MS = "minResponseMs"

    const val SELECTION_ALGORITHM = "sha256-order-v1"
    const val ANSWER_FORMAT = "probability-percent-slider-v1"
    const val INDEPENDENCE = "explicit-conditional-independence-v1"

    private val protocolDraft = ExperimentProtocol(
        schemaVersion = 1,
        experimentId = ExperimentId(EXPERIMENT_ID),
        protocolVersion = ProtocolVersion(PROTOCOL_VERSION),
        domain = CognitiveDomain.REASONING,
        titleFa = "آزمون به‌روزرسانی بیزی",
        titleEn = "Bayesian Updating Task",
        language = "fa-IR",
        design = DesignSpec(
            practiceTrialCount = PRACTICE_TRIALS,
            readinessTrialCount = READINESS_TRIALS,
            mainTrialCount = MAIN_TRIALS,
            conditionCounts = mapOf(
                INCREASING to MAIN_PER_FAMILY,
                DECREASING to MAIN_PER_FAMILY,
                MIXED to MAIN_PER_FAMILY,
            ),
            maxConsecutiveSameCondition = 2,
            parameters = mapOf(
                PARAM_CATALOG_VERSION to BayesScenarios.CATALOG_VERSION.toString(),
                PARAM_SELECTION to SELECTION_ALGORITHM,
                PARAM_SEQUENCE_LENGTH to EVIDENCE_PER_SCENARIO.toString(),
                PARAM_MAIN_SCENARIOS to MAIN_SCENARIOS.toString(),
                PARAM_ANSWER_FORMAT to ANSWER_FORMAT,
                PARAM_INDEPENDENCE to INDEPENDENCE,
                PARAM_MIN_RESPONSE_MS to MIN_RESPONSE_MS.toInt().toString(),
            ),
        ),
        scoring = ScoringPolicy(
            version = ScoringVersion(SCORING_VERSION),
            reactionTimeMinMs = MIN_RESPONSE_MS,
            reactionTimeMaxMs = Double.MAX_VALUE,
            minimumCorrectTrialsPerCondition = 2,
            // R02 reports descriptive error metrics; it runs no bootstrap.
            bootstrapResamples = 0,
            confidenceLevel = 0.95,
            minimumValidPerCell = 2,
        ),
        dossier = ScientificDossier(
            construct = "به‌روزرسانی ترتیبی باور در پاسخ به شواهد پیاپی، و بیان آن به‌صورت احتمال.",
            operationalDefinition = "در هر گام، ثبت یک برآورد درصدی از احتمال فرضیه پس از دیدن شواهد تا آن گام؛ " +
                "محاسبهٔ خطای مطلق نسبت به پسین بیزی، خطای گام آخر، و دقت جهت تغییر باور.",
            theoreticalBasis = "قاعدهٔ بیز می‌گوید پسین با ضرب نسبت درست‌نمایی هر شاهد در شانس پیشین " +
                "به‌دست می‌آید، مشروط بر آنکه شواهد با توجه به فرضیه شرطی مستقل باشند. پژوهش‌های " +
                "کلاسیک دربارهٔ استدلال شهودی نشان می‌دهند افراد معمولاً از پسین هنجاری فاصله " +
                "می‌گیرند و در به‌روزرسانی پیاپی محافظه‌کارند؛ ترتیب شواهد نیز بر تنظیم باور اثر " +
                "می‌گذارد. این آزمون همان محاسبهٔ هنجاری را گام‌به‌گام با برآورد مشارکت‌کننده مقایسه می‌کند.",
            primaryReference = ScientificSource(BayesSources.BAYES_1763),
            secondaryReferences = listOf(
                ScientificSource(BayesSources.PHILLIPS_EDWARDS_1966),
                ScientificSource(BayesSources.PETERSON_BEACH_1967),
                ScientificSource(BayesSources.EDWARDS_1968),
                ScientificSource(BayesSources.HOGARTH_EINHORN_1992),
                ScientificSource(BayesSources.GIGERENZER_HOFFRAGE_1995),
            ),
            knownReliability = "برای این پیاده‌سازی فارسی سنجیده نشده است؛ هیچ ادعای پایایی ندارد.",
            knownValidity = "بر پایهٔ الگوی منتشرشده (سطح شواهد L0). اعتبارسنجی روان‌سنجی مستقل انجام " +
                "نشده و این آزمون برای اندازه‌گیری هوش یا توانایی عمومی طراحی نشده است.",
            limitations = listOf(
                "دوازده گام اصلی برای برآورد پایدار یک تفاوت فردی کافی نیست؛ نتیجه در سطح جلسه است.",
                "این آزمون به‌روزرسانی بیزی را در یک مجموعهٔ محدود از سناریوها می‌سنجد، نه هوش عمومی را.",
                "فرض استقلال شرطی شواهد در متن هر سناریو اعلام می‌شود؛ اگر مشارکت‌کننده آن را نپذیرد، " +
                    "پسین هنجاریِ نمایش‌داده‌شده لزوماً با باور او یکی نیست.",
                "قالب پاسخ درصدی ممکن است استراتژی متفاوتی از قالب فراوانی طبیعی برانگیزد.",
                "متن سناریوها و اعداد آن‌ها نسخهٔ فارسی را نیازمند اعتبارسنجی می‌کند.",
            ),
            targetPopulation = "بزرگسالان ۱۸ سال و بالاتر.",
        ),
        protocolHash = ProtocolHash("0".repeat(64)),
    )

    val protocol: ExperimentProtocol by lazy {
        protocolDraft.copy(protocolHash = ProtocolHash(ProtocolHasher.hash(protocolDraft)))
    }
}
