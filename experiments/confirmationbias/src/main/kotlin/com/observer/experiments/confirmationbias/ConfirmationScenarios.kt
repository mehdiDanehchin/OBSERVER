package com.observer.experiments.confirmationbias

import com.observer.core.model.ConfirmationEvidenceOption

/**
 * The R03 scenario catalogue.
 *
 * Every scenario has four evidence options in a fixed authored order: one strong confirming, one
 * weak disconfirming, one strong disconfirming and one weak confirming. The order is not sorted by
 * direction, and the option labels name an inspection, never a conclusion, so the direction of an
 * option is not readable from its presentation.
 *
 * The content version is a hashed protocol parameter: editing any scenario requires incrementing
 * [CATALOG_VERSION], otherwise the protocol identity would silently stay the same.
 */
object ConfirmationScenarios {

    const val CATALOG_VERSION = 1
    const val SCENARIO_VERSION = 1

    private fun confirmingStrong(
        id: String,
        labelFa: String,
        labelEn: String,
        findingFa: String,
        findingEn: String,
    ) = ConfirmationEvidenceOption(
        id = id,
        direction = ConfirmationEvidenceOption.DIRECTION_CONFIRMING,
        strength = ConfirmationEvidenceOption.STRENGTH_STRONG,
        labelFa = labelFa,
        labelEn = labelEn,
        findingFa = findingFa,
        findingEn = findingEn,
    )

    private fun confirmingWeak(
        id: String,
        labelFa: String,
        labelEn: String,
        findingFa: String,
        findingEn: String,
    ) = ConfirmationEvidenceOption(
        id = id,
        direction = ConfirmationEvidenceOption.DIRECTION_CONFIRMING,
        strength = ConfirmationEvidenceOption.STRENGTH_WEAK,
        labelFa = labelFa,
        labelEn = labelEn,
        findingFa = findingFa,
        findingEn = findingEn,
    )

    private fun disconfirmingStrong(
        id: String,
        labelFa: String,
        labelEn: String,
        findingFa: String,
        findingEn: String,
    ) = ConfirmationEvidenceOption(
        id = id,
        direction = ConfirmationEvidenceOption.DIRECTION_DISCONFIRMING,
        strength = ConfirmationEvidenceOption.STRENGTH_STRONG,
        labelFa = labelFa,
        labelEn = labelEn,
        findingFa = findingFa,
        findingEn = findingEn,
    )

    private fun disconfirmingWeak(
        id: String,
        labelFa: String,
        labelEn: String,
        findingFa: String,
        findingEn: String,
    ) = ConfirmationEvidenceOption(
        id = id,
        direction = ConfirmationEvidenceOption.DIRECTION_DISCONFIRMING,
        strength = ConfirmationEvidenceOption.STRENGTH_WEAK,
        labelFa = labelFa,
        labelEn = labelEn,
        findingFa = findingFa,
        findingEn = findingEn,
    )

    private fun scenario(
        id: String,
        difficulty: Int,
        hypothesisFa: String,
        hypothesisEn: String,
        alternativeFa: String,
        alternativeEn: String,
        contextFa: String,
        contextEn: String,
        cStrong: ConfirmationEvidenceOption,
        dWeak: ConfirmationEvidenceOption,
        dStrong: ConfirmationEvidenceOption,
        cWeak: ConfirmationEvidenceOption,
    ): ConfirmationScenario = ConfirmationScenario(
        id = id,
        version = SCENARIO_VERSION,
        hypothesisFa = hypothesisFa,
        hypothesisEn = hypothesisEn,
        alternativeFa = alternativeFa,
        alternativeEn = alternativeEn,
        contextFa = contextFa,
        contextEn = contextEn,
        options = listOf(cStrong, dWeak, dStrong, cWeak),
        difficulty = difficulty,
        sources = listOf(
            ConfirmationSources.NICKERSON_1998,
            ConfirmationSources.KLAYMAN_HA_1987,
            ConfirmationSources.HART_ET_AL_2009,
        ),
    )

