package com.observer.experiments.confirmationbias

import com.observer.core.model.CognitiveDomain
import com.observer.core.model.ConfirmationTrial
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
 * R03 — confirmation bias, operationalised as evidence selection.
 *
 * Each scenario gives a hypothesis, a plausible alternative and four neutrally worded evidence
 * options: two supporting the hypothesis and two opposing it, with one strong and one weak item
 * in each direction. The participant rates confidence before inspecting anything, chooses two
 * options to inspect (one at a time, each followed by a diagnostic-strength rating) and rates
 * confidence again afterwards.
 *
 * The task measures *information seeking* (which evidence is chosen, in what order), *evidence
 * evaluation* (how diagnostic each inspected item is judged, controlling for its authored
 * strength) and *belief revision* (descriptive confidence change). It deliberately does not
 * collapse these into a single "confirmation bias score": choosing confirming evidence can be
 * reasonable when the prior is well supported, and this task cannot separate a confirmation
 * preference from rational information selection or label a person as biased.
 */
object ConfirmationBiasProtocol {

    const val EXPERIMENT_ID = "R03"
    const val PROTOCOL_VERSION = "1.0.0"
    const val SCORING_VERSION = "1.0.0"

    const val PHASE_INITIAL = ConfirmationTrial.PHASE_INITIAL
    const val PHASE_SELECT = ConfirmationTrial.PHASE_SELECT
    const val PHASE_EVAL = ConfirmationTrial.PHASE_EVAL
    const val PHASE_FINAL = ConfirmationTrial.PHASE_FINAL

    const val PRACTICE_SCENARIOS = 1
    const val READINESS_SCENARIOS = 1
    const val MAIN_SCENARIOS = 4
    const val SELECTION_BUDGET = 2
    const val OPTIONS_PER_SCENARIO = 4
    const val TRIALS_PER_SCENARIO = 1 + SELECTION_BUDGET * 2 + 1

    const val PRACTICE_TRIALS = PRACTICE_SCENARIOS * TRIALS_PER_SCENARIO
    const val READINESS_TRIALS = READINESS_SCENARIOS * TRIALS_PER_SCENARIO
    const val MAIN_TRIALS = MAIN_SCENARIOS * TRIALS_PER_SCENARIO

    const val MAIN_INITIAL_TRIALS = MAIN_SCENARIOS
    const val MAIN_SELECT_TRIALS = MAIN_SCENARIOS * SELECTION_BUDGET
    const val MAIN_EVAL_TRIALS = MAIN_SCENARIOS * SELECTION_BUDGET
    const val MAIN_FINAL_TRIALS = MAIN_SCENARIOS

    /** Confidence is collected on the same 0-100 whole-percent slider as R02. */
    const val CONFIDENCE_MIN = 0
    const val CONFIDENCE_MAX = 100
    /** Diagnostic rating: 1 (not at all) .. 5 (very strongly). */
    const val EVAL_MIN = 1
    const val EVAL_MAX = 5

    const val MIN_RESPONSE_MS = 1_000.0

    const val PARAM_CATALOG_VERSION = "scenarioCatalogVersion"
    const val PARAM_SELECTION = "selectionAlgorithm"
    const val PARAM_MAIN_SCENARIOS = "mainScenarioCount"
    const val PARAM_BUDGET = "selectionBudget"
    const val PARAM_OPTIONS = "optionsPerScenario"
    const val PARAM_EVIDENCE_BALANCE = "evidenceBalance"
    const val PARAM_STRENGTH_BALANCE = "strengthBalance"
    const val PARAM_PHASE_ORDER = "phaseOrder"
    const val PARAM_CONFIDENCE_FORMAT = "confidenceFormat"
    const val PARAM_EVALUATION_FORMAT = "evaluationFormat"
    const val PARAM_MIN_RESPONSE_MS = "minResponseMs"

