package com.observer.experiments.baserate

import com.observer.core.model.ReasoningTrial

/** Real citations supporting the paradigm. No citation is invented or claimed as validation. */
object BaseRateSources {
    const val KAHNEMAN_TVERSKY_1973 =
        "Kahneman, D., & Tversky, A. (1973). On the psychology of prediction. " +
            "Psychological Review, 80(4), 237-251."
    const val TVERSKY_KAHNEMAN_1974 =
        "Tversky, A., & Kahneman, D. (1974). Judgment under uncertainty: Heuristics and biases. " +
            "Science, 185(4157), 1124-1131."
    const val CASSCELLS_1978 =
        "Casscells, W., Schoenberger, A., & Graboys, T. (1978). Interpretation by physicians " +
            "of clinical laboratory results. New England Journal of Medicine, 299(18), 999-1001."
    const val BAR_HILLEL_1980 =
        "Bar-Hillel, M. (1980). The base-rate fallacy in probability judgments. " +
            "Acta Psychologica, 44(3), 211-233."
    const val EDDY_1982 =
        "Eddy, D. M. (1982). Probabilistic reasoning in clinical medicine: Problems and " +
            "opportunities. In D. Kahneman, P. Slovic, & A. Tversky (Eds.), Judgment under " +
            "uncertainty: Heuristics and biases (pp. 249-267). Cambridge University Press."
    const val GIGERENZER_HOFFRAGE_1995 =
        "Gigerenzer, G., & Hoffrage, U. (1995). How to improve Bayesian reasoning without " +
            "instruction: Frequency formats. Psychological Review, 102(4), 684-704."
    const val COSMIDES_TOOBY_1996 =
        "Cosmides, L., & Tooby, J. (1996). Are humans good intuitive statisticians after all? " +
            "Rethinking some conclusions from the literature on judgment under uncertainty. " +
            "Cognition, 58(1), 1-73."
}

/**
 * The shipped R01 content.
 *
 * Every scenario declares only its rates, its wording and its sources; the options, the
 * normative answer and the explanation are derived by [scenario]. The two main pools are
 * larger than the number of trials drawn from them, so the session seed selects which items a
 * participant sees as well as their order.
 */
object BaseRateScenarios {

    const val CATALOG_VERSION = 1

    /** Trials drawn per family in the main block. */
    const val MAIN_PER_FAMILY = 6

