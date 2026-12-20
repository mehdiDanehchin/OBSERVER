package com.observer.core.model

enum class CognitiveDomain {
    PERCEPTION,
    REASONING,
    DECISION,
    MEMORY,
}

/** The four response options of the Stroop task. The ink colour is the correct answer. */
enum class InkColor {
    RED,
    BLUE,
    GREEN,
    YELLOW,
}

/** One item of a visual-search array. Coordinates are fractions of the display area. */
data class SearchItem(
    val x: Float,
    val y: Float,
    val isTarget: Boolean,
)

/**
 * The full search array shown on one trial. It is stored with the raw response, so the
 * display can be reconstructed later without regenerating it from the seed.
 */
data class SearchLayout(
    val setSize: Int,
    val targetPresent: Boolean,
    val items: List<SearchItem>,
) {
    fun encode(): String {
        val itemText = items.joinToString(";") { item ->
            "%.4f,%.4f,%d".format(java.util.Locale.US, item.x, item.y, if (item.isTarget) 1 else 0)
        }
        return "v1|size=$setSize|present=${if (targetPresent) 1 else 0}|items=$itemText"
    }

    companion object {
        fun decode(text: String): SearchLayout? {
            if (!text.startsWith("v1|")) return null
            val parts = text.split('|')
            if (parts.size != 4 || !parts[3].startsWith("items=")) return null
            val setSize = parts[1].removePrefix("size=").toIntOrNull() ?: return null
            val present = parts[2].removePrefix("present=") == "1"
            val items = parts[3].removePrefix("items=").split(';').map { raw ->
                val fields = raw.split(',')
                if (fields.size != 3) return null
                SearchItem(
                    x = fields[0].toFloatOrNull() ?: return null,
                    y = fields[1].toFloatOrNull() ?: return null,
                    isTarget = fields[2] == "1",
                )
            }
            if (items.size != setSize) return null
            return SearchLayout(setSize, present, items)
        }
    }
}

/** One item of a change-detection array. Coordinates are fractions of the display area. */
data class ChangeDetectionItem(
    val x: Float,
    val y: Float,
    val color: Int,
)

/**
 * The colour palette used by change-detection trials, in index order. The indices stored in
 * [ChangeDetectionItem.color] point into this list.
 *
 * The palette is part of the exported payload (format v2), so an exported record can be
 * rendered without the application. Format v1 records do not carry a palette; they always
 * used exactly this list, so [DEFAULT] is the correct reconstruction for them.
 */
object ChangeDetectionPalette {
    /** Opaque ARGB colours. Index order is part of the payload contract; never reorder. */
    val DEFAULT: List<Int> = listOf(
        0xFFE5484D.toInt(),
        0xFF22C55E.toInt(),
        0xFF3B82F6.toInt(),
        0xFFEAB308.toInt(),
        0xFFFF00FF.toInt(),
        0xFF00FFFF.toInt(),
        0xFFFF8C00.toInt(),
        0xFFFFFFFF.toInt(),
        0xFF000000.toInt(),
    )

    fun toHex(argb: Int): String = "%06X".format(java.util.Locale.US, argb and 0xFFFFFF)

    fun parseHex(hex: String): Int? {
        if (hex.length != 6) return null
        val rgb = hex.toIntOrNull(16) ?: return null
        if (rgb !in 0..0xFFFFFF) return null
        return (0xFF000000.toInt()) or rgb
    }
}

/**
 * The sample and test arrays shown on one change-detection trial. It is stored with the
 * raw response, so the display can be reconstructed later without regenerating it.
 *
 * Format history:
 *  - v1: `v1|size|changed|changeIndex|sample|test`, colours are palette indices.
 *  - v2: adds `palette=RRGGBB,...` so exported records carry the exact colours.
 * v1 payloads decode with [ChangeDetectionPalette.DEFAULT], which is what they were shown with.
 */
