package com.observer.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface ObserverDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSession(session: SessionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertResponse(response: TrialResponseEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEvent(event: SessionEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsent(consent: ConsentEntity)

    @Query("UPDATE experiment_sessions SET lastHeartbeatAtEpochMillis = :at WHERE sessionId = :sessionId")
    suspend fun updateHeartbeat(sessionId: String, at: Long)

    @Query(
        "UPDATE experiment_sessions SET status = 'COMPLETED', completedAtEpochMillis = :at " +
            "WHERE sessionId = :sessionId",
    )
    suspend fun completeSession(sessionId: String, at: Long)

    @Query(
        "UPDATE experiment_sessions SET status = 'ABORTED', abortReason = :reason, completedAtEpochMillis = :at " +
            "WHERE sessionId = :sessionId",
    )
    suspend fun abortSession(sessionId: String, reason: String, at: Long)

    @Query(
        "UPDATE experiment_sessions SET status = 'INTERRUPTED' " +
            "WHERE status = 'RUNNING' AND lastHeartbeatAtEpochMillis < :cutoff",
    )
    suspend fun markInterrupted(cutoff: Long): Int

    @Query("UPDATE experiment_sessions SET resumeCount = resumeCount + 1 WHERE sessionId = :sessionId")
    suspend fun incrementResumeCount(sessionId: String)

    @Query("SELECT * FROM experiment_sessions WHERE sessionId = :sessionId")
    suspend fun getSession(sessionId: String): SessionEntity?

    @Query("SELECT * FROM trial_responses WHERE sessionId = :sessionId ORDER BY trialIndex ASC")
    suspend fun getResponses(sessionId: String): List<TrialResponseEntity>

    @Query("SELECT * FROM experiment_sessions ORDER BY startedAtEpochMillis DESC")
    suspend fun getSessions(): List<SessionEntity>

    @Query("DELETE FROM experiment_sessions WHERE sessionId = :sessionId")
    suspend fun deleteSession(sessionId: String)

    /** Removes every session; trial responses follow through the foreign-key cascade. */
    @Query("DELETE FROM experiment_sessions")
    suspend fun deleteAllSessions()

    /** Response and heartbeat land in one transaction, so a saved trial always has a heartbeat. */
    @Transaction
    suspend fun appendResponseAndHeartbeat(response: TrialResponseEntity, heartbeatAt: Long) {
        insertResponse(response)
        updateHeartbeat(response.sessionId, heartbeatAt)
    }
}
