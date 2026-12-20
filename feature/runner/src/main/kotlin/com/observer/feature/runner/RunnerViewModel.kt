package com.observer.feature.runner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.observer.core.experiment.ExperimentEngine
import com.observer.core.experiment.ExperimentState
import com.observer.core.experiment.SubmitResult
import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.DeviceProfile
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ExperimentSession
import com.observer.core.model.InkColor
import com.observer.core.model.ItemGeometrySpec
import com.observer.core.model.MonoClock
import com.observer.core.model.ObserverResult
import com.observer.core.model.ParticipantId
import com.observer.core.model.SessionId
import com.observer.core.model.SessionRepository
import com.observer.core.model.SessionStatus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialSpec
import com.observer.core.model.parameterLong
import com.observer.core.timing.FrameSampler
import com.observer.core.timing.FrameTimer
import com.observer.core.timing.TimingQuality
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class RunnerPhase {
    LOADING,
    INSTRUCTIONS,
    PRACTICE,
    READINESS,
    READY,
    RUNNING,
    PAUSED,
    COMPLETED,
    ABORTED,
    ERROR,
}

data class RunnerUiState(
    val phase: RunnerPhase = RunnerPhase.LOADING,
    val sessionId: String? = null,
    val experimentId: String = "P01",
    val trial: TrialSpec? = null,
    val trialNumber: Int = 0,
    val totalInBlock: Int = 0,
    val savedResponses: Int = 0,
    val isSubmitting: Boolean = false,
    /** True only after the engine has accepted a presentation timestamp for this trial. */
    val stimulusPresented: Boolean = false,
    val error: String? = null,
    /** P04 presentation timings in milliseconds, read from the protocol. Zero when unused. */
    val fixationMs: Long = 0L,
    val encodingMs: Long = 0L,
    val retentionMs: Long = 0L,
    /**
     * Immutable presentation geometry supplied by the selected registry entry; `null` when the
     * experiment declares none. Session-constant: copied through every state update, never
     * re-derived here.
     */
    val itemGeometry: ItemGeometrySpec? = null,
    /** The participant's most recent answer, used by sequential tasks to show the prior estimate. */
    val previousAnswer: String? = null,
    /**
     * Answers recorded so far in this session, in trial order (`answers[i]` is the answer to the
     * trial with index `i`). Sequential scenarios read earlier selections from here; nulls do
     * not occur because the engine only advances after a persisted answer.
     */
    val answers: List<String> = emptyList(),
)

sealed interface RunnerEffect {
    data class ShowResults(val sessionId: String) : RunnerEffect
    data object Exit : RunnerEffect
}