data class ChangeDetectionLayout(
    val setSize: Int,
    val changed: Boolean,
    val changeIndex: Int,
    val sample: List<ChangeDetectionItem>,
    val test: List<ChangeDetectionItem>,
    val palette: List<Int> = ChangeDetectionPalette.DEFAULT,
) {
    fun encode(): String {
        fun arr(items: List<ChangeDetectionItem>): String =
            items.joinToString(";") { item ->
                "%.4f,%.4f,%d".format(java.util.Locale.US, item.x, item.y, item.color)
            }
        val paletteText = palette.joinToString(",") { ChangeDetectionPalette.toHex(it) }
        return "v2|size=$setSize|changed=${if (changed) 1 else 0}|changeIndex=$changeIndex|" +
            "palette=$paletteText|sample=${arr(sample)}|test=${arr(test)}"
    }

    /**
     * Returns null when the payload is internally consistent, otherwise a stable reason code.
     * The analysis counts inconsistent records separately instead of letting them change scores.
     */
    fun validate(allowedSetSizes: Set<Int>? = null): String? {
        if (setSize <= 0) return "setSize"
        if (allowedSetSizes != null && setSize !in allowedSetSizes) return "setSize-not-in-protocol"
        if (sample.size != setSize || test.size != setSize) return "item-count"
        if (sample.map { it.x to it.y } != test.map { it.x to it.y }) return "positions"
        if (palette.isEmpty()) return "palette-empty"
        if (sample.any { it.color !in palette.indices } || test.any { it.color !in palette.indices }) return "color-index"
        if (sample.map { it.color }.toSet().size != sample.size) return "duplicate-colors"
        if (changed) {
            if (changeIndex !in 0 until setSize) return "change-index"
            val diffs = sample.indices.filter { sample[it].color != test[it].color }
            if (diffs != listOf(changeIndex)) return "change-count"
            if (test[changeIndex].color in sample.map { it.color }) return "change-reuses-color"
        } else {
            if (changeIndex != -1) return "change-index"
            if (sample.map { it.color } != test.map { it.color }) return "unexpected-change"
        }
        return null
    }

    companion object {
        fun decode(text: String): ChangeDetectionLayout? = when {
            text.startsWith("v1|") -> decodeV1(text)
            text.startsWith("v2|") -> decodeV2(text)
            else -> null
        }

        private fun parseArray(raw: String, setSize: Int, paletteSize: Int): List<ChangeDetectionItem>? {
            if (raw.isEmpty()) return null
            val items = raw.split(';').map { entry ->
                val fields = entry.split(',')
                if (fields.size != 3) return null
                val x = fields[0].toFloatOrNull() ?: return null
                val y = fields[1].toFloatOrNull() ?: return null
                val color = fields[2].toIntOrNull() ?: return null
                if (color !in 0 until paletteSize) return null
                ChangeDetectionItem(x, y, color)
            }
            if (items.size != setSize) return null
            return items
        }

        private fun decodeV1(text: String): ChangeDetectionLayout? {
            val parts = text.split('|')
            if (parts.size != 6) return null
            if (!parts[1].startsWith("size=")) return null
            if (!parts[2].startsWith("changed=")) return null
            if (!parts[3].startsWith("changeIndex=")) return null
            if (!parts[4].startsWith("sample=")) return null
            if (!parts[5].startsWith("test=")) return null
            val setSize = parts[1].removePrefix("size=").toIntOrNull() ?: return null
            if (setSize <= 0) return null
            val changed = parts[2].removePrefix("changed=") == "1"
            val changeIndex = parts[3].removePrefix("changeIndex=").toIntOrNull() ?: return null
            val palette = ChangeDetectionPalette.DEFAULT
            val sample = parseArray(parts[4].removePrefix("sample="), setSize, palette.size) ?: return null
            val test = parseArray(parts[5].removePrefix("test="), setSize, palette.size) ?: return null
            return ChangeDetectionLayout(setSize, changed, changeIndex, sample, test, palette)
        }

        private fun decodeV2(text: String): ChangeDetectionLayout? {
            val parts = text.split('|')
            if (parts.size != 7) return null
            if (!parts[1].startsWith("size=")) return null
            if (!parts[2].startsWith("changed=")) return null
            if (!parts[3].startsWith("changeIndex=")) return null
            if (!parts[4].startsWith("palette=")) return null
            if (!parts[5].startsWith("sample=")) return null
            if (!parts[6].startsWith("test=")) return null
            val setSize = parts[1].removePrefix("size=").toIntOrNull() ?: return null
            if (setSize <= 0) return null
            val changed = parts[2].removePrefix("changed=") == "1"
            val changeIndex = parts[3].removePrefix("changeIndex=").toIntOrNull() ?: return null
            val palette = parts[4].removePrefix("palette=").split(',').map {
                ChangeDetectionPalette.parseHex(it) ?: return null
            }
            if (palette.isEmpty()) return null
            val sample = parseArray(parts[5].removePrefix("sample="), setSize, palette.size) ?: return null
            val test = parseArray(parts[6].removePrefix("test="), setSize, palette.size) ?: return null
            return ChangeDetectionLayout(setSize, changed, changeIndex, sample, test, palette)
        }
    }
}

