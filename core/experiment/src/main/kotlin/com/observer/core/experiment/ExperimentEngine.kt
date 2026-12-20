package com.observer.core.experiment

import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.MonoClock
import com.observer.core.model.ResponseValidity
import com.observer.core.model.SessionId
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import com.observer.core.model.TrialSpec

enum class ExperimentState {
    IDLE,
    INSTRUCTIONS,
    PRACTICE,
    READINESS,
    READY,
    RUNNING,
    PAUSED,
    COMPLETED,
    ABORTED,
    FAILED,
}

data class EngineEvent(
    val type: String,
    val atNanos: Long,
    val detail: String? = null,
)

sealed interface SubmitResult {
    data class Accepted(val response: TrialResponse) : SubmitResult
    data object DuplicateSubmission : SubmitResult
    data object NotAcceptingResponses : SubmitResult
    data object StimulusNotPresented : SubmitResult
    data object EmptyAnswer : SubmitResult
    data class NotInTrials(val reason: String) : SubmitResult
}

/**
 * Pure Kotlin state machine. It does not draw UI, navigate, persist or score.
 *
 * Submission is two-phase: [submit] validates and builds an immutable response, and
 * [confirmAdvance] moves on. The caller persists the response between the two calls, so
 * a failed write never loses a trial and never advances the session.
 */
