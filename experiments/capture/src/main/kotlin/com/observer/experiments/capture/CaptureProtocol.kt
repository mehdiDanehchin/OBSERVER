package com.observer.experiments.capture

import com.observer.core.model.CognitiveDomain
import com.observer.core.model.DesignSpec
import com.observer.core.model.ExperimentId
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ItemGeometrySpec
import com.observer.core.model.ProtocolHash
import com.observer.core.model.ProtocolVersion
import com.observer.core.model.ScientificDossier
import com.observer.core.model.ScientificSource
import com.observer.core.model.ScoringPolicy
import com.observer.core.model.ScoringVersion
import com.observer.core.protocol.ProtocolHasher

/**
 * P05 attentional capture — protocol identity, hashed parameters and the PRNG contract.
 *
 * Every value that changes the trials, the stimulus or the metrics is a `DesignSpec.parameters`
 * entry, so it participates in the canonical hash through the existing `parameter.<key>` lines
 * (D19 Option C). `ProtocolHasher` and `ScoringPolicy` are not modified.
 */
object CaptureProtocol {

    const val EXPERIMENT_ID = "P05"
    const val PROTOCOL_VERSION = "1.0.0"
    const val SCORING_VERSION = "1.0.0"

    /**
     * `ScoringPolicy` requires a maximum reaction time. P05 has no upper cutoff (D14): this
     * sentinel satisfies the type and is never applied as an exclusion threshold. The analysis
     * must not read `reactionTimeMaxMs`.
     */
    const val NO_UPPER_RT_CUTOFF: Double = Double.MAX_VALUE

    // 2 x 2 cells: target present/absent x distractor present/absent.
    const val TP_DP = "TP_DP"
    const val TP_DA = "TP_DA"
    const val TA_DP = "TA_DP"
    const val TA_DA = "TA_DA"

    val CONDITIONS: List<String> = listOf(TP_DP, TP_DA, TA_DP, TA_DA)

    const val RESPONSE_PRESENT = "PRESENT"
    const val RESPONSE_ABSENT = "ABSENT"

    const val PRACTICE_TRIALS = 12
    const val READINESS_TRIALS = 8
    const val MAIN_TRIALS = 120
    const val TRIALS_PER_CELL = 30
    const val PRACTICE_PER_CELL = 3
    const val READINESS_PER_CELL = 2
    const val TRIALS_PER_TARGET_STATE = 60
    const val TRIALS_PER_DISTRACTOR_STATE = 60

    const val KEY_ITEM_RADIUS_PERCENT = "itemRadiusPercent"
    const val KEY_ITEM_RADIUS_MIN_DP = "itemRadiusMinDp"
    const val KEY_ITEM_RADIUS_MAX_DP = "itemRadiusMaxDp"

    const val KEY_PRNG_ALGORITHM = "prngAlgorithm"
    const val PRNG_ALGORITHM = "capture-xorwow-v1"

    fun targetPresent(condition: String): Boolean = when (condition) {
        TP_DP, TP_DA -> true
        TA_DP, TA_DA -> false
        else -> error("unknown P05 condition '$condition'")
    }

    fun distractorPresent(condition: String): Boolean = when (condition) {
        TP_DP, TA_DP -> true
        TP_DA, TA_DA -> false
        else -> error("unknown P05 condition '$condition'")
    }

    fun conditionOf(targetPresent: Boolean, distractorPresent: Boolean): String = when {
        targetPresent && distractorPresent -> TP_DP
        targetPresent -> TP_DA
        distractorPresent -> TA_DP
        else -> TA_DA
    }

    /** Fixation duration only; the array stays on screen until the response. */
    data class Timing(val fixationMs: Long) {
        init {
            require(fixationMs >= 0) { "fixationMs must be >= 0" }
        }
    }

    fun timing(protocol: ExperimentProtocol? = null): Timing =
        Timing(fixationMs = requireParameterLong(protocol ?: CaptureProtocol.protocol, "fixationMs"))

    /**
     * The 13 approved flag/ratio thresholds, typed as `Double` because nine of them are
     * proportions and the rank arithmetic is binary64. Units are named in the property names
     * (`...Rate`, `...Ms`); every value comes from the hashed parameters.
     */
    data class Thresholds(
        val missingPayloadWarnRate: Double,
        val inconsistentPayloadWarnRate: Double,
        val highRtExclusionRate: Double,
        val lowAccuracy: Double,
        val chanceAccuracyLower: Double,
        val ceilingAccuracy: Double,
        val responseBiasMin: Double,
        val responseBiasMax: Double,
        val fastGuessingMedianMs: Double,
        val fastGuessingRate: Double,
        val droppedFramesRate: Double,
        val speedAccuracyDelta: Double,
        val madRatioMinDenominatorMs: Double,
    )