/** The two item shapes of the attentional-capture array. Shape, never colour, defines the target. */
enum class CaptureShape {
    CIRCLE,
    DIAMOND,
}

/** What an item is in the capture array. The role decides which colour the renderer uses. */
enum class CaptureRole {
    BASE,
    TARGET,
    DISTRACTOR,
}

/** One item of the attentional-capture array. Coordinates are fractions of the display area. */
data class CaptureItem(
    val x: Float,
    val y: Float,
    val shape: CaptureShape,
    val role: CaptureRole,
)

/**
 * The nine-item array shown on one attentional-capture trial. It is stored with the raw
 * response, so the display can be reconstructed later without regenerating it from the seed.
 *
 * Payload format v1 (self-describing, so an exported row can be rendered without the app):
 *
 * ```
 * v1|size=9|target=1|distractor=1|bg=0B0F14|base=3B82F6|dist=E5484D|items=x,y,shape,role;...
 * ```
 *
 * `shape` is `C` (circle) or `D` (diamond); `role` is `B` (base), `T` (target) or `X`
 * (distractor). `target` and `distractor` are `1`/`0` flags that must agree with the item
 * roles. `bg`, `base` and `dist` are `RRGGBB` values.
 *
 * The array sits on a fixed 6 × 4 slot grid; every slot centre is `(col+0.5)/6, (row+0.5)/4`.
 * The grid is part of the v1 contract, because validation must recover a slot index from the
 * stored fractions to check the target/distractor separation.
 */
