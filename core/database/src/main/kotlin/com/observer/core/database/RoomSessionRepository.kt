package com.observer.core.database

import android.database.sqlite.SQLiteConstraintException
import com.observer.core.model.DeviceProfile
import com.observer.core.model.ExperimentId
import com.observer.core.model.ExperimentSession
import com.observer.core.model.ObserverError
import com.observer.core.model.ObserverResult
import com.observer.core.model.ParticipantId
import com.observer.core.model.ProtocolHash
import com.observer.core.model.ProtocolVersion
import com.observer.core.model.ResponseValidity
import com.observer.core.model.SessionId
import com.observer.core.model.SessionRepository
import com.observer.core.model.SessionStatus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse

class RoomSessionRepository(
    private val database: ObserverDatabase,
) : SessionRepository {

    private val dao get() = database.observerDao()

    override suspend fun createSession(session: ExperimentSession): ObserverResult<Unit> = execute {
        dao.insertSession(session.toEntity())
    }

    override suspend fun appendResponse(response: TrialResponse): ObserverResult<Unit> = execute {
        dao.appendResponseAndHeartbeat(
            response = response.toEntity(),
            heartbeatAt = System.currentTimeMillis(),
        )
    }

    override suspend fun completeSession(sessionId: SessionId, completedAtEpochMillis: Long): ObserverResult<Unit> =
        execute { dao.completeSession(sessionId.value, completedAtEpochMillis) }

    override suspend fun abortSession(
        sessionId: SessionId,
        reason: String,
        atEpochMillis: Long,
    ): ObserverResult<Unit> = execute {
        dao.abortSession(sessionId.value, reason, atEpochMillis)
    }

    override suspend fun updateHeartbeat(sessionId: SessionId, atEpochMillis: Long): ObserverResult<Unit> =
        execute { dao.updateHeartbeat(sessionId.value, atEpochMillis) }

    override suspend fun markInterruptedOlderThan(cutoffEpochMillis: Long): ObserverResult<Int> =
        execute { dao.markInterrupted(cutoffEpochMillis) }

    override suspend fun incrementResumeCount(sessionId: SessionId): ObserverResult<Unit> =
        execute { dao.incrementResumeCount(sessionId.value) }

    override suspend fun getSession(sessionId: SessionId): ObserverResult<ExperimentSession> {
        val entity = runCatching { dao.getSession(sessionId.value) }.getOrElse {
            return ObserverResult.Failure(ObserverError.StorageFailure("session-read"))
        }
        return if (entity == null) {
            ObserverResult.Failure(ObserverError.SessionNotFound)
        } else {
            ObserverResult.Success(entity.toModel())
        }
    }

    override suspend fun getResponses(sessionId: SessionId): ObserverResult<List<TrialResponse>> = execute {
        dao.getResponses(sessionId.value).map { it.toModel() }
    }

    override suspend fun getSessions(): ObserverResult<List<ExperimentSession>> = execute {
        dao.getSessions().map { it.toModel() }
    }

    override suspend fun appendEvent(
        sessionId: SessionId,
        event: String,
        atEpochMillis: Long,
    ): ObserverResult<Unit> = execute {
        dao.insertEvent(
            SessionEventEntity(
                sessionId = sessionId.value,
                event = event,
                detail = null,
                atEpochMillis = atEpochMillis,
            ),
        )
    }

    override suspend fun recordConsent(
        version: String,
        acceptedAtEpochMillis: Long,
    ): ObserverResult<Unit> = execute {
        dao.insertConsent(ConsentEntity(version, acceptedAtEpochMillis))
    }

    override suspend fun deleteAllSessions(): ObserverResult<Unit> = execute {
        dao.deleteAllSessions()
    }

    private suspend fun <T> execute(block: suspend () -> T): ObserverResult<T> = try {
        ObserverResult.Success(block())
    } catch (error: SQLiteConstraintException) {
        ObserverResult.Failure(ObserverError.StorageFailure("constraint:${error.message ?: "unknown"}"))
    } catch (error: Exception) {
        ObserverResult.Failure(ObserverError.StorageFailure("storage:${error.javaClass.simpleName}"))
    }
}