    private val practiceScenario: ConfirmationScenario = scenario(
        id = "practice-flat-tyre",
        difficulty = 1,
        hypothesisFa = "علت پنچری تایر، میخ بوده است",
        hypothesisEn = "A nail caused the tyre puncture",
        alternativeFa = "علت پنچری تایر، کم‌بادی ساده بوده است",
        alternativeEn = "The puncture was caused by simple under-inflation",
        contextFa = "خودروی شما در راه دچار پنچری شد. دو توضیح ممکن برای این رویداد وجود دارد.",
        contextEn = "Your car got a flat tyre on the way. There are two possible explanations.",
        cStrong = confirmingStrong(
            "o1",
            "بررسی آج تایر از نزدیک",
            "Inspect the tyre tread closely",
            "یک میخ فلزی در آج تایر دیده می‌شود و سوراخ همان‌جاست.",
            "A metal nail is visible in the tread and the puncture is exactly there.",
        ),
        dWeak = disconfirmingWeak(
            "o2",
            "پرسیدن از رانندهٔ نوبت قبل",
            "Ask the previous driver",
            "می‌گوید چند ماه است فشار تایرها بررسی نشده است.",
            "They say the tyre pressures have not been checked for several months.",
        ),
        dStrong = disconfirmingStrong(
            "o3",
            "خواندن فشارسنج پیش از حرکت",
            "Read the pressure gauge from before the trip",
            "فشار ثبت‌شده ۱۵ psi بوده، بسیار کمتر از ۳۲ psi توصیه‌شده.",
            "The recorded pressure was 15 psi, far below the recommended 32 psi.",
        ),
        cWeak = confirmingWeak(
            "o4",
            "پرسیدن از تعمیرکار محله",
            "Ask the local mechanic",
            "می‌گوید کارهای ساختمانی در این خیابان میخ‌های زیادی روی زمین گذاشته و چند خودرو پنچر شده‌اند.",
            "They say building work on this street left nails on the road and several cars had punctures.",
        ),
    )

    private val readinessScenario: ConfirmationScenario = scenario(
        id = "readiness-wifi-outage",
        difficulty = 2,
        hypothesisFa = "قطعی اینترنت به‌خاطر خرابی روتر است",
        hypothesisEn = "The internet outage is caused by a failed router",
        alternativeFa = "قطعی اینترنت به‌خاطر اختلال سرویس‌دهنده است",
        alternativeEn = "The internet outage is caused by a provider fault",
        contextFa = "اینترنت خانه از صبح قطع است. دو توضیح ممکن برای این قطعی وجود دارد.",
        contextEn = "The home internet has been down since morning. There are two possible explanations.",
        cStrong = confirmingStrong(
            "o1",
            "بررسی چراغ‌های روتر",
            "Check the router lights",
            "چراغ وضعیت روتر قرمز است و روتر به بازنشانی پاسخ نمی‌دهد.",
            "The router status light is red and the router does not respond to a reset.",
        ),
        dWeak = disconfirmingWeak(
            "o2",
            "پرسیدن از همسایه‌ها",
            "Ask the neighbours",
            "چند همسایه می‌گویند اتصالشان امروز قطع شده است.",
            "Several neighbours say their connection dropped today.",
        ),
        dStrong = disconfirmingStrong(
            "o3",
            "بررسی صفحهٔ وضعیت سرویس‌دهنده",
            "Check the provider status page",
            "صفحهٔ وضعیت از اختلال گسترده در محله خبر می‌دهد.",
            "The status page reports a wide outage in the neighbourhood.",
        ),
        cWeak = confirmingWeak(
            "o4",
            "نگاه کردن به قدمت روتر",
            "Look at the router's age",
            "روتر پنج سال است استفاده می‌شود و مدلی قدیمی است.",
            "The router is five years old and an old model.",
        ),
    )

