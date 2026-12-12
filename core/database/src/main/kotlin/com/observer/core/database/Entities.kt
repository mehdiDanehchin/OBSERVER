package com.observer.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "experiment_sessions")
data class SessionEntity(
    @PrimaryKey val sessionId: String,
    val participantId: String,
    val experimentId: String,
    val protocolVersion: String,
    val protocolHash: String,
    val scoringVersion: String,
    val applicationVersion: String,
    val randomSeed: Long,
    val startedAtEpochMillis: Long,
    val completedAtEpochMillis: Long?,
    val status: String,
    val totalMainTrials: Int,
    val resumeCount: Int,
    val timingQuality: String,
    val manufacturer: String,
    val model: String,
    val androidApi: Int,
    val refreshRateHz: Float,
    val locale: String,
    val fontScale: Float,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val lastHeartbeatAtEpochMillis: Long,
    val abortReason: String?,
)

@Entity(
    tableName = "trial_responses",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["sessionId", "trialIndex"], unique = true),
        Index(value = ["sessionId"]),
    ],
)
data class TrialResponseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val trialIndex: Int,
    val block: String,
    val condition: String,
    val stimulusWord: String,
    val stimulusInk: String,
    val correctAnswer: String,
    val userAnswer: String,
    val isCorrect: Boolean,
    val reactionTimeMs: Double?,
    val presentedAtNanos: Long,
    val respondedAtNanos: Long,
    val droppedFrames: Int,
    val validity: String,
    val invalidityReason: String?,
    @ColumnInfo(defaultValue = "''") val stimulusPayload: String = "",
)

@Entity(
    tableName = "session_events",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId"])],
)
data class SessionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val event: String,
    val detail: String?,
    val atEpochMillis: Long,
)

@Entity(tableName = "consent_records")
data class ConsentEntity(
    @PrimaryKey val consentVersion: String,
    val acceptedAtEpochMillis: Long,
)
