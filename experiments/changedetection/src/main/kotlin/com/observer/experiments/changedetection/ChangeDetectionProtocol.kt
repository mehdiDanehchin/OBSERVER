package com.observer.experiments.changedetection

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

object ChangeDetectionProtocol {

    const val EXPERIMENT_ID = "P04"
    const val PROTOCOL_VERSION = "1.1.0"
    const val SCORING_VERSION = "1.0.0"

    const val CONDITION_CHANGE = "CHANGE"
    const val CONDITION_NO_CHANGE = "NO_CHANGE"
    const val RESPONSE_CHANGED = "CHANGED"
    const val RESPONSE_UNCHANGED = "UNCHANGED"

    val SET_SIZES = listOf(4, 6, 8)
    const val PRACTICE_TRIALS = 12
    const val READINESS_TRIALS = 8
    const val MAIN_TRIALS = 120
    const val TRIALS_PER_CELL = 20
    const val TRIALS_PER_CONDITION = 60

    /** Minimum valid trials per set size before Cowan's K is reported for that size. */
    const val K_MINIMUM_VALID_PER_CELL = 10

    /**
     * Presentation timings, in milliseconds, read from the protocol. The runner must use
     * these values so the executed procedure matches the hashed protocol.
     *
     * Sequence per trial: fixation [fixationMs] -> sample [encodingMs] -> retention
     * [retentionMs] -> test array until the response.
     */
    data class Timing(
        val fixationMs: Long,
        val encodingMs: Long,
        val retentionMs: Long,
    ) {
        init {
            require(fixationMs >= 0) { "fixationMs must be >= 0" }
            require(encodingMs > 0) { "encodingMs must be > 0" }
            require(retentionMs >= 0) { "retentionMs must be >= 0" }
        }

        val testOnsetMs: Long get() = fixationMs + encodingMs + retentionMs
    }

    fun timing(protocol: ExperimentProtocol? = null): Timing {
        val effective = protocol ?: ChangeDetectionProtocol.protocol
        return Timing(
            fixationMs = requireParameter(effective, "fixationMs"),
            encodingMs = requireParameter(effective, "encodingMs"),
            retentionMs = requireParameter(effective, "retentionMs"),
        )
    }

    fun kMinimumValidPerCell(protocol: ExperimentProtocol? = null): Int {
        val value = requireParameter(protocol ?: ChangeDetectionProtocol.protocol, "kMinimumValidPerCell")
        require(value in 1..Int.MAX_VALUE.toLong()) { "kMinimumValidPerCell must be positive" }
        return value.toInt()
    }

    private fun requireParameter(protocol: ExperimentProtocol, key: String): Long =
        protocol.design.parameters[key]?.toLongOrNull()
            ?: error("protocol ${protocol.protocolVersion.value} has no numeric parameter '$key'")

    private val protocolDraft = ExperimentProtocol(
        schemaVersion = 1,
        experimentId = ExperimentId(EXPERIMENT_ID),
        protocolVersion = ProtocolVersion(PROTOCOL_VERSION),
        domain = CognitiveDomain.MEMORY,
        titleFa = "آزمون تشخیص تغییر حافظه بینایی",
        titleEn = "Visual Working Memory Change Detection",
        language = "fa-IR",
        design = DesignSpec(
            practiceTrialCount = PRACTICE_TRIALS,
            readinessTrialCount = READINESS_TRIALS,
            mainTrialCount = MAIN_TRIALS,
            conditionCounts = mapOf(
                CONDITION_CHANGE to TRIALS_PER_CONDITION,
                CONDITION_NO_CHANGE to TRIALS_PER_CONDITION,
            ),
            maxConsecutiveSameCondition = 3,
            parameters = mapOf(
                "setSizes" to SET_SIZES.joinToString(","),
                "trialsPerCell" to TRIALS_PER_CELL.toString(),
                "encodingMs" to "250",
                "retentionMs" to "1000",
                "fixationMs" to "500",
                "kMinimumValidPerCell" to K_MINIMUM_VALID_PER_CELL.toString(),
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
            construct = "ظرفیت و دقت حافظه کاری بینایی برای اشیای رنگی ساده، همراه با فرایندهای مقایسه و تصمیم.",
            operationalDefinition = "نرخ پاسخ‌های درست در آزمون change/no-change، زمان واکنش پاسخ‌های درست، حساسیت d′ و معیار پاسخ c، و برآورد اختیاری ظرفیت Cowan's K.",
            theoreticalBasis = "تشخیص تغییر حافظه بینایی: ارائه آرایه نمونه، فاصله نگهداری، آرایه آزمون؛ تشخیص تغییر یک آیتم. مدل آستانه بالا برای K.",
            primaryReference = ScientificSource(
                "Luck, S. J., & Vogel, E. K. (1997). The capacity of visual working memory for features and conjunctions. Nature, 390(6657), 279-281.",
            ),
            secondaryReferences = listOf(
                ScientificSource("Phillips, W. A. (1974). On the distinction between sensory storage and short-term visual memory. Perception & Psychophysics, 16(2), 283-290."),
                ScientificSource("Cowan, N. (2001). The magical number 4 in short-term memory. Behavioral and Brain Sciences, 24(1), 87-114."),
                ScientificSource("Pashler, H. (1988). Familiarity and visual change detection. Perception & Psychophysics, 44(4), 369-378."),
                ScientificSource("Hautus, M. J. (1995). Corrections for extreme proportions. Behavior Research Methods, Instruments, & Computers, 27(1), 46-51."),
            ),
            knownReliability = "پایایی آزمون-بازآزمون در ادبیات گزارش شده است؛ برای این پیاده‌سازی فارسی سنجیده نشده است.",
            knownValidity = "این پیاده‌سازی بر پایه الگوی منتشرشده است (سطح شواهد L0). اعتبارسنجی مستقل انجام نشده است.",
            limitations = listOf(
                "یک جلسه، سنجه پایدار حافظه کاری نیست.",
                "اندازه نمایشگر، فاصله دید و نرخ نوسازی بر رمزگذاری و زمان واکنش اثر می‌گذارند.",
                "بینایی رنگی بر عملکرد اثر می‌گذارد.",
                "Cowan's K برآورد مبتنی بر مدل است و فرضیات مشخص دارد.",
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