    const val SELECTION_ALGORITHM = "sha256-order-v1"
    const val EVIDENCE_BALANCE = "two-confirming-two-disconfirming-v1"
    const val STRENGTH_BALANCE = "one-strong-one-weak-per-direction-v1"
    const val PHASE_ORDER = "initial-then-select-eval-per-round-then-final-v1"
    const val CONFIDENCE_FORMAT = "confidence-percent-slider-v1"
    const val EVALUATION_FORMAT = "diagnostic-rating-1-to-5-v1"

    private val protocolDraft = ExperimentProtocol(
        schemaVersion = 1,
        experimentId = ExperimentId(EXPERIMENT_ID),
        protocolVersion = ProtocolVersion(PROTOCOL_VERSION),
        domain = CognitiveDomain.REASONING,
        titleFa = "آزمون سوگیری تأییدی",
        titleEn = "Confirmation Bias Task",
        language = "fa-IR",
        design = DesignSpec(
            practiceTrialCount = PRACTICE_TRIALS,
            readinessTrialCount = READINESS_TRIALS,
            mainTrialCount = MAIN_TRIALS,
            conditionCounts = mapOf(
                PHASE_INITIAL to MAIN_INITIAL_TRIALS,
                PHASE_SELECT to MAIN_SELECT_TRIALS,
                PHASE_EVAL to MAIN_EVAL_TRIALS,
                PHASE_FINAL to MAIN_FINAL_TRIALS,
            ),
            maxConsecutiveSameCondition = 2,
            parameters = mapOf(
                PARAM_CATALOG_VERSION to ConfirmationScenarios.CATALOG_VERSION.toString(),
                PARAM_SELECTION to SELECTION_ALGORITHM,
                PARAM_MAIN_SCENARIOS to MAIN_SCENARIOS.toString(),
                PARAM_BUDGET to SELECTION_BUDGET.toString(),
                PARAM_OPTIONS to OPTIONS_PER_SCENARIO.toString(),
                PARAM_EVIDENCE_BALANCE to EVIDENCE_BALANCE,
                PARAM_STRENGTH_BALANCE to STRENGTH_BALANCE,
                PARAM_PHASE_ORDER to PHASE_ORDER,
                PARAM_CONFIDENCE_FORMAT to CONFIDENCE_FORMAT,
                PARAM_EVALUATION_FORMAT to EVALUATION_FORMAT,
                PARAM_MIN_RESPONSE_MS to MIN_RESPONSE_MS.toInt().toString(),
            ),
        ),
        scoring = ScoringPolicy(
            version = ScoringVersion(SCORING_VERSION),
            reactionTimeMinMs = MIN_RESPONSE_MS,
            reactionTimeMaxMs = Double.MAX_VALUE,
            minimumCorrectTrialsPerCondition = 1,
            // R03 reports descriptive selection, evaluation and revision metrics; no bootstrap.
            bootstrapResamples = 0,
            confidenceLevel = 0.95,
            minimumValidPerCell = 2,
        ),
        dossier = ScientificDossier(
            construct = "رفتار جست‌وجوی شواهد در برابر یک فرضیه: اینکه فرد کدام شاهد را برای بررسی " +
                "انتخاب می‌کند، قوت تشخیصی آن را چگونه ارزیابی می‌کند و اعتمادش را چگونه بازبینی می‌کند.",
            operationalDefinition = "در هر سناریو یک فرضیه و توضیح جایگزین، و چهار شاهد هم‌دسترس " +
                "(دو تأییدکننده و دو ردکننده، هر کدام یک قوی و یک ضعیف) نمایش داده می‌شود. فرد ابتدا " +
                "اعتماد خود را روی مقیاس ۰ تا ۱۰۰ گزارش می‌کند، سپس با بودجهٔ دو انتخاب، شواهد را " +
                "یکی‌یکی انتخاب و قوت تشخیصی هر شاهد را روی مقیاس ۱ تا ۵ ارزیابی می‌کند و در پایان " +
                "بار دیگر اعتماد خود را گزارش می‌کند. شاخص‌ها توصیفی‌اند: تعداد و نرخ انتخاب شواهد " +
                "تأییدکننده در برابر ردکننده با تعدیل فرصت‌های در دسترس، الگوی ترتیب انتخاب، تفاوت " +
                "ارزیابی دو جهت با تعدیل قوت شاهد، و تغییر اعتماد.",
            theoreticalBasis = "پژوهش‌های کلاسیک دربارهٔ آزمون فرضیه نشان می‌دهند افراد اطلاعات " +
                "هم‌سو با فرضیهٔ خود را بیشتر جست‌وجو و مطلوب‌تر ارزیابی می‌کنند (وامسون، ۱۹۶۰؛ " +
                "کلیمن و ها، ۱۹۸۷؛ لرد و همکاران، ۱۹۷۹؛ نیکرسون، ۱۹۹۸). فراتحلیل مواجههٔ گزینشی " +
                "نشان می‌دهد ترجیح اطلاعات هم‌سو با موضع در شرایطی تقویت می‌شود که فرد به موضع خود " +
                "متعهد است (هارت و همکاران، ۲۰۰۹؛ یوناس و همکاران، ۲۰۰۱). استدلال انگیزشی " +
                "(کوندا، ۱۹۹۰) سازوکاری جداگانه برای سوگیری تفسیر و به‌روزرسانی است و با جست‌وجوی " +
                "گزینشی شاهد یکی نیست. این آزمون فقط جست‌وجو، ارزیابی و بازبینی اعتماد را در سطح " +
                "رفتار مشاهده‌شده می‌سنجد و آن‌ها را با یکدیگر ادغام نمی‌کند.",
            primaryReference = ScientificSource(ConfirmationSources.NICKERSON_1998),
            secondaryReferences = listOf(
                ScientificSource(ConfirmationSources.WASON_1960),
                ScientificSource(ConfirmationSources.KLAYMAN_HA_1987),
                ScientificSource(ConfirmationSources.LORD_ROSS_LEPPER_1979),
                ScientificSource(ConfirmationSources.HART_ET_AL_2009),
                ScientificSource(ConfirmationSources.KUNDA_1990),
                ScientificSource(ConfirmationSources.JONAS_ET_AL_2001),
            ),
            knownReliability = "برای این پیاده‌سازی فارسی سنجیده نشده است؛ هیچ ادعای پایایی ندارد.",
            knownValidity = "بر پایهٔ الگوی منتشرشدهٔ جست‌وجوی اطلاعات (سطح شواهد L0). اعتبارسنجی " +
                "روان‌سنجی مستقل انجام نشده و این آزمون برای اندازه‌گیری هوش، توانایی عمومی یا " +
                "برچسب‌زدن فرد به سوگیری طراحی نشده است.",
            limitations = listOf(
                "چهار سناریو با دو انتخاب در هر کدام برای برآورد پایدار یک تفاوت فردی کافی نیست؛ " +
                    "نتیجه فقط یک توصیف در سطح جلسه است.",
                "انتخاب شواهد تأییدکننده همیشه سوگیری نیست: وقتی پیشین فرد مستدل است، بررسی شواهد " +
                    "هم‌سو می‌تواند انتخاب منطقی اطلاعات باشد. این آزمون نمی‌تواند ترجیح تأییدی را " +
                    "از جست‌وجوی عقلانی تفکیک کند.",
                "این آزمون جست‌وجوی شواهد را می‌سنجد، نه سوگیری تفسیر، سوگیری به‌روزرسانی یا استدلال " +
                    "انگیزشی را؛ این سازه‌ها با هم یکی نیستند.",
                "قوت شاهد فقط دو سطح نظم‌یافته (قوی و ضعیف) دارد و نسبت درست‌نمایی کالیبره‌شده نیست.",
                "متن سناریوها و ترجمهٔ فارسی آن‌ها نیازمند اعتبارسنجی مستقل است.",
            ),
            targetPopulation = "بزرگسالان ۱۸ سال و بالاتر.",
        ),
        protocolHash = ProtocolHash("0".repeat(64)),
    )

    val protocol: ExperimentProtocol by lazy {
        protocolDraft.copy(protocolHash = ProtocolHash(ProtocolHasher.hash(protocolDraft)))
    }
}
