package com.observer.experiments.bayes

import com.observer.core.model.BayesEvidence
import com.observer.core.model.BayesTrial

/**
 * The R02 catalogue.
 *
 * Each main scenario has two sequential evidence items. The pool holds three scenarios per
 * family; a session draws two per family (six scenarios, twelve main steps). Practice is fixed
 * and shows one increasing and one decreasing scenario, so the interface and both update
 * directions are learned before the main block. Readiness shows one mixed scenario.
 *
 * The content version is a hashed protocol parameter: editing any scenario must increment
 * [CATALOG_VERSION], otherwise the protocol identity would silently stay the same.
 */
object BayesScenarios {

    const val CATALOG_VERSION = 1
    const val SCENARIO_VERSION = 1

    private fun ev(
        fa: String,
        en: String,
        givenHypothesis: Double,
        givenAlternative: Double,
    ): BayesEvidence = BayesEvidence(
        labelFa = fa,
        labelEn = en,
        givenHypothesis = givenHypothesis,
        givenAlternative = givenAlternative,
    )

    private fun scenario(
        id: String,
        family: String,
        prior: Double,
        difficulty: Int,
        hypothesisFa: String,
        hypothesisEn: String,
        alternativeFa: String,
        alternativeEn: String,
        contextFa: String,
        contextEn: String,
        first: BayesEvidence,
        second: BayesEvidence,
    ): BayesScenario = BayesScenario(
        id = id,
        version = SCENARIO_VERSION,
        family = family,
        hypothesisFa = hypothesisFa,
        hypothesisEn = hypothesisEn,
        alternativeFa = alternativeFa,
        alternativeEn = alternativeEn,
        contextFa = contextFa,
        contextEn = contextEn,
        prior = prior,
        evidence = listOf(first, second),
        difficulty = difficulty,
        sources = listOf(BayesSources.BAYES_1763, BayesSources.HOGARTH_EINHORN_1992),
    )

    val practice: List<BayesScenario> = listOf(
        scenario(
            id = "practice-flu",
            family = BayesTrial.FAMILY_INCREASING,
            prior = 0.30,
            difficulty = 1,
            hypothesisFa = "این دانشجو آنفلوآنزا دارد",
            hypothesisEn = "This student has influenza",
            alternativeFa = "این دانشجو آنفلوآنزا ندارد",
            alternativeEn = "This student does not have influenza",
            contextFa = "برای تمرین، دانشجویی با علائم شبیه آنفلوآنزا به مرکز بهداشت آمده است.",
            contextEn = "For practice, a student with flu-like symptoms visits the health centre.",
            first = ev(
                "دمای بدن او ۳۸٫۵ درجه است.",
                "The student's temperature is 38.5°C.",
                0.70,
                0.30,
            ),
            second = ev(
                "آزمایش سریع آنفلوآنزا مثبت است.",
                "A rapid influenza test is positive.",
                0.80,
                0.40,
            ),
        ),
        scenario(
            id = "practice-laptop",
            family = BayesTrial.FAMILY_DECREASING,
            prior = 0.70,
            difficulty = 1,
            hypothesisFa = "این لپ‌تاپ به بدافزار آلوده است",
            hypothesisEn = "This laptop is infected with malware",
            alternativeFa = "این لپ‌تاپ به بدافزار آلوده نیست",
            alternativeEn = "This laptop is not infected with malware",
            contextFa = "برای تمرین، وضعیت لپ‌تاپی را بررسی می‌کنیم که کاربر از کندی آن شکایت دارد.",
            contextEn = "For practice, we examine a laptop whose user complains that it is slow.",
            first = ev(
                "اسکن کامل ضدبدافزار هیچ تهدیدی پیدا نمی‌کند.",
                "A full antivirus scan finds no threat.",
                0.30,
                0.60,
            ),
            second = ev(
                "مصرف پردازنده پس از بستن برنامه‌های پس‌زمینه عادی می‌شود.",
                "CPU use returns to normal after closing background apps.",
                0.20,
                0.70,
            ),
        ),
    )