    private val conflicting: List<ReasoningTrial> = listOf(
        scenario(
            id = "med-rare-lung",
            family = ReasoningTrial.FAMILY_CONFLICTING,
            prevalence = 0.01,
            sensitivity = 0.95,
            falsePositiveRate = 0.05,
            difficulty = 2,
            vignetteFa = "یک بیمار با سرفهٔ خشک و خستگی به کلینیک مراجعه کرده و نتیجهٔ آزمون غربالگری او مثبت شده است.",
            vignetteEn = "A patient with a dry cough and fatigue visits a clinic, and their screening test comes back positive.",
            conditionFa = "بیماری ریوی نادری",
            conditionEn = "a rare lung disease",
            sources = listOf(BaseRateSources.TVERSKY_KAHNEMAN_1974, BaseRateSources.CASSCELLS_1978),
        ),
        scenario(
            id = "phishing-email",
            family = ReasoningTrial.FAMILY_CONFLICTING,
            prevalence = 0.005,
            sensitivity = 0.99,
            falsePositiveRate = 0.02,
            difficulty = 2,
            vignetteFa = "سیستم ایمیل سازمانی یک پیام را به‌عنوان مشکوک علامت زده است.",
            vignetteEn = "An organisation's email system has flagged a message as suspicious.",
            conditionFa = "ایمیل فیشینگ",
            conditionEn = "a phishing email",
            sources = listOf(BaseRateSources.KAHNEMAN_TVERSKY_1973, BaseRateSources.BAR_HILLEL_1980),
        ),
        scenario(
            id = "baggage-scanner",
            family = ReasoningTrial.FAMILY_CONFLICTING,
            prevalence = 0.002,
            sensitivity = 0.92,
            falsePositiveRate = 0.01,
            difficulty = 2,
            vignetteFa = "اسکنر فرودگاه برای یک چمدان هشدار داده است.",
            vignetteEn = "An airport scanner has raised an alarm for a suitcase.",
            conditionFa = "شیء ممنوعه در چمدان",
            conditionEn = "a prohibited item in the bag",
            sources = listOf(BaseRateSources.BAR_HILLEL_1980, BaseRateSources.TVERSKY_KAHNEMAN_1974),
        ),
        scenario(
            id = "chip-defect",
            family = ReasoningTrial.FAMILY_CONFLICTING,
            prevalence = 0.005,
            sensitivity = 0.80,
            falsePositiveRate = 0.03,
            difficulty = 1,
            vignetteFa = "آزمون کیفیت یک تراشه در خط تولید را معیوب علامت زده است.",
            vignetteEn = "A quality test has flagged a chip on the production line as defective.",
            conditionFa = "تراشهٔ معیوب",
            conditionEn = "a defective chip",
            sources = listOf(BaseRateSources.KAHNEMAN_TVERSKY_1973, BaseRateSources.EDDY_1982),
        ),
        scenario(
            id = "genetic-variant",
            family = ReasoningTrial.FAMILY_CONFLICTING,
            prevalence = 0.015,
            sensitivity = 0.92,
            falsePositiveRate = 0.06,
            difficulty = 3,
            vignetteFa = "نتیجهٔ یک آزمون ژنتیک برای یک گونهٔ نادر مثبت شده است.",
            vignetteEn = "A genetic test for a rare variant has come back positive.",
            conditionFa = "گونهٔ ژنتیکی نادر",
            conditionEn = "a rare genetic variant",
            sources = listOf(BaseRateSources.CASSCELLS_1978, BaseRateSources.EDDY_1982),
        ),
        scenario(
            id = "card-fraud",
            family = ReasoningTrial.FAMILY_CONFLICTING,
            prevalence = 0.04,
            sensitivity = 0.88,
            falsePositiveRate = 0.08,
            difficulty = 2,
            vignetteFa = "مدل بانکی یک تراکنش را مشکوک به تقلب علامت زده است.",
            vignetteEn = "A bank's model has flagged a transaction as suspected fraud.",
            conditionFa = "تراکنش تقلبی",
            conditionEn = "a fraudulent transaction",
            sources = listOf(BaseRateSources.KAHNEMAN_TVERSKY_1973, BaseRateSources.BAR_HILLEL_1980),
        ),
        scenario(
            id = "workplace-screening",
            family = ReasoningTrial.FAMILY_CONFLICTING,
            prevalence = 0.008,
            sensitivity = 0.97,
            falsePositiveRate = 0.03,
            difficulty = 2,
            vignetteFa = "نتیجهٔ یک آزمون دورهٔ محیط کار مثبت شده است.",
            vignetteEn = "A routine workplace screening test has come back positive.",
            conditionFa = "مصرف مادهٔ ممنوعه",
            conditionEn = "recent substance use",
            sources = listOf(BaseRateSources.CASSCELLS_1978, BaseRateSources.TVERSKY_KAHNEMAN_1974),
        ),
        scenario(
            id = "server-intrusion",
            family = ReasoningTrial.FAMILY_CONFLICTING,
            prevalence = 0.02,
            sensitivity = 0.90,
            falsePositiveRate = 0.05,
            difficulty = 2,
            vignetteFa = "سیستم تشخیص نفوذ یک نشست را به‌عنوان حمله علامت زده است.",
            vignetteEn = "An intrusion-detection system has flagged a session as an attack.",
            conditionFa = "نفوذ واقعی به سرور",
            conditionEn = "a real server intrusion",
            sources = listOf(BaseRateSources.BAR_HILLEL_1980, BaseRateSources.KAHNEMAN_TVERSKY_1973),
        ),
    )