class RunnerViewModel(
    private val existingSessionId: String?,
    private val repository: SessionRepository,
    private val clock: MonoClock,
    private val frameTimer: FrameTimer,
    private val participantId: String,
    private val deviceProfile: DeviceProfile,
    private val applicationVersion: String,
    private val protocol: ExperimentProtocol,
    private val generator: TrialGenerator,
    /** Optional presentation geometry carried by the selected registry entry. */
    private val itemGeometry: ItemGeometrySpec? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(RunnerUiState())
    val state: StateFlow<RunnerUiState> = _state.asStateFlow()

    // P04 reads its presentation timings from the protocol so the executed procedure and
    // the hashed protocol cannot drift apart. Other experiments leave these at zero.
    private val protocolFixationMs: Long = protocol.design.parameterLong("fixationMs") ?: 0L
    private val protocolEncodingMs: Long = protocol.design.parameterLong("encodingMs") ?: 0L
    private val protocolRetentionMs: Long = protocol.design.parameterLong("retentionMs") ?: 0L

    private val _effects = MutableSharedFlow<RunnerEffect>()
    val effects: SharedFlow<RunnerEffect> = _effects

    private var engine: ExperimentEngine? = null
    private var session: ExperimentSession? = null
    private var heartbeatJob: Job? = null
    private var completedHandled = false
    private var frameSampler: FrameSampler? = null

    init {
        viewModelScope.launch {
            if (existingSessionId == null) createNewSession() else restoreSession(existingSessionId)
        }
    }

    private suspend fun createNewSession() {
        val sessionId = SessionId(java.util.UUID.randomUUID().toString())
        val seed = Random.Default.nextLong()
        val trials = generator.generate(protocol, seed)
        val newSession = ExperimentSession(
            sessionId = sessionId,
            participantId = ParticipantId(participantId),
            experimentId = protocol.experimentId,
            protocolVersion = protocol.protocolVersion,
            protocolHash = protocol.protocolHash,
            scoringVersion = protocol.scoring.version,
            applicationVersion = applicationVersion,
            randomSeed = seed,
            startedAtEpochMillis = System.currentTimeMillis(),
            completedAtEpochMillis = null,
            status = SessionStatus.RUNNING,
            totalMainTrials = protocol.design.mainTrialCount,
            resumeCount = 0,
            timingQuality = TimingQuality.describe(deviceProfile.refreshRateHz),
            device = deviceProfile,
            lastHeartbeatAtEpochMillis = System.currentTimeMillis(),
        )
        when (val result = repository.createSession(newSession)) {
            is ObserverResult.Failure -> fail("create-${result.error}")
            is ObserverResult.Success -> {
                session = newSession
                val newEngine = ExperimentEngine(protocol, trials, clock, sessionId)
                engine = newEngine
                newEngine.start()
                _state.value = RunnerUiState(
                    phase = RunnerPhase.INSTRUCTIONS,
                    sessionId = sessionId.value,
                    experimentId = protocol.experimentId.value,
                    fixationMs = protocolFixationMs,
                    encodingMs = protocolEncodingMs,
                    retentionMs = protocolRetentionMs,
                    itemGeometry = itemGeometry,
                )
                startHeartbeat()
            }
        }
    }

    private suspend fun restoreSession(id: String) {
        val sessionId = SessionId(id)
        val loaded = repository.getSession(sessionId)
        if (loaded is ObserverResult.Failure) {
            fail("session-${loaded.error}")
            return
        }
        val found = (loaded as ObserverResult.Success).value
        if (found.protocolHash != protocol.protocolHash) {
            fail("protocol-mismatch")
            return
        }
        val saved = repository.getResponses(sessionId)
        val responses = if (saved is ObserverResult.Success) saved.value else emptyList()
        val trials = generator.generate(protocol, found.randomSeed)
        val restored = ExperimentEngine(protocol, trials, clock, sessionId)
        restored.restore(responses)
        engine = restored
        session = found.copy(status = SessionStatus.RUNNING)
        repository.incrementResumeCount(sessionId)
        repository.appendEvent(sessionId, "resumed", System.currentTimeMillis())
        _state.value = RunnerUiState(
            phase = mapPhase(restored.state, restored),
            sessionId = id,
            experimentId = protocol.experimentId.value,
            trial = restored.currentTrial,
            trialNumber = restored.trialNumberInBlock(),
            totalInBlock = restored.blockTrials.size,
            savedResponses = restored.responses.size,
            fixationMs = protocolFixationMs,
            encodingMs = protocolEncodingMs,
            retentionMs = protocolRetentionMs,
            itemGeometry = itemGeometry,
            answers = restored.responses.map { it.userAnswer },
        )
        startHeartbeat()
    }

    fun beginPractice() {
        val current = engine ?: return
        if (!current.beginPractice()) return
        refresh()
    }

    fun onCountdownFinished() {
        val current = engine ?: return
        if (current.state == ExperimentState.READY) {
            if (current.currentTrial == null) current.startMain() else current.resumeRunning()
            refresh()
        }
    }

    /** Called from the UI inside the first frame after the stimulus is drawn. */
    fun onStimulusDrawn() {
        viewModelScope.launch {
            val timestamp = frameTimer.awaitFrameNanos()
            engine?.present(timestamp)
            _state.value = _state.value.copy(stimulusPresented = engine?.isStimulusPresented == true)
            // Count frames only while the stimulus is on screen, from the presentation frame on.
            frameSampler = FrameSampler(deviceProfile.refreshRateHz).also { it.start() }
        }
    }

    fun answer(ink: InkColor, respondedAtNanos: Long) = answerText(ink.name, respondedAtNanos)

    /** Text answers are used by experiments without colour buttons, for example P02. */
    fun answerText(answer: String, respondedAtNanos: Long) {
        if (_state.value.isSubmitting) return
        val current = engine ?: return
        // Stop the frame window before the answer is accepted so the count matches the trial.
        val sample = frameSampler?.stop()
        frameSampler = null
        when (val result = current.submit(answer, respondedAtNanos)) {
            is SubmitResult.Accepted -> {
                sample?.let { current.setDroppedFrames(it.droppedFrames) }
                _state.value = _state.value.copy(isSubmitting = true, error = null)
                persist(result.response)
            }
            SubmitResult.DuplicateSubmission, SubmitResult.StimulusNotPresented,
            SubmitResult.NotAcceptingResponses, SubmitResult.EmptyAnswer,
            is SubmitResult.NotInTrials -> Unit
        }
    }

    private fun persist(submitted: com.observer.core.model.TrialResponse) {
        val current = engine ?: return
        // Read the pending response again: it may carry the frame-drop count added after submit.
        val response = current.pendingResponse ?: submitted
        viewModelScope.launch {
            when (val result = repository.appendResponse(response)) {
                is ObserverResult.Success -> {
                    current.confirmAdvance()
                    _state.value = _state.value.copy(isSubmitting = false)
                    refresh()
                }
                is ObserverResult.Failure -> {
                    _state.value = _state.value.copy(
                        isSubmitting = false,
                        error = "ذخیره پاسخ انجام نشد. دوباره تلاش کن.",
                    )
                }
            }
        }
    }

    fun retryPersist() {
        val pending = engine?.pendingResponse ?: return
        _state.value = _state.value.copy(isSubmitting = true, error = null)
        persist(pending)
    }

    fun pause() {
        val current = engine ?: return
        frameSampler?.stop()
        frameSampler = null
        if (current.pause()) refresh()
    }

    fun resume() {
        val current = engine ?: return
        if (current.resume()) refresh()
    }

    fun abort() {
        val current = engine ?: return
        frameSampler?.stop()
        frameSampler = null
        val active = session ?: return
        if (!current.abort("user-abort")) return
        viewModelScope.launch {
            repository.abortSession(active.sessionId, "user-abort", System.currentTimeMillis())
            _effects.emit(RunnerEffect.Exit)
        }
    }

    private fun refresh() {
        val current = engine ?: return
        if (!completedHandled && current.state == ExperimentState.COMPLETED) {
            completedHandled = true
            val active = session
            viewModelScope.launch {
                if (active != null) {
                    repository.completeSession(active.sessionId, System.currentTimeMillis())
                    _effects.emit(RunnerEffect.ShowResults(active.sessionId.value))
                }
            }
        }
        _state.value = _state.value.copy(
            phase = mapPhase(current.state, current),
            trial = current.currentTrial,
            trialNumber = current.trialNumberInBlock(),
            totalInBlock = current.blockTrials.size,
            savedResponses = current.responses.size,
            isSubmitting = false,
            stimulusPresented = current.isStimulusPresented,
            previousAnswer = current.responses.lastOrNull()?.userAnswer,
            answers = current.responses.map { it.userAnswer },
            error = null,
        )
    }

    private fun mapPhase(engineState: ExperimentState, current: ExperimentEngine): RunnerPhase =
        when (engineState) {
            ExperimentState.IDLE, ExperimentState.INSTRUCTIONS -> RunnerPhase.INSTRUCTIONS
            ExperimentState.PRACTICE -> RunnerPhase.PRACTICE
            ExperimentState.READINESS -> RunnerPhase.READINESS
            ExperimentState.READY -> RunnerPhase.READY
            ExperimentState.RUNNING -> RunnerPhase.RUNNING
            ExperimentState.PAUSED -> RunnerPhase.PAUSED
            ExperimentState.COMPLETED -> RunnerPhase.COMPLETED
            ExperimentState.ABORTED -> RunnerPhase.ABORTED
            ExperimentState.FAILED -> RunnerPhase.ERROR
        }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = viewModelScope.launch {
            while (isActive) {
                val active = session ?: break
                repository.updateHeartbeat(active.sessionId, System.currentTimeMillis())
                delay(5_000)
            }
        }
    }

    private fun fail(code: String) {
        _state.value = RunnerUiState(phase = RunnerPhase.ERROR, error = code)
    }

    override fun onCleared() {
        heartbeatJob?.cancel()
        super.onCleared()
    }
}