    val readiness: List<BayesScenario> = listOf(
        scenario(
            id = "readiness-project",
            family = BayesTrial.FAMILY_MIXED,
            prior = 0.50,
            difficulty = 1,
            hypothesisFa = "این پروژه در موعد مقرر تحویل داده می‌شود",
            hypothesisEn = "This project will be delivered on time",
            alternativeFa = "این پروژه در موعد مقرر تحویل داده نمی‌شود",
            alternativeEn = "This project will not be delivered on time",
            contextFa = "این کوشش آماده‌سازی یک پروژهٔ نرم‌افزاری را دنبال می‌کند. دو شاهد پشت سر هم می‌رسند.",
            contextEn = "This readiness trial follows a software project. Two pieces of evidence arrive in sequence.",
            first = ev(
                "نخستین نقطهٔ عطف پروژه با موفقیت تکمیل می‌شود.",
                "The first project milestone is completed successfully.",
                0.80,
                0.40,
            ),
            second = ev(
                "تأمین‌کنندهٔ اصلی تحویل مؤلفه را دو ماه عقب می‌اندازد.",
                "The main supplier delays a component by two months.",
                0.30,
                0.70,
            ),
        ),
    )

    private val increasingPool: List<BayesScenario> = listOf(
        scenario(
            id = "flu-clinic",
            family = BayesTrial.FAMILY_INCREASING,
            prior = 0.18,
            difficulty = 2,
            hypothesisFa = "این بیمار به آنفلوآنزا مبتلاست",
            hypothesisEn = "This patient has influenza",
            alternativeFa = "این بیمار به آنفلوآنزا مبتلا نیست",
            alternativeEn = "This patient does not have influenza",
            contextFa = "فصل آنفلوآنزاست. بیماری با تب و سرفهٔ خشک به درمانگاه آمده و هنوز آزمایشی نداده است.",
            contextEn = "It is influenza season. A patient with fever and a dry cough comes to the clinic and has not yet been tested.",
            first = ev(
                "در معاینه، تب ۳۹ درجه و سرفهٔ خشک دیده می‌شود.",
                "On examination the patient has a fever of 39°C and a dry cough.",
                0.72,
                0.24,
            ),
            second = ev(
                "آزمایش سریع آنفلوآنزا مثبت است.",
                "A rapid influenza test is positive.",
                0.90,
                0.30,
            ),
        ),
        scenario(
            id = "server-breach",
            family = BayesTrial.FAMILY_INCREASING,
            prior = 0.10,
            difficulty = 3,
            hypothesisFa = "سرور شرکت مورد نفوذ قرار گرفته است",
            hypothesisEn = "The company server has been breached",
            alternativeFa = "سرور شرکت مورد نفوذ قرار نگرفته است",
            alternativeEn = "The company server has not been breached",
            contextFa = "تیم امنیت یک شرکت در حال بررسی هشدارهای تازهٔ شبکه است و هنوز دربارهٔ نفوذ مطمئن نیست.",
            contextEn = "A company's security team is reviewing new network alerts and is not yet sure whether a breach occurred.",
            first = ev(
                "در گزارش ورود، یک ورود موفق از کشوری غیرمنتظره دیده می‌شود.",
                "The login log shows a successful login from an unexpected country.",
                0.65,
                0.20,
            ),
            second = ev(
                "سامانهٔ ضدبدافزار یک فایل مخرب را در حافظهٔ سرور شناسایی می‌کند.",
                "The anti-malware system detects a malicious file in server memory.",
                0.80,
                0.25,
            ),
        ),
        scenario(
            id = "cache-failure",
            family = BayesTrial.FAMILY_INCREASING,
            prior = 0.35,
            difficulty = 2,
            hypothesisFa = "کندی سرویس از لایهٔ کش ناشی شده است",
            hypothesisEn = "The slowdown comes from the cache layer",
            alternativeFa = "کندی سرویس از لایهٔ کش ناشی نشده است",
            alternativeEn = "The slowdown does not come from the cache layer",
            contextFa = "یک سرویس آنلاین کند شده است. تیم فنی دو توضیح ممکن را بررسی می‌کند: مشکل لایهٔ کش یا مشکل پایگاه داده.",
            contextEn = "An online service has slowed down. The engineering team is considering two explanations: the cache layer or the database.",
            first = ev(
                "پس از پاک کردن کش، زمان پاسخ صفحه‌ها موقتاً بهتر می‌شود.",
                "After clearing the cache, page response times improve temporarily.",
                0.70,
                0.30,
            ),
            second = ev(
                "گزارش خطا نشان می‌دهد کلیدهای کش با نسخهٔ قدیمی داده پر شده‌اند.",
                "The error log shows cache keys filled with stale data.",
                0.85,
                0.40,
            ),
        ),
    )

