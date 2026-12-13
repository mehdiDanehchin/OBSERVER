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
 * The sample and test arrays shown on one change-detection trial. It is stored with the
 * raw response, so the display can be reconstructed later without regenerating it.
 */
data class ChangeDetectionLayout(
    val setSize: Int,
    val changed: Boolean,
    val changeIndex: Int,
    val sample: List<ChangeDetectionItem>,
    val test: List<ChangeDetectionItem>,
) {
    fun encode(): String {
        fun arr(items: List<ChangeDetectionItem>): String =
            items.joinToString(";") { item ->
                "%.4f,%.4f,%d".format(java.util.Locale.US, item.x, item.y, item.color)
            }
        return "v1|size=$setSize|changed=${if (changed) 1 else 0}|changeIndex=$changeIndex|sample=${arr(sample)}|test=${arr(test)}"
    }

    companion object {
        fun decode(text: String): ChangeDetectionLayout? {
            if (!text.startsWith("v1|")) return null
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
            fun parseArray(raw: String): List<ChangeDetectionItem>? {
                if (raw.isEmpty()) return null
                val items = raw.split(';').map { entry ->
                    val fields = entry.split(',')
                    if (fields.size != 3) return null
                    val x = fields[0].toFloatOrNull() ?: return null
                    val y = fields[1].toFloatOrNull() ?: return null
                    val color = fields[2].toIntOrNull() ?: return null
                    if (color !in 0..8) return null
                    ChangeDetectionItem(x, y, color)
                }
                if (items.size != setSize) return null
                return items
            }
            val sample = parseArray(parts[4].removePrefix("sample=")) ?: return null
            val test = parseArray(parts[5].removePrefix("test=")) ?: return null
            return ChangeDetectionLayout(setSize, changed, changeIndex, sample, test)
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