class ExperimentEngine(
    val protocol: ExperimentProtocol,
    private val trials: List<TrialSpec>,
    private val clock: MonoClock,
    private val sessionId: SessionId,
) {
    var state: ExperimentState = ExperimentState.IDLE
        private set

    var currentTrial: TrialSpec? = null
        private set

    var pendingResponse: TrialResponse? = null
        private set

    private var presentedAtNanos: Long? = null
    private val storedResponses = mutableListOf<TrialResponse>()
    private val submittedIndexes = mutableSetOf<Int>()
    private val eventLog = mutableListOf<EngineEvent>()
    private var lastPausedState: ExperimentState? = null

    val responses: List<TrialResponse> get() = storedResponses.toList()
    val events: List<EngineEvent> get() = eventLog.toList()

    /** True only after a presentation timestamp has been accepted for the current trial. */
    val isStimulusPresented: Boolean get() = presentedAtNanos != null

    val blockTrials: List<TrialSpec>
        get() {
            val block = when (state) {
                ExperimentState.PRACTICE -> TrialBlock.PRACTICE
                ExperimentState.READINESS, ExperimentState.READY -> TrialBlock.READINESS
                ExperimentState.RUNNING, ExperimentState.PAUSED -> TrialBlock.MAIN
                else -> return emptyList()
            }
            return trials.filter { it.block == block }
        }

    fun trialNumberInBlock(): Int {
        val trial = currentTrial ?: return blockTrials.size.coerceAtLeast(0)
        val block = blockTrials
        return block.indexOfFirst { it.index == trial.index }.let { if (it < 0) 0 else it + 1 }
    }

    fun start(): Boolean {
        if (state != ExperimentState.IDLE) return false
        if (!validateTrials()) {
            state = ExperimentState.FAILED
            log("failed", "trial sequence does not match protocol")
            return false
        }
        state = ExperimentState.INSTRUCTIONS
        log("instructions")
        return true
    }

    fun beginPractice(): Boolean {
        if (state != ExperimentState.INSTRUCTIONS) return false
        if (protocol.design.practiceTrialCount == 0) {
            state = ExperimentState.READINESS
            currentTrial = firstOf(TrialBlock.READINESS)
            log("readiness")
            return true
        }
        state = ExperimentState.PRACTICE
        currentTrial = firstOf(TrialBlock.PRACTICE)
        log("practice")
        return true
    }

    fun markReady(): Boolean {
        if (state != ExperimentState.READINESS || currentTrial != null) return false
        state = ExperimentState.READY
        log("ready")
        return true
    }

    fun startMain(): Boolean {
        if (state != ExperimentState.READY) return false
        state = ExperimentState.RUNNING
        currentTrial = firstOf(TrialBlock.MAIN)
        log("running")
        return true
    }

    /** Records the frame timestamp after the stimulus is on screen. */
    fun present(frameNanos: Long = clock.nowNanos()): Long? {
        if (state != ExperimentState.PRACTICE &&
            state != ExperimentState.READINESS &&
            state != ExperimentState.RUNNING
        ) {
            return null
        }
        if (currentTrial == null || presentedAtNanos != null) return null
        presentedAtNanos = frameNanos
        log("presented", currentTrial?.index?.toString())
        return frameNanos
    }

    fun submit(answer: String, respondedAtNanos: Long = clock.nowNanos()): SubmitResult {
        if (state != ExperimentState.PRACTICE &&
            state != ExperimentState.READINESS &&
            state != ExperimentState.RUNNING
        ) {
            return SubmitResult.NotAcceptingResponses
        }
        val trial = currentTrial ?: return SubmitResult.NotInTrials("no current trial")
        if (pendingResponse != null) return SubmitResult.DuplicateSubmission
        if (trial.index in submittedIndexes) return SubmitResult.DuplicateSubmission
        if (answer.isBlank()) return SubmitResult.EmptyAnswer
        val presented = presentedAtNanos ?: return SubmitResult.StimulusNotPresented

        val elapsed = respondedAtNanos - presented
        val valid = elapsed >= 0
        val reactionTimeMs = if (valid) elapsed / 1_000_000.0 else null
        val response = TrialResponse(
            sessionId = sessionId,
            trialIndex = trial.index,
            block = trial.block,
            condition = trial.condition,
            stimulusWord = trial.stimulus.word,
            stimulusInk = trial.stimulus.ink.name,
            correctAnswer = trial.correctAnswer,
            userAnswer = answer,
            isCorrect = trial.correctAnswer.isNotEmpty() && trial.correctAnswer == answer,
            reactionTimeMs = reactionTimeMs,
            presentedAtNanos = presented,
            respondedAtNanos = respondedAtNanos,
            droppedFrames = 0,
            validity = if (valid) ResponseValidity.VALID else ResponseValidity.INVALID,
            invalidityReason = if (valid) null else "negative reaction time",
            // Persist whichever stimulus description the trial carries, so an exported
            // record can always be reconstructed. P01/P03 carry none and stay empty.
            stimulusPayload = trial.stimulus.search?.encode()
                ?: trial.stimulus.changeDetection?.encode()
                ?: trial.stimulus.capture?.encode()
                ?: trial.stimulus.reasoning?.payload()?.encode()
                ?: trial.stimulus.bayes?.payload()?.encode()
                ?: trial.stimulus.confirmation?.payload()?.encode()
                ?: "",
        )
        pendingResponse = response
        log("submitted", trial.index.toString())
        return SubmitResult.Accepted(response)
    }

    fun setDroppedFrames(count: Int) {
        val pending = pendingResponse ?: return
        pendingResponse = pending.copy(droppedFrames = count)
    }

    /** Moves to the next trial. Call only after the response is persisted. */
    fun confirmAdvance(): Boolean {
        val pending = pendingResponse ?: return false
        storedResponses += pending
        submittedIndexes += pending.trialIndex
        pendingResponse = null
        presentedAtNanos = null
        advancePointer(pending.trialIndex)
        log("advanced", pending.trialIndex.toString())
        return true
    }

    fun pause(): Boolean {
        // The pause button is visible for practice and readiness too, so it must work there.
        if (state != ExperimentState.PRACTICE &&
            state != ExperimentState.READINESS &&
            state != ExperimentState.RUNNING
        ) {
            return false
        }
        lastPausedState = state
        state = ExperimentState.PAUSED
        presentedAtNanos = null
        pendingResponse = null
        log("paused")
        return true
    }

    fun resume(): Boolean {
        if (state != ExperimentState.PAUSED) return false
        state = ExperimentState.READY
        log("resume-countdown")
        return true
    }

    fun resumeRunning(): Boolean {
        if (state != ExperimentState.READY || currentTrial == null) return false
        state = lastPausedState ?: ExperimentState.RUNNING
        lastPausedState = null
        presentedAtNanos = null
        log("resumed")
        return true
    }

    fun abort(reason: String): Boolean {
        if (state !in listOf(
                ExperimentState.INSTRUCTIONS,
                ExperimentState.PRACTICE,
                ExperimentState.READINESS,
                ExperimentState.READY,
                ExperimentState.RUNNING,
                ExperimentState.PAUSED,
            )
        ) {
            return false
        }
        state = ExperimentState.ABORTED
        currentTrial = null
        presentedAtNanos = null
        pendingResponse = null
        log("aborted", reason)
        return true
    }

    /**
     * Restores a session that was interrupted. Previously persisted responses are replayed
     * without creating new records, and the engine lands on the next unsaved trial.
     */
    fun restore(saved: List<TrialResponse>): Boolean {
        if (state != ExperimentState.IDLE) return false
        if (!start()) return false
        beginPractice()
        val ordered = saved.sortedBy { it.trialIndex }
        for (response in ordered) {
            val trial = currentTrial ?: break
            if (response.trialIndex != trial.index) break
            storedResponses += response
            submittedIndexes += response.trialIndex
            presentedAtNanos = null
            advancePointer(response.trialIndex)
        }
        log("restored", ordered.size.toString())
        return true
    }

    private fun advancePointer(completedIndex: Int) {
        val position = trials.indexOfFirst { it.index == completedIndex }
        val completed = trials.getOrNull(position)
        val next = trials.getOrNull(position + 1)
        if (next == null) {
            state = ExperimentState.COMPLETED
            currentTrial = null
            return
        }
        if (next.block == TrialBlock.MAIN && completed?.block != TrialBlock.MAIN) {
            state = ExperimentState.READY
            currentTrial = null
            return
        }
        currentTrial = next
        state = when (next.block) {
            TrialBlock.PRACTICE -> ExperimentState.PRACTICE
            TrialBlock.READINESS -> ExperimentState.READINESS
            TrialBlock.MAIN -> ExperimentState.RUNNING
        }
    }

    private fun firstOf(block: TrialBlock): TrialSpec? =
        trials.firstOrNull { it.block == block }

    private fun validateTrials(): Boolean {
        if (trials.size != protocol.totalTrials) return false
        if (trials.map { it.index }.toSet().size != trials.size) return false
        val practice = trials.count { it.block == TrialBlock.PRACTICE }
        val readiness = trials.count { it.block == TrialBlock.READINESS }
        val main = trials.count { it.block == TrialBlock.MAIN }
        if (practice != protocol.design.practiceTrialCount) return false
        if (readiness != protocol.design.readinessTrialCount) return false
        if (main != protocol.design.mainTrialCount) return false
        val counts = trials.filter { it.block == TrialBlock.MAIN }
            .groupingBy { it.condition }
            .eachCount()
        return counts == protocol.design.conditionCounts
    }

    private fun log(type: String, detail: String? = null) {
        eventLog += EngineEvent(type, clock.nowNanos(), detail)
    }
}