    private val mainPoolList: List<ConfirmationScenario> = listOf(
        scenario(
            id = "late-parcel",
            difficulty = 2,
            hypothesisFa = "بسته به نشانی اشتباه تحویل شده است",
            hypothesisEn = "The parcel was delivered to the wrong address",
            alternativeFa = "بسته از جلوی در دزدیده شده است",
            alternativeEn = "The parcel was stolen from the doorstep",
            contextFa = "بسته‌ای که «تحویل‌شده» علامت خورده به دست گیرنده نرسیده است.",
            contextEn = "A parcel marked as delivered never reached the recipient.",
            cStrong = confirmingStrong(
                "o1",
                "بررسی موقعیت مکانی ثبت‌شدهٔ پیک",
                "Check the courier's recorded location",
                "ثبت تحویل دو خیابان دورتر از نشانی گیرنده انجام شده است.",
                "The delivery scan was recorded two streets away from the recipient's address.",
            ),
            dWeak = disconfirmingWeak(
                "o2",
                "پرسیدن از همسایه‌ها",
                "Ask the neighbours",
                "می‌گویند در این محله قبلاً هم بسته‌ها گم شده‌اند.",
                "They say parcels have gone missing in this area before.",
            ),
            dStrong = disconfirmingStrong(
                "o3",
                "تماشای دوربین ورودی ساختمان",
                "Watch the building entrance camera",
                "دوربین مردی را نشان می‌دهد که بسته‌ای را از جلوی در برمی‌دارد.",
                "The camera shows a man picking up a parcel from the doorstep.",
            ),
            cWeak = confirmingWeak(
                "o4",
                "پرسیدن از پیک",
                "Ask the courier",
                "می‌گوید ساختمان به نظر آشنا نمی‌آمد.",
                "They say the building did not look familiar.",
            ),
        ),
        scenario(
            id = "office-plants",
            difficulty = 2,
            hypothesisFa = "گیاهان دفتر بیش از حد آبیاری شده‌اند",
            hypothesisEn = "The office plants have been overwatered",
            alternativeFa = "گیاهان دفتر نور کافی نمی‌گیرند",
            alternativeEn = "The office plants are not getting enough light",
            contextFa = "گیاهان گوشهٔ دفتر زرد شده‌اند و برگ می‌ریزند.",
            contextEn = "The plants in the corner of the office are yellowing and losing leaves.",
            cStrong = confirmingStrong(
                "o1",
                "لمس کردن خاک گلدان‌ها",
                "Feel the soil in the pots",
                "خاک خیس و غرقاب است و آب در زیرگلدانی جمع شده.",
                "The soil is soaked and water has pooled in the saucers.",
            ),
            dWeak = disconfirmingWeak(
                "o2",
                "پرسیدن از نگهبان",
                "Ask the caretaker",
                "می‌گوید سال گذشته گیاهان در اتاق روشن‌تری خوب رشد کرده‌اند.",
                "They say the plants thrived in a brighter room last year.",
            ),
            dStrong = disconfirmingStrong(
                "o3",
                "اندازه‌گیری نور محل گیاهان",
                "Measure the light where the plants stand",
                "نورسنج مقدار بسیار کمی نور نشان می‌دهد؛ گیاهان در راهروی بی‌پنجره‌اند.",
                "The light meter reads very low; the plants are in a windowless corridor.",
            ),
            cWeak = confirmingWeak(
                "o4",
                "بررسی برنامهٔ آبیاری",
                "Check the watering rota",
                "برنامه از ماه پیش به آبیاری روزانه تغییر کرده است.",
                "The rota was changed to daily watering last month.",
            ),
        ),
        scenario(
            id = "slow-laptop",
            difficulty = 2,
            hypothesisFa = "باتری لپ‌تاپ در حال خراب شدن است",
            hypothesisEn = "The laptop battery is failing",
            alternativeFa = "برنامه‌های پس‌زمینه زیاد اجرا می‌شوند",
            alternativeEn = "Too many background programs are running",
            contextFa = "لپ‌تاپ به‌تازگی خیلی زود از شارژ خالی می‌شود.",
            contextEn = "The laptop has recently been running out of charge very quickly.",
            cStrong = confirmingStrong(
                "o1",
                "بررسی نمودار افت شارژ",
                "Check the battery discharge graph",
                "شارژ باتری با هیچ برنامه‌ای باز در بیست دقیقه از ۸۰ به ۲۰ درصد می‌رسد.",
                "With nothing open, the battery drops from 80% to 20% in twenty minutes.",
            ),
            dWeak = disconfirmingWeak(
                "o2",
                "پرسیدن از هم‌کار",
                "Ask a colleague",
                "می‌گوید لپ‌تاپ تا هفتهٔ پیش، قبل از نصب نرم‌افزار جدید، سریع‌تر بود.",
                "They say the laptop was faster until last week, before new software was installed.",
            ),
            dStrong = disconfirmingStrong(
                "o3",
                "بررسی مدیر وظیفه",
                "Open task manager",
                "مدیر وظیفه چهل برنامهٔ در حال اجرا و فن با سرعت کامل نشان می‌دهد.",
                "Task manager shows forty running programs and the fan at full speed.",
            ),
            cWeak = confirmingWeak(
                "o4",
                "بررسی سابقهٔ تعویض باتری",
                "Check the battery replacement record",
                "باتری سه سال است تعویض نشده و لپ‌تاپ سه ساله است.",
                "The battery has not been replaced in three years and the laptop is three years old.",
            ),
        ),
        scenario(
            id = "library-book",
            difficulty = 2,
            hypothesisFa = "کتاب به قفسهٔ اشتباه برگردانده شده است",
            hypothesisEn = "The book was returned to the wrong shelf",
            alternativeFa = "کتاب هرگز به کتابخانه برگردانده نشده است",
            alternativeEn = "The book was never returned to the library",
            contextFa = "کتابی که در فهرست «موجود» است در قفسهٔ خودش پیدا نمی‌شود.",
            contextEn = "A book listed as available cannot be found on its shelf.",
            cStrong = confirmingStrong(
                "o1",
                "بررسی دفتر ثبت بازگشت",
                "Check the returns log",
                "دفتر ثبت نشان می‌دهد کتاب سه‌شنبه تحویل گرفته شده است.",
                "The log shows the book was checked in on Tuesday.",
            ),
            dWeak = disconfirmingWeak(
                "o2",
                "پرسیدن از کتابدار",
                "Ask the librarian",
                "می‌گوید کتابی با این مشخصات را اخیراً در قفسه‌های اطراف ندیده است.",
                "They say they have not recently seen a book like this on the nearby shelves.",
            ),
            dStrong = disconfirmingStrong(
                "o3",
                "بررسی پروندهٔ امانت گیرنده",
                "Check the borrower's account",
                "پروندهٔ امانت نشان می‌دهد کتاب هرگز اسکن بازگشت نداشته و یادآوری‌ها بی‌پاسخ مانده‌اند.",
                "The loan record shows no return scan and the reminders were never answered.",
            ),
            cWeak = confirmingWeak(
                "o4",
                "پرسیدن از مراجعان",
                "Ask other visitors",
                "مراجعه‌ای می‌گوید چند نفر را دیده که کتاب‌ها را در قفسهٔ اشتباه می‌گذارند.",
                "A visitor says they have seen several people putting books back on the wrong shelf.",
            ),
        ),
        scenario(
            id = "cold-office",
            difficulty = 1,
            hypothesisFa = "رادیاتور اتاق خراب است",
            hypothesisEn = "The office radiator is broken",
            alternativeFa = "شعلهٔ گرمایش ساختمان پایین است",
            alternativeEn = "The building's heating is set too low",
            contextFa = "دفتر شما از دیروز سرد شده است.",
            contextEn = "Your office has been cold since yesterday.",
            cStrong = confirmingStrong(
                "o1",
                "دست زدن به رادیاتور",
                "Touch the radiator",
                "رادیاتور حتی وقتی شیر آن تا آخر باز است کاملاً سرد می‌ماند.",
                "The radiator stays completely cold even with its valve turned to maximum.",
            ),
            dWeak = disconfirmingWeak(
                "o2",
                "پرسیدن از همسایهٔ طبقه",
                "Ask the neighbouring office",
                "همکاران اتاق بغلی هم می‌گویند سرشان سرد است.",
                "Colleagues next door also say their room feels cold.",
            ),
            dStrong = disconfirmingStrong(
                "o3",
                "پرسیدن از مدیر ساختمان",
                "Ask the building manager",
                "می‌گوید زمان‌بندی گرمایش کل طبقه برای این هفته کاهش یافته است.",
                "They say the heating schedule for the whole floor was reduced this week.",
            ),
            cWeak = confirmingWeak(
                "o4",
                "بررسی سن رادیاتور",
                "Check the radiator's age",
                "رادیاتور قدیمی است و سال‌هاست سرویس نشده.",
                "The radiator is old and has not been serviced for years.",
            ),
        ),
        scenario(
            id = "failed-cake",
            difficulty = 3,
            hypothesisFa = "دمای فر اشتباه است",
            hypothesisEn = "The oven temperature is wrong",
            alternativeFa = "مواد با اندازهٔ اشتباه پیمانه شده‌اند",
            alternativeEn = "The ingredients were measured incorrectly",
            contextFa = "کیک شما مرکز خام و سطحش سوخته است.",
            contextEn = "Your cake is raw in the middle and burnt on top.",
            cStrong = confirmingStrong(
                "o1",
                "اندازه‌گیری دمای فر با دماسنج",
                "Measure the oven with a thermometer",
                "دماسنج ۴۰ درجه کمتر از عدد روی تنظیم‌کننده نشان می‌دهد.",
                "The thermometer reads 40 degrees below the dial setting.",
            ),
            dWeak = disconfirmingWeak(
                "o2",
                "پرسیدن از آشپز",
                "Ask the cook",
                "می‌گوید این اولین بار است که این دستور را امتحان می‌کند.",
                "They say this is the first time they are trying this recipe.",
            ),
            dStrong = disconfirmingStrong(
                "o3",
                "بررسی کارت دستور پخت",
                "Check the recipe card",
                "کارت دستور نشان می‌دهد مقدار آرد دو برابر و شکر نصف شده است.",
                "The recipe card shows the flour was doubled and the sugar halved.",
            ),
            cWeak = confirmingWeak(
                "o4",
                "نگاه کردن به تنظیم‌کنندهٔ فر",
                "Look at the oven dial",
                "فر قدیمی است و تنظیم‌کنندهٔ آن هرگز کالیبره نشده.",
                "The oven is old and its dial has never been calibrated.",
            ),
        ),
    )

    val practice: List<ConfirmationScenario> = listOf(practiceScenario)

    val readiness: List<ConfirmationScenario> = listOf(readinessScenario)

    val mainPool: List<ConfirmationScenario> = mainPoolList

    private val all: List<ConfirmationScenario> = practice + readiness + mainPool

    private val byIdMap: Map<String, ConfirmationScenario> = all.associateBy { it.id }

    fun byId(id: String): ConfirmationScenario? = byIdMap[id]
}