data class CaptureLayout(
    val setSize: Int,
    val targetPresent: Boolean,
    val distractorPresent: Boolean,
    val backgroundColor: Int,
    val baseColor: Int,
    val distractorColor: Int,
    val items: List<CaptureItem>,
) {
    fun encode(): String {
        val itemText = items.joinToString(";") { item ->
            "%.4f,%.4f,%s,%s".format(
                java.util.Locale.US,
                item.x,
                item.y,
                if (item.shape == CaptureShape.DIAMOND) "D" else "C",
                when (item.role) {
                    CaptureRole.BASE -> "B"
                    CaptureRole.TARGET -> "T"
                    CaptureRole.DISTRACTOR -> "X"
                },
            )
        }
        return "v1|size=$setSize" +
            "|target=${if (targetPresent) 1 else 0}" +
            "|distractor=${if (distractorPresent) 1 else 0}" +
            "|bg=${argbToHex(backgroundColor)}" +
            "|base=${argbToHex(baseColor)}" +
            "|dist=${argbToHex(distractorColor)}" +
            "|items=$itemText"
    }

    /**
     * Returns null when the payload is internally consistent, otherwise a stable reason code.
     * The analysis counts inconsistent records separately instead of letting them change scores.
     */
    fun validate(): String? {
        if (setSize != SET_SIZE) return "setSize"
        if (items.size != setSize) return "item-count"
        if (backgroundColor == baseColor || backgroundColor == distractorColor) return "background-color"
        if (baseColor == distractorColor) return "color-equal"

        for (item in items) {
            if (!item.x.isFinite() || !item.y.isFinite()) return "position-non-finite"
            if (item.x < 0f || item.x > 1f || item.y < 0f || item.y > 1f) return "position-range"
        }
        if (items.map { it.x to it.y }.toSet().size != items.size) return "position-duplicate"

        val targets = items.filter { it.role == CaptureRole.TARGET }
        val distractors = items.filter { it.role == CaptureRole.DISTRACTOR }
        val expectedTargets = if (targetPresent) 1 else 0
        val expectedDistractors = if (distractorPresent) 1 else 0
        if (targets.size != expectedTargets) return "target-count"
        if (distractors.size != expectedDistractors) return "distractor-count"

        if (targets.any { it.shape != CaptureShape.DIAMOND }) return "target-shape"
        if (distractors.any { it.shape != CaptureShape.CIRCLE }) return "distractor-shape"
        if (items.any { it.role == CaptureRole.BASE && it.shape != CaptureShape.CIRCLE }) return "base-shape"

        if (targets.isNotEmpty() && distractors.isNotEmpty()) {
            val target = targets.single()
            val distractor = distractors.single()
            val targetSlot = slotOf(target)
            val distractorSlot = slotOf(distractor)
            if (targetSlot == null || distractorSlot == null) return "position-off-grid"
            val steps = maxOf(
                kotlin.math.abs(targetSlot.first - distractorSlot.first),
                kotlin.math.abs(targetSlot.second - distractorSlot.second),
            )
            if (steps < MIN_SLOT_SEPARATION) return "separation"
        }
        return null
    }

    /** Recovers the `(column, row)` slot from stored fractions, or null when not on the grid. */
    fun slotOf(item: CaptureItem): Pair<Int, Int>? {
        val column = kotlin.math.round(item.x * GRID_COLUMNS - 0.5f).toInt()
        val row = kotlin.math.round(item.y * GRID_ROWS - 0.5f).toInt()
        if (column !in 0 until GRID_COLUMNS || row !in 0 until GRID_ROWS) return null
        val centreX = (column + 0.5f) / GRID_COLUMNS
        val centreY = (row + 0.5f) / GRID_ROWS
        // The payload stores four decimals, so a slot centre round-trips within 5e-5.
        if (kotlin.math.abs(centreX - item.x) > 1e-3f || kotlin.math.abs(centreY - item.y) > 1e-3f) return null
        return column to row
    }

    companion object {
        /** Items per trial, fixed by the approved protocol. */
        const val SET_SIZE: Int = 9

        /** The slot grid the stored fractions resolve against. */
        const val GRID_COLUMNS: Int = 6
        const val GRID_ROWS: Int = 4

        /** Minimum Chebyshev distance in slots between the target and the distractor. */
        const val MIN_SLOT_SEPARATION: Int = 2

        /** `RRGGBB` (no alpha) — the payload carries no alpha channel. */
        private fun argbToHex(argb: Int): String =
            "%06X".format(java.util.Locale.US, argb and 0xFFFFFF)

        private fun hexToArgb(hex: String): Int? {
            if (hex.length != 6) return null
            val rgb = hex.toIntOrNull(16) ?: return null
            if (rgb !in 0..0xFFFFFF) return null
            return 0xFF000000.toInt() or rgb
        }

        fun decode(text: String): CaptureLayout? {
            if (!text.startsWith("v1|")) return null
            val parts = text.split('|')
            if (parts.size != 8) return null
            if (!parts[1].startsWith("size=")) return null
            if (!parts[2].startsWith("target=")) return null
            if (!parts[3].startsWith("distractor=")) return null
            if (!parts[4].startsWith("bg=")) return null
            if (!parts[5].startsWith("base=")) return null
            if (!parts[6].startsWith("dist=")) return null
            if (!parts[7].startsWith("items=")) return null

            val setSize = parts[1].removePrefix("size=").toIntOrNull() ?: return null
            if (setSize <= 0) return null
            val targetFlag = parts[2].removePrefix("target=")
            val distractorFlag = parts[3].removePrefix("distractor=")
            if (targetFlag != "0" && targetFlag != "1") return null
            if (distractorFlag != "0" && distractorFlag != "1") return null
            val backgroundColor = hexToArgb(parts[4].removePrefix("bg=")) ?: return null
            val baseColor = hexToArgb(parts[5].removePrefix("base=")) ?: return null
            val distractorColor = hexToArgb(parts[6].removePrefix("dist=")) ?: return null

            val rawItems = parts[7].removePrefix("items=")
            if (rawItems.isEmpty()) return null
            val items = rawItems.split(';').map { entry ->
                val fields = entry.split(',')
                if (fields.size != 4) return null
                val x = fields[0].toFloatOrNull() ?: return null
                val y = fields[1].toFloatOrNull() ?: return null
                val shape = when (fields[2]) {
                    "C" -> CaptureShape.CIRCLE
                    "D" -> CaptureShape.DIAMOND
                    else -> return null
                }
                val role = when (fields[3]) {
                    "B" -> CaptureRole.BASE
                    "T" -> CaptureRole.TARGET
                    "X" -> CaptureRole.DISTRACTOR
                    else -> return null
                }
                CaptureItem(x, y, shape, role)
            }
            if (items.size != setSize) return null
            return CaptureLayout(
                setSize = setSize,
                targetPresent = targetFlag == "1",
                distractorPresent = distractorFlag == "1",
                backgroundColor = backgroundColor,
                baseColor = baseColor,
                distractorColor = distractorColor,
                items = items,
            )
        }
    }
}