internal fun ExperimentSession.toEntity() = SessionEntity(
    sessionId = sessionId.value,
    participantId = participantId.value,
    experimentId = experimentId.value,
    protocolVersion = protocolVersion.value,
    protocolHash = protocolHash.value,
    scoringVersion = scoringVersion.value,
    applicationVersion = applicationVersion,
    randomSeed = randomSeed,
    startedAtEpochMillis = startedAtEpochMillis,
    completedAtEpochMillis = completedAtEpochMillis,
    status = status.name,
    totalMainTrials = totalMainTrials,
    resumeCount = resumeCount,
    timingQuality = timingQuality,
    manufacturer = device.manufacturer,
    model = device.model,
    androidApi = device.androidApi,
    refreshRateHz = device.refreshRateHz,
    locale = device.locale,
    fontScale = device.fontScale,
    screenWidthPx = device.screenWidthPx,
    screenHeightPx = device.screenHeightPx,
    lastHeartbeatAtEpochMillis = lastHeartbeatAtEpochMillis,
    abortReason = null,
)

internal fun SessionEntity.toModel() = ExperimentSession(
    sessionId = SessionId(sessionId),
    participantId = ParticipantId(participantId),
    experimentId = ExperimentId(experimentId),
    protocolVersion = ProtocolVersion(protocolVersion),
    protocolHash = ProtocolHash(protocolHash),
    scoringVersion = com.observer.core.model.ScoringVersion(scoringVersion),
    applicationVersion = applicationVersion,
    randomSeed = randomSeed,
    startedAtEpochMillis = startedAtEpochMillis,
    completedAtEpochMillis = completedAtEpochMillis,
    status = runCatching { SessionStatus.valueOf(status) }.getOrDefault(SessionStatus.INTERRUPTED),
    totalMainTrials = totalMainTrials,
    resumeCount = resumeCount,
    timingQuality = timingQuality,
    device = DeviceProfile(
        manufacturer = manufacturer,
        model = model,
        androidApi = androidApi,
        refreshRateHz = refreshRateHz,
        locale = locale,
        fontScale = fontScale,
        screenWidthPx = screenWidthPx,
        screenHeightPx = screenHeightPx,
    ),
    lastHeartbeatAtEpochMillis = lastHeartbeatAtEpochMillis,
    abortReason = abortReason,
)

internal fun TrialResponse.toEntity() = TrialResponseEntity(
    sessionId = sessionId.value,
    trialIndex = trialIndex,
    block = block.name,
    condition = condition,
    stimulusWord = stimulusWord,
    stimulusInk = stimulusInk,
    correctAnswer = correctAnswer,
    userAnswer = userAnswer,
    isCorrect = isCorrect,
    reactionTimeMs = reactionTimeMs,
    presentedAtNanos = presentedAtNanos,
    respondedAtNanos = respondedAtNanos,
    droppedFrames = droppedFrames,
    validity = validity.name,
    invalidityReason = invalidityReason,
    stimulusPayload = stimulusPayload,
)

internal fun TrialResponseEntity.toModel() = TrialResponse(
    sessionId = SessionId(sessionId),
    trialIndex = trialIndex,
    block = runCatching { TrialBlock.valueOf(block) }.getOrDefault(TrialBlock.MAIN),
    condition = condition,
    stimulusWord = stimulusWord,
    stimulusInk = stimulusInk,
    correctAnswer = correctAnswer,
    userAnswer = userAnswer,
    isCorrect = isCorrect,
    reactionTimeMs = reactionTimeMs,
    presentedAtNanos = presentedAtNanos,
    respondedAtNanos = respondedAtNanos,
    droppedFrames = droppedFrames,
    validity = runCatching { ResponseValidity.valueOf(validity) }.getOrDefault(ResponseValidity.INVALID),
    invalidityReason = invalidityReason,
    stimulusPayload = stimulusPayload,
)