    private val aligned: List<ReasoningTrial> = listOf(
        scenario(
            id = "dental-caries",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.30,
            sensitivity = 0.80,
            falsePositiveRate = 0.15,
            difficulty = 1,
            vignetteFa = "در یک معاینهٔ دندان‌پزشکی، آزمون تصویری پوسیدگی مثبت شده است.",
            vignetteEn = "During a dental check-up, an imaging test for decay has come back positive.",
            conditionFa = "پوسیدگی دندان",
            conditionEn = "dental caries",
            sources = listOf(BaseRateSources.GIGERENZER_HOFFRAGE_1995, BaseRateSources.EDDY_1982),
        ),
        scenario(
            id = "allergic-rhinitis",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.40,
            sensitivity = 0.65,
            falsePositiveRate = 0.15,
            difficulty = 1,
            vignetteFa = "بیماری با عطسه و آبریزش بینی به درمانگاه مراجعه کرده و پرسش‌نامهٔ غربالگری او مثبت شده است.",
            vignetteEn = "A patient with sneezing and a runny nose visits a clinic, and their screening questionnaire is positive.",
            conditionFa = "رینیت آلرژیک",
            conditionEn = "allergic rhinitis",
            sources = listOf(BaseRateSources.COSMIDES_TOOBY_1996, BaseRateSources.GIGERENZER_HOFFRAGE_1995),
        ),
        scenario(
            id = "vitamin-d",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.45,
            sensitivity = 0.60,
            falsePositiveRate = 0.15,
            difficulty = 1,
            vignetteFa = "نتیجهٔ یک آزمون خانگی برای کمبود ویتامین D مثبت شده است.",
            vignetteEn = "A home test for vitamin D deficiency has come back positive.",
            conditionFa = "کمبود ویتامین D",
            conditionEn = "vitamin D deficiency",
            sources = listOf(BaseRateSources.GIGERENZER_HOFFRAGE_1995, BaseRateSources.BAR_HILLEL_1980),
        ),
        scenario(
            id = "iron-deficiency",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.35,
            sensitivity = 0.75,
            falsePositiveRate = 0.20,
            difficulty = 1,
            vignetteFa = "آزمون غربالگری خون برای کم‌خونی مثبت شده است.",
            vignetteEn = "A blood screening test for anaemia has come back positive.",
            conditionFa = "کم‌خونی فقر آهن",
            conditionEn = "iron-deficiency anaemia",
            sources = listOf(BaseRateSources.EDDY_1982, BaseRateSources.CASSCELLS_1978),
        ),
        scenario(
            id = "hypertension",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.60,
            sensitivity = 0.70,
            falsePositiveRate = 0.30,
            difficulty = 2,
            vignetteFa = "دستگاه فشار خون خانگی برای یک فرد، فشار بالا ثبت کرده است.",
            vignetteEn = "A home blood-pressure monitor has recorded a high reading for one person.",
            conditionFa = "فشار خون بالا",
            conditionEn = "hypertension",
            sources = listOf(BaseRateSources.COSMIDES_TOOBY_1996, BaseRateSources.EDDY_1982),
        ),
        scenario(
            id = "sleep-apnea",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.25,
            sensitivity = 0.85,
            falsePositiveRate = 0.10,
            difficulty = 2,
            vignetteFa = "نتیجهٔ یک پرسش‌نامهٔ غربالگری خواب مثبت شده است.",
            vignetteEn = "A sleep screening questionnaire has come back positive.",
            conditionFa = "آپنهٔ خواب",
            conditionEn = "sleep apnoea",
            sources = listOf(BaseRateSources.GIGERENZER_HOFFRAGE_1995, BaseRateSources.CASSCELLS_1978),
        ),
        scenario(
            id = "hearing-loss",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.30,
            sensitivity = 0.75,
            falsePositiveRate = 0.20,
            difficulty = 1,
            vignetteFa = "آزمون شنوایی‌سنجی یک فرد در محل کار مثبت شده است.",
            vignetteEn = "A workplace hearing test has come back positive.",
            conditionFa = "کم‌شنوایی",
            conditionEn = "hearing loss",
            sources = listOf(BaseRateSources.BAR_HILLEL_1980, BaseRateSources.EDDY_1982),
        ),
        scenario(
            id = "anemia-pregnancy",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.45,
            sensitivity = 0.55,
            falsePositiveRate = 0.15,
            difficulty = 2,
            vignetteFa = "آزمون غربالگری کم‌خونی برای یک بارداری مثبت شده است.",
            vignetteEn = "An anaemia screening test in pregnancy has come back positive.",
            conditionFa = "کم‌خونی در بارداری",
            conditionEn = "anaemia in pregnancy",
            sources = listOf(BaseRateSources.EDDY_1982, BaseRateSources.COSMIDES_TOOBY_1996),
        ),
    )