    fun thresholds(protocol: ExperimentProtocol? = null): Thresholds {
        val p = protocol ?: CaptureProtocol.protocol
        return Thresholds(
            missingPayloadWarnRate = requireParameterDouble(p, "flagMissingPayloadWarnRate"),
            inconsistentPayloadWarnRate = requireParameterDouble(p, "flagInconsistentPayloadWarnRate"),
            highRtExclusionRate = requireParameterDouble(p, "flagHighRtExclusionRate"),
            lowAccuracy = requireParameterDouble(p, "flagLowAccuracy"),
            chanceAccuracyLower = requireParameterDouble(p, "flagChanceAccuracyLower"),
            ceilingAccuracy = requireParameterDouble(p, "flagCeilingAccuracy"),
            responseBiasMin = requireParameterDouble(p, "flagResponseBiasMin"),
            responseBiasMax = requireParameterDouble(p, "flagResponseBiasMax"),
            fastGuessingMedianMs = requireParameterDouble(p, "flagFastGuessingMedianMs"),
            fastGuessingRate = requireParameterDouble(p, "flagFastGuessingRate"),
            droppedFramesRate = requireParameterDouble(p, "flagDroppedFramesRate"),
            speedAccuracyDelta = requireParameterDouble(p, "flagSpeedAccuracyDelta"),
            madRatioMinDenominatorMs = requireParameterDouble(p, "madRatioMinDenominatorMs"),
        )
    }

    fun setSize(protocol: ExperimentProtocol? = null): Int =
        requireParameterLong(protocol ?: CaptureProtocol.protocol, "setSize").toInt()

    fun targetStateMaxRun(protocol: ExperimentProtocol? = null): Int =
        requireParameterLong(protocol ?: CaptureProtocol.protocol, "targetStateMaxRun").toInt()

    fun distractorStateMaxRun(protocol: ExperimentProtocol? = null): Int =
        requireParameterLong(protocol ?: CaptureProtocol.protocol, "distractorStateMaxRun").toInt()

    fun positionMinSeparation(protocol: ExperimentProtocol? = null): Int =
        requireParameterLong(protocol ?: CaptureProtocol.protocol, "positionMinSeparation").toInt()

    fun cellMedianMinimum(protocol: ExperimentProtocol? = null): Int =
        requireParameterLong(protocol ?: CaptureProtocol.protocol, "cellMedianMinimum").toInt()

    fun bootstrapSeedRt(protocol: ExperimentProtocol? = null): Long =
        requireParameterLong(protocol ?: CaptureProtocol.protocol, "bootstrapSeedRt")

    fun bootstrapSeedAccuracy(protocol: ExperimentProtocol? = null): Long =
        requireParameterLong(protocol ?: CaptureProtocol.protocol, "bootstrapSeedAccuracy")

    fun bootstrapSeedVariability(protocol: ExperimentProtocol? = null): Long =
        requireParameterLong(protocol ?: CaptureProtocol.protocol, "bootstrapSeedVariability")

    fun backgroundColor(protocol: ExperimentProtocol? = null): Int =
        requireColor(protocol ?: CaptureProtocol.protocol, "background")

    fun baseColor(protocol: ExperimentProtocol? = null): Int =
        requireColor(protocol ?: CaptureProtocol.protocol, "baseColor")

    fun distractorColor(protocol: ExperimentProtocol? = null): Int =
        requireColor(protocol ?: CaptureProtocol.protocol, "distractorColor")

    /**
     * Derives the presentation geometry from the same hashed parameters the protocol hash covers.
     * No literal, no default: a missing key fails loudly at registration rather than rendering
     * invisible items. The returned value holds dp policy, never pixels.
     */
    fun itemGeometry(protocol: ExperimentProtocol? = null): ItemGeometrySpec {
        val p = protocol ?: CaptureProtocol.protocol
        return ItemGeometrySpec(
            percentOfShorterSide = requireParameterDouble(p, KEY_ITEM_RADIUS_PERCENT),
            minDp = requireParameterDouble(p, KEY_ITEM_RADIUS_MIN_DP),
            maxDp = requireParameterDouble(p, KEY_ITEM_RADIUS_MAX_DP),
        )
    }