    private val decreasingPool: List<BayesScenario> = listOf(
        scenario(
            id = "sensor-drift",
            family = BayesTrial.FAMILY_DECREASING,
            prior = 0.55,
            difficulty = 2,
            hypothesisFa = "حسگر دما از کالیبراسیون خارج شده است",
            hypothesisEn = "The temperature sensor is out of calibration",
            alternativeFa = "حسگر دما درست کالیبره است",
            alternativeEn = "The temperature sensor is correctly calibrated",
            contextFa = "حسگر دمای اتاق سرور عددی غیرعادی نشان می‌دهد. تیم تأسیسات باید تشخیص دهد حسگر از کالیبراسیون خارج شده یا اتاق واقعاً گرم شده است.",
            contextEn = "A server-room temperature sensor shows an unusual reading. Facilities must decide whether the sensor is out of calibration or the room is genuinely hot.",
            first = ev(
                "دمای نمایش‌داده‌شده با دماسنج مرجع دیگری مطابق است.",
                "The displayed temperature agrees with a second reference thermometer.",
                0.35,
                0.70,
            ),
            second = ev(
                "دو حسگر دیگر در همان اتاق همین دما را ثبت می‌کنند.",
                "Two other sensors in the same room record the same temperature.",
                0.40,
                0.70,
            ),
        ),
        scenario(
            id = "market-downturn",
            family = BayesTrial.FAMILY_DECREASING,
            prior = 0.60,
            difficulty = 3,
            hypothesisFa = "بازار در ماه‌های آینده وارد رکود می‌شود",
            hypothesisEn = "The market will enter a downturn in the coming months",
            alternativeFa = "بازار در ماه‌های آینده وارد رکود نمی‌شود",
            alternativeEn = "The market will not enter a downturn in the coming months",
            contextFa = "یک تحلیلگر چشم‌انداز بازار را بررسی می‌کند. پیش‌بینی اولیه احتمال رکود را بالا می‌داند، اما داده‌های تازه می‌رسند.",
            contextEn = "An analyst is reviewing the market outlook. The initial forecast puts a high probability on a downturn, but new data arrive.",
            first = ev(
                "شاخص پیشروِ فعالیت اقتصادی برای دومین ماه متوالی رشد می‌کند.",
                "The leading economic-activity index rises for a second consecutive month.",
                0.30,
                0.65,
            ),
            second = ev(
                "گزارش اشتغال افزایش قوی استخدام را نشان می‌دهد.",
                "The employment report shows strong hiring.",
                0.35,
                0.70,
            ),
        ),
        scenario(
            id = "allergy-panel",
            family = BayesTrial.FAMILY_DECREASING,
            prior = 0.70,
            difficulty = 2,
            hypothesisFa = "این کودک به بادام‌زمینی حساسیت دارد",
            hypothesisEn = "This child is allergic to peanuts",
            alternativeFa = "این کودک به بادام‌زمینی حساسیت ندارد",
            alternativeEn = "This child is not allergic to peanuts",
            contextFa = "والدین کودکی با سابقهٔ واکنش پوستی، برای بررسی حساسیت به بادام‌زمینی به درمانگاه آمده‌اند.",
            contextEn = "Parents bring a child with a history of skin reactions to the clinic for a peanut-allergy assessment.",
            first = ev(
                "معاینهٔ پوست هیچ نشانهٔ فعالی از واکنش آلرژیک نشان نمی‌دهد.",
                "The skin examination shows no active signs of an allergic reaction.",
                0.25,
                0.60,
            ),
            second = ev(
                "آزمایش خونی اختصاصی بادام‌زمینی منفی است.",
                "A peanut-specific blood test is negative.",
                0.20,
                0.65,
            ),
        ),
    )

