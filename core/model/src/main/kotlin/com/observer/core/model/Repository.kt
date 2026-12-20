package com.observer.core.model

sealed interface ObserverError {
    data object StorageUnavailable : ObserverError
    data class StorageFailure(val code: String) : ObserverError
    data object SessionNotFound : ObserverError
    data object ProtocolMismatch : ObserverError
    data object InsufficientData : ObserverError
    data class Validation(val code: String) : ObserverError
}

sealed class ObserverResult<out T> {
    data class Success<T>(val value: T) : ObserverResult<T>()
    data class Failure(val error: ObserverError) : ObserverResult<Nothing>()

    fun getOrNull(): T? = (this as? Success)?.value
}

/** Monotonic clock. Never use wall-clock time for reaction times. */
interface MonoClock {
    fun nowNanos(): Long
}

interface SessionRepository {
    suspend fun createSession(session: ExperimentSession): ObserverResult<Unit>
    suspend fun appendResponse(response: TrialResponse): ObserverResult<Unit>
    suspend fun completeSession(sessionId: SessionId, completedAtEpochMillis: Long): ObserverResult<Unit>
    suspend fun abortSession(sessionId: SessionId, reason: String, atEpochMillis: Long): ObserverResult<Unit>
    suspend fun updateHeartbeat(sessionId: SessionId, atEpochMillis: Long): ObserverResult<Unit>
    suspend fun markInterruptedOlderThan(cutoffEpochMillis: Long): ObserverResult<Int>
    suspend fun incrementResumeCount(sessionId: SessionId): ObserverResult<Unit>
    suspend fun getSession(sessionId: SessionId): ObserverResult<ExperimentSession>
    suspend fun getResponses(sessionId: SessionId): ObserverResult<List<TrialResponse>>
    suspend fun getSessions(): ObserverResult<List<ExperimentSession>>
    suspend fun appendEvent(sessionId: SessionId, event: String, atEpochMillis: Long): ObserverResult<Unit>
    suspend fun recordConsent(version: String, acceptedAtEpochMillis: Long): ObserverResult<Unit>

    /** Deletes every stored session and its trials. Used by test setup and the data reset flow. */
    suspend fun deleteAllSessions(): ObserverResult<Unit>
}

interface ExportService {
    /** Writes a UTF-8 BOM CSV file and returns its shareable content URI as a string. */
    suspend fun exportCsv(sessionId: SessionId): ObserverResult<String>

    /** Writes a JSON document and returns its shareable content URI as a string. */
    suspend fun exportJson(sessionId: SessionId): ObserverResult<String>

    suspend fun deleteSession(sessionId: SessionId): ObserverResult<Unit>
}