/**
 * The approved item-radius policy, as a value: a percentage of the shorter side of the visible
 * window, clamped to a dp range. It carries policy, never pixels, so a rotation, a fold or a
 * split-screen re-resolves against the live window.
 *
 * The three fields are derived from the hashed `DesignSpec.parameters` by the experiment; this
 * type holds no P05 parameter names and no default values.
 */
data class ItemGeometrySpec(
    val percentOfShorterSide: Double,
    val minDp: Double,
    val maxDp: Double,
) {
    init {
        require(percentOfShorterSide > 0.0) { "percentOfShorterSide must be > 0" }
        require(minDp >= 0.0) { "minDp must be >= 0" }
        require(minDp <= maxDp) { "minDp must be <= maxDp" }
    }
}

/**
 * The single item-radius calculation. It is the only clamp in the app: the experiment derives
 * the policy, the runner delivers it as state, and the renderer passes the live shorter side in
 * and converts the result to pixels with `.dp.toPx()`.
 */
object ItemGeometry {
    fun radiusDp(geometry: ItemGeometrySpec, shorterSideDp: Double): Double {
        require(shorterSideDp.isFinite() && shorterSideDp > 0.0) {
            "shorterSideDp must be finite and > 0"
        }
        val raw = (geometry.percentOfShorterSide / 100.0) * shorterSideDp
        return raw.coerceIn(geometry.minDp, geometry.maxDp)
    }
}

data class Stimulus(
    val word: String,
    val ink: InkColor,
    /** Set only for visual-search trials; null for Stroop. */
    val search: SearchLayout? = null,
    /** Set only for change-detection trials; null otherwise. */
    val changeDetection: ChangeDetectionLayout? = null,
    /** Set only for attentional-capture trials; null otherwise. */
    val capture: CaptureLayout? = null,
    /** Set only for reasoning trials; null otherwise. */
    val reasoning: ReasoningTrial? = null,
    /** Set only for sequential Bayesian-updating trials; null otherwise. */
    val bayes: BayesTrial? = null,
    /** Set only for confirmation-bias evidence-selection trials; null otherwise. */
    val confirmation: ConfirmationTrial? = null,
)

enum class TrialBlock {
    PRACTICE,
    READINESS,
    MAIN,
}

data class TrialSpec(
    /** Unique within a session. Practice and readiness trials come first. */
    val index: Int,
    val block: TrialBlock,
    val condition: String,
    val stimulus: Stimulus,
    /** The objectively correct answer, empty when the task has none. */
    val correctAnswer: String,
)

enum class SessionStatus {
    RUNNING,
    COMPLETED,
    ABORTED,
    INTERRUPTED,
}

enum class ResponseValidity {
    VALID,
    INVALID,
}

data class TrialResponse(
    val sessionId: SessionId,
    val trialIndex: Int,
    val block: TrialBlock,
    val condition: String,
    val stimulusWord: String,
    val stimulusInk: String,
    val correctAnswer: String,
    val userAnswer: String,
    val isCorrect: Boolean,
    /** Null only when the response is invalid. */
    val reactionTimeMs: Double?,
    val presentedAtNanos: Long,
    val respondedAtNanos: Long,
    val droppedFrames: Int,
    val validity: ResponseValidity,
    val invalidityReason: String? = null,
    /** Encoded search layout for P02; empty for experiments without one. */
    val stimulusPayload: String = "",
)

data class DeviceProfile(
    val manufacturer: String,
    val model: String,
    val androidApi: Int,
    val refreshRateHz: Float,
    val locale: String,
    val fontScale: Float,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
)

data class ExperimentSession(
    val sessionId: SessionId,
    val participantId: ParticipantId,
    val experimentId: ExperimentId,
    val protocolVersion: ProtocolVersion,
    val protocolHash: ProtocolHash,
    val scoringVersion: ScoringVersion,
    val applicationVersion: String,
    val randomSeed: Long,
    val startedAtEpochMillis: Long,
    val completedAtEpochMillis: Long?,
    val status: SessionStatus,
    val totalMainTrials: Int,
    val resumeCount: Int,
    val timingQuality: String,
    val device: DeviceProfile,
    val lastHeartbeatAtEpochMillis: Long,
    /** Null unless the session was aborted; stored in Room and included in JSON export. */
    val abortReason: String? = null,
)