    private val practice: List<ReasoningTrial> = listOf(
        scenario(
            id = "practice-common-clinic",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.25,
            sensitivity = 0.85,
            falsePositiveRate = 0.10,
            difficulty = 1,
            vignetteFa = "در یک کلینیک، آزمون غربالگری یک بیمار مثبت شده است.",
            vignetteEn = "In a clinic, a patient's screening test has come back positive.",
            conditionFa = "بیماری شایع",
            conditionEn = "a common condition",
            sources = listOf(BaseRateSources.EDDY_1982, BaseRateSources.GIGERENZER_HOFFRAGE_1995),
        ),
        scenario(
            id = "practice-common-infection",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.20,
            sensitivity = 0.90,
            falsePositiveRate = 0.05,
            difficulty = 1,
            vignetteFa = "نتیجهٔ آزمون یک عفونت شایع مثبت شده است.",
            vignetteEn = "A test for a common infection has come back positive.",
            conditionFa = "عفونت شایع",
            conditionEn = "a common infection",
            sources = listOf(BaseRateSources.CASSCELLS_1978, BaseRateSources.EDDY_1982),
        ),
        scenario(
            id = "practice-rare-condition",
            family = ReasoningTrial.FAMILY_CONFLICTING,
            prevalence = 0.04,
            sensitivity = 0.90,
            falsePositiveRate = 0.10,
            difficulty = 1,
            vignetteFa = "آزمون برای یک بیماری نادر مثبت شده است.",
            vignetteEn = "A test for a rare disease has come back positive.",
            conditionFa = "بیماری نادر",
            conditionEn = "a rare disease",
            sources = listOf(BaseRateSources.TVERSKY_KAHNEMAN_1974, BaseRateSources.CASSCELLS_1978),
        ),
    )

    private val readiness: List<ReasoningTrial> = listOf(
        scenario(
            id = "ready-mild-condition",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.10,
            sensitivity = 0.90,
            falsePositiveRate = 0.05,
            difficulty = 1,
            vignetteFa = "آزمون غربالگری یک بیماری خفیف مثبت شده است.",
            vignetteEn = "A screening test for a mild condition has come back positive.",
            conditionFa = "بیماری خفیف",
            conditionEn = "a mild condition",
            sources = listOf(BaseRateSources.EDDY_1982, BaseRateSources.BAR_HILLEL_1980),
        ),
        scenario(
            id = "ready-common-condition",
            family = ReasoningTrial.FAMILY_ALIGNED,
            prevalence = 0.40,
            sensitivity = 0.70,
            falsePositiveRate = 0.30,
            difficulty = 1,
            vignetteFa = "آزمون یک عارضهٔ شایع مثبت شده است.",
            vignetteEn = "A test for a common condition has come back positive.",
            conditionFa = "عارضهٔ شایع",
            conditionEn = "a common condition",
            sources = listOf(BaseRateSources.GIGERENZER_HOFFRAGE_1995, BaseRateSources.COSMIDES_TOOBY_1996),
        ),
    )

    /** The practice block, in fixed order, so every participant sees the same introduction. */
    val practiceTrials: List<ReasoningTrial> = practice

    /** The readiness block, in fixed order. */
    val readinessTrials: List<ReasoningTrial> = readiness

    /** Main-block pool for base-rate–evidence conflicts, at least [MAIN_PER_FAMILY] long. */
    val conflictingPool: List<ReasoningTrial> = conflicting

    /** Main-block pool for base-rate–evidence agreement, at least [MAIN_PER_FAMILY] long. */
    val alignedPool: List<ReasoningTrial> = aligned

    /** Every scenario the catalogue ships, for lookup and validation. */
    val all: List<ReasoningTrial> = practice + readiness + conflicting + aligned

    init {
        require(all.map { it.scenarioId }.distinct().size == all.size) { "scenario ids must be unique" }
        require(conflicting.size >= MAIN_PER_FAMILY) { "conflicting pool is too small" }
        require(aligned.size >= MAIN_PER_FAMILY) { "aligned pool is too small" }
    }

    fun byId(id: String): ReasoningTrial? = all.firstOrNull { it.scenarioId == id }
}
