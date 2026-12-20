package com.observer.core.database

import android.content.Context
import androidx.core.content.FileProvider
import com.observer.core.model.ExportService
import com.observer.core.model.ObserverError
import com.observer.core.model.ObserverResult
import com.observer.core.model.SessionId
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

class RoomExportService(
    private val context: Context,
    private val database: ObserverDatabase,
) : ExportService {

    private val dao get() = database.observerDao()

    override suspend fun exportCsv(sessionId: SessionId): ObserverResult<String> = runCatching {
        val session = dao.getSession(sessionId.value)
            ?: return ObserverResult.Failure(ObserverError.SessionNotFound)
        val responses = dao.getResponses(sessionId.value)
        val directory = exportDirectory()
        val file = File(directory, "observer_${session.experimentId}_${sessionId.value}.csv")
        val header = listOf(
            "session_id", "protocol_version", "protocol_hash", "trial_index", "block", "condition",
            "stimulus_word", "stimulus_ink", "correct_answer", "user_answer", "is_correct",
            "reaction_time_ms", "presented_at_nanos", "responded_at_nanos", "dropped_frames",
            "validity", "invalidity_reason", "stimulus_payload",
        )
        file.outputStream().bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write("\uFEFF")
            writer.write(header.joinToString(","))
            writer.write("\n")
            for (response in responses) {
                val row = listOf(
                    sessionId.value,
                    session.protocolVersion,
                    session.protocolHash,
                    response.trialIndex.toString(),
                    response.block,
                    response.condition,
                    response.stimulusWord,
                    response.stimulusInk,
                    response.correctAnswer,
                    response.userAnswer,
                    response.isCorrect.toString(),
                    response.reactionTimeMs?.toString() ?: "",
                    response.presentedAtNanos.toString(),
                    response.respondedAtNanos.toString(),
                    response.droppedFrames.toString(),
                    response.validity,
                    response.invalidityReason ?: "",
                    response.stimulusPayload,
                )
                writer.write(row.joinToString(",") { escapeCsv(it) })
                writer.write("\n")
            }
        }
        ObserverResult.Success(uriFor(file))
    }.getOrElse { ObserverResult.Failure(ObserverError.StorageFailure("csv-export")) }

    override suspend fun exportJson(sessionId: SessionId): ObserverResult<String> = runCatching {
        val session = dao.getSession(sessionId.value)
            ?: return ObserverResult.Failure(ObserverError.SessionNotFound)
        val responses = dao.getResponses(sessionId.value)
        val root = JSONObject()
        root.put("application_version", session.applicationVersion)
        root.put("experiment_id", session.experimentId)
        root.put("session_id", session.sessionId)
        root.put("protocol_version", session.protocolVersion)
        root.put("protocol_hash", session.protocolHash)
        root.put("scoring_version", session.scoringVersion)
        root.put("random_seed", session.randomSeed)
        root.put("started_at_epoch_ms", session.startedAtEpochMillis)
        root.put("completed_at_epoch_ms", session.completedAtEpochMillis ?: JSONObject.NULL)
        root.put("status", session.status)
        root.put("abort_reason", session.abortReason ?: JSONObject.NULL)
        root.put("total_main_trials", session.totalMainTrials)
        val device = JSONObject()
            .put("manufacturer", session.manufacturer)
            .put("model", session.model)
            .put("android_api", session.androidApi)
            .put("refresh_rate_hz", session.refreshRateHz.toDouble())
            .put("locale", session.locale)
            .put("font_scale", session.fontScale.toDouble())
        root.put("device", device)
        val array = JSONArray()
        for (response in responses) {
            array.put(
                JSONObject()
                    .put("trial_index", response.trialIndex)
                    .put("block", response.block)
                    .put("condition", response.condition)
                    .put("stimulus_word", response.stimulusWord)
                    .put("stimulus_ink", response.stimulusInk)
                    .put("correct_answer", response.correctAnswer)
                    .put("user_answer", response.userAnswer)
                    .put("is_correct", response.isCorrect)
                    .put("reaction_time_ms", response.reactionTimeMs ?: JSONObject.NULL)
                    .put("presented_at_nanos", response.presentedAtNanos)
                    .put("responded_at_nanos", response.respondedAtNanos)
                    .put("dropped_frames", response.droppedFrames)
                    .put("validity", response.validity)
                    .put("invalidity_reason", response.invalidityReason ?: JSONObject.NULL)
                    .put("stimulus_payload", response.stimulusPayload),
            )
        }
        root.put("responses", array)
        val directory = exportDirectory()
        val file = File(directory, "observer_${session.experimentId}_${sessionId.value}.json")
        file.writeText(root.toString(2), Charsets.UTF_8)
        ObserverResult.Success(uriFor(file))
    }.getOrElse { ObserverResult.Failure(ObserverError.StorageFailure("json-export")) }

    override suspend fun deleteSession(sessionId: SessionId): ObserverResult<Unit> = runCatching {
        dao.deleteSession(sessionId.value)
        ObserverResult.Success(Unit)
    }.getOrElse { ObserverResult.Failure(ObserverError.StorageFailure("delete")) }

    private fun exportDirectory(): File {
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val directory = File(context.cacheDir, "exports/$stamp")
        if (!directory.exists()) directory.mkdirs()
        return directory
    }

    private fun uriFor(file: File): String =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()

    private fun escapeCsv(value: String): String =
        if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
}
