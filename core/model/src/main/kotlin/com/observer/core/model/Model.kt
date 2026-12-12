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

data class Stimulus(
    val word: String,
    val ink: InkColor,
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
