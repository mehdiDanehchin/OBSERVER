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

data class Stimulus(
    val word: String,
    val ink: InkColor,
    /** Set only for visual-search trials; null for Stroop. */
    val search: SearchLayout? = null,
    /** Set only for change-detection trials; null otherwise. */
    val changeDetection: ChangeDetectionLayout? = null,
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
)