    /** Slot centres of the fixed grid: `(col+0.5)/columns, (row+0.5)/rows`. */
    fun slotCenterFractions(columns: Int, rows: Int): List<Pair<Float, Float>> {
        require(columns > 0 && rows > 0) { "grid dimensions must be positive" }
        return buildList {
            for (row in 0 until rows) {
                for (column in 0 until columns) {
                    add((column + 0.5f) / columns to (row + 0.5f) / rows)
                }
            }
        }
    }

    private fun requireParameterLong(protocol: ExperimentProtocol, key: String): Long =
        protocol.design.parameters[key]?.toLongOrNull()
            ?: error("protocol ${protocol.protocolVersion.value} has no numeric parameter '$key'")

    private fun requireParameterDouble(protocol: ExperimentProtocol, key: String): Double {
        val raw = protocol.design.parameters[key]
            ?: error("protocol ${protocol.protocolVersion.value} has no parameter '$key'")
        val value = raw.toDoubleOrNull()
            ?: error("parameter '$key' is not numeric: '$raw'")
        require(value.isFinite()) { "parameter '$key' must be finite" }
        return value
    }

    private fun requireColor(protocol: ExperimentProtocol, key: String): Int {
        val raw = protocol.design.parameters[key]
            ?: error("protocol ${protocol.protocolVersion.value} has no parameter '$key'")
        require(raw.length == 6) { "parameter '$key' must be RRGGBB: '$raw'" }
        val rgb = raw.toIntOrNull(16) ?: error("parameter '$key' is not hex: '$raw'")
        return 0xFF000000.toInt() or rgb
    }

    private val parameters: Map<String, String> = buildMap {
        put("setSize", "9")
        put("fixationMs", "500")
        put(KEY_ITEM_RADIUS_PERCENT, "3.2")
        put(KEY_ITEM_RADIUS_MIN_DP, "12")
        put(KEY_ITEM_RADIUS_MAX_DP, "24")
        put("background", "0B0F14")
        put("baseColor", "3B82F6")
        put("distractorColor", "E5484D")
        put("targetShape", "DIAMOND")
        put("targetStateMaxRun", "3")
        put("distractorStateMaxRun", "3")
        put("positionMinSeparation", "2")
        put("bootstrapSeedRt", "50505")
        put("bootstrapSeedAccuracy", "50506")
        put("bootstrapSeedVariability", "50507")
        put("cellMedianMinimum", "10")
        put(KEY_PRNG_ALGORITHM, PRNG_ALGORITHM)
        put("flagMissingPayloadWarnRate", "0.05")
        put("flagInconsistentPayloadWarnRate", "0.05")
        put("flagHighRtExclusionRate", "0.20")
        put("flagLowAccuracy", "0.60")
        put("flagChanceAccuracyLower", "0.50")
        put("flagCeilingAccuracy", "0.95")
        put("flagResponseBiasMin", "0.35")
        put("flagResponseBiasMax", "0.65")
        put("flagFastGuessingMedianMs", "300")
        put("flagFastGuessingRate", "0.20")
        put("flagDroppedFramesRate", "0.10")
        put("flagSpeedAccuracyDelta", "0.05")
        put("madRatioMinDenominatorMs", "5")
    }