    private val mixedPool: List<BayesScenario> = listOf(
        scenario(
            id = "startup-pilot",
            family = BayesTrial.FAMILY_MIXED,
            prior = 0.30,
            difficulty = 2,
            hypothesisFa = "این استارتاپ در سال آینده سودده می‌شود",
            hypothesisEn = "This startup will be profitable next year",
            alternativeFa = "این استارتاپ در سال آینده سودده نمی‌شود",
            alternativeEn = "This startup will not be profitable next year",
            contextFa = "یک سرمایه‌گذار یک استارتاپ را بررسی می‌کند. شواهد به‌تدریج از تیم محصول و بازار می‌رسند.",
            contextEn = "An investor is evaluating a startup. Evidence arrives in sequence from the product team and the market.",
            first = ev(
                "پایلوت با سه مشتری بزرگ نرخ تبدیل بالایی نشان می‌دهد.",
                "A pilot with three large customers shows a high conversion rate.",
                0.60,
                0.24,
            ),
            second = ev(
                "مدیر ارشد فنی به‌طور ناگهانی تیم را ترک می‌کند.",
                "The chief technology officer suddenly leaves the team.",
                0.35,
                0.70,
            ),
        ),
        scenario(
            id = "remission-scan",
            family = BayesTrial.FAMILY_MIXED,
            prior = 0.55,
            difficulty = 3,
            hypothesisFa = "بیماری در این بیمار در حال فروکش کردن است",
            hypothesisEn = "The disease is subsiding in this patient",
            alternativeFa = "بیماری در این بیمار در حال فروکش کردن نیست",
            alternativeEn = "The disease is not subsiding in this patient",
            contextFa = "پزشک روند درمان یک بیماری مزمن را پیگیری می‌کند و پس از هر نتیجه ارزیابی خود را به‌روز می‌کند.",
            contextEn = "A physician follows the treatment of a chronic disease and updates the assessment after each result.",
            first = ev(
                "شاخص التهابی خون به‌طور محسوس کاهش یافته است.",
                "The blood inflammatory marker has fallen noticeably.",
                0.72,
                0.36,
            ),
            second = ev(
                "تصویربرداری تازه یک ضایعهٔ کوچک جدید نشان می‌دهد.",
                "New imaging shows a small new lesion.",
                0.40,
                0.75,
            ),
        ),
        scenario(
            id = "outbreak-control",
            family = BayesTrial.FAMILY_MIXED,
            prior = 0.50,
            difficulty = 3,
            hypothesisFa = "شیوع بیماری در شهر در حال کنترل است",
            hypothesisEn = "The outbreak in the city is coming under control",
            alternativeFa = "شیوع بیماری در شهر در حال کنترل نیست",
            alternativeEn = "The outbreak in the city is not coming under control",
            contextFa = "ستاد بهداشت شهر هر هفته وضعیت شیوع را بررسی می‌کند. شواهد می‌توانند در جهت‌های متفاوت حرکت کنند.",
            contextEn = "The city health team reviews the outbreak every week. Evidence can move in different directions.",
            first = ev(
                "شمار موارد جدید در دو هفتهٔ گذشته کاهش یافته است.",
                "The number of new cases has fallen over the past two weeks.",
                0.45,
                0.75,
            ),
            second = ev(
                "کارآزمایی واکسن اثربخشی بالایی در پیشگیری از موارد شدید نشان می‌دهد.",
                "A vaccine trial shows high efficacy against severe cases.",
                0.85,
                0.40,
            ),
        ),
    )

    val mainPool: List<BayesScenario> = increasingPool + decreasingPool + mixedPool

    private val all: List<BayesScenario> = practice + readiness + mainPool

    private val byId: Map<String, BayesScenario> = all.associateBy { it.id }

    fun byId(id: String): BayesScenario? = byId[id]

    val practiceIncreasing: BayesScenario get() = practice[0]
    val practiceDecreasing: BayesScenario get() = practice[1]
}