    private val protocolDraft: ExperimentProtocol = ExperimentProtocol(
        schemaVersion = 1,
        experimentId = ExperimentId(EXPERIMENT_ID),
        protocolVersion = ProtocolVersion(PROTOCOL_VERSION),
        domain = CognitiveDomain.PERCEPTION,
        titleFa = "آزمون ربایش توجه",
        titleEn = "Attentional Capture Task",
        language = "fa-IR",
        design = DesignSpec(
            practiceTrialCount = PRACTICE_TRIALS,
            readinessTrialCount = READINESS_TRIALS,
            mainTrialCount = MAIN_TRIALS,
            conditionCounts = CONDITIONS.associateWith { TRIALS_PER_CELL },
            maxConsecutiveSameCondition = 3,
            parameters = parameters,
        ),
        scoring = ScoringPolicy(
            version = ScoringVersion(SCORING_VERSION),
            reactionTimeMinMs = 200.0,
            reactionTimeMaxMs = NO_UPPER_RT_CUTOFF,
            minimumCorrectTrialsPerCondition = 20,
            bootstrapResamples = 1000,
            confidenceLevel = 0.95,
            minimumValidPerCell = 20,
        ),
        dossier = ScientificDossier(
            construct = "هزینهٔ یک محرک رنگی نامرتبط برجسته در جست‌وجوی هدفی که با شکل تعریف می‌شود.",
            operationalDefinition = "تفاضل میانه زمان واکنش، دقت و تغییرپذیری در کوشش‌های همراه با حواس‌پرتی نسبت به کوشش‌های بدون حواس‌پرتی، پس از حذف پاسخ‌های نادرست و زمان‌های واکنش نامعتبر.",
            theoreticalBasis = "محرک شاخص (الماس) صرفاً بر پایه شکل تعریف می‌شود؛ حضور یک حواس‌پرتی رنگی پاسخ به شاخص را کند می‌کند یا دقت را کاهش می‌دهد.",
            primaryReference = ScientificSource(
                "Theeuwes, J. (1992). Perceptual selectivity for color and form. Perception & Psychophysics, 51(6), 599-606.",
            ),
            secondaryReferences = listOf(
                ScientificSource(
                    "Folk, C. L., Remington, R. W., & Johnston, J. C. (1992). Involuntary covert orienting is contingent on attentional control settings. Journal of Experimental Psychology: Human Perception and Performance, 18(4), 1030-1044.",
                ),
            ),
            knownReliability = "برای این پیاده‌سازی فارسی سنجیده نشده است؛ هیچ ادعای پایایی ندارد.",
            knownValidity = "این پیاده‌سازی بر پایه الگوی منتشرشده است (سطح شواهد L0). اعتبارسنجی مستقل انجام نشده است.",
            limitations = listOf(
                "یک جلسه، سنجه پایدار توجه نیست.",
                "اندازه و فاصله آیتم‌ها و نرخ نوسازی نمایشگر بر زمان واکنش اثر می‌گذارند.",
                "این نسخه یک سطح دشواری ثابت دارد؛ کالیبراسیون تطبیقی ندارد.",
                "نسخه فارسی نیازمند اعتبارسنجی است.",
            ),
            targetPopulation = "بزرگسالان ۱۸ سال و بالاتر.",
        ),
        // Replaced by the lazy `protocol` below; a draft is never registered.
        protocolHash = ProtocolHash("0".repeat(64)),
    )

    val protocol: ExperimentProtocol by lazy {
        protocolDraft.copy(protocolHash = ProtocolHash(ProtocolHasher.hash(protocolDraft)))
    }
}

/**
 * `capture-xorwow-v1` — Marsaglia's xorwow stream, pinned in-module.
 *
 * The Kotlin stdlib explicitly disclaims cross-version stability for seeded `Random`, and P05
 * claims same-seed reproducibility, so the algorithm is implemented here and the identifier is
 * hashed. The contract (word size, arithmetic vs logical shifts, wrap-around, the 64 discarded
 * warm-up outputs, the `bitCount == 0` mask, rejection sampling) is normative: a port that
 * changes any line produces a different stream.
 *
 * Deterministic state only. Not thread-safe; one instance per purpose, never shared.
 */
internal class CapturePrng(seed: Long) {

    private var x: Int
    private var y: Int
    private var z: Int
    private var w: Int
    private var v: Int
    private var addend: Int

    init {
        val s1 = seed.toInt()
        val s2 = (seed shr 32).toInt()
        x = s1
        y = s2
        z = 0
        w = 0
        v = s1.inv()
        addend = (s1 shl 10) xor (s2 ushr 4)
        // Part of the contract, not an optimisation.
        repeat(64) { step() }
    }

    /** One raw 32-bit output. */
    fun step(): Int {
        var t = x xor (x ushr 2)
        x = y
        y = z
        z = w
        val v0 = v
        w = v0
        t = (t xor (t shl 1)) xor v0 xor (v0 shl 4)
        v = t
        addend += 362437
        return t + addend
    }

    /** The top [bitCount] bits; returns 0 for `bitCount == 0` while still consuming one step. */
    fun nextBits(bitCount: Int): Int = step().ushr(32 - bitCount) and ((-bitCount).shr(31))

    /** Uniform in `[0, bound)`; power-of-two fast path, rejection sampling otherwise. */
    fun nextIntBounded(bound: Int): Int {
        require(bound > 0) { "bound must be > 0" }
        if (bound and (bound - 1) == 0) {
            return nextBits(31 - Integer.numberOfLeadingZeros(bound))
        }
        val n = bound
        while (true) {
            val bits = step().ushr(1)
            val value = bits % n
            if (bits - value + (n - 1) >= 0) return value
        }
    }

    /** Fisher-Yates, descending, exactly as `MutableList.shuffle(random)` does. */
    fun <T> shuffle(list: MutableList<T>) {
        for (i in list.lastIndex downTo 1) {
            val j = nextIntBounded(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
    }
}
