package com.observer.feature.runner

import com.observer.core.experiment.TrialGenerator
import com.observer.core.model.CognitiveDomain
import com.observer.core.model.DesignSpec
import com.observer.core.model.DeviceProfile
import com.observer.core.model.ExperimentId
import com.observer.core.model.ExperimentProtocol
import com.observer.core.model.ExperimentSession
import com.observer.core.model.InkColor
import com.observer.core.model.ItemGeometrySpec
import com.observer.core.model.MonoClock
import com.observer.core.model.ObserverResult
import com.observer.core.model.ProtocolHash
import com.observer.core.model.ProtocolVersion
import com.observer.core.model.ScientificDossier
import com.observer.core.model.ScientificSource
import com.observer.core.model.ScoringPolicy
import com.observer.core.model.ScoringVersion
import com.observer.core.model.SessionId
import com.observer.core.model.SessionRepository
import com.observer.core.model.Stimulus
import com.observer.core.model.TrialBlock
import com.observer.core.model.TrialResponse
import com.observer.core.model.TrialSpec
import com.observer.core.timing.FrameTimer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

/**
 * U-08 — the ViewModel is the delivery channel for the B3 geometry value: the exact
 * `ItemGeometrySpec` handed to the constructor must appear in `RunnerUiState` unchanged, and
 * `null` must stay `null` for experiments that declare no custom geometry. The ViewModel never
 * reads a parameter key, parses a value or applies the radius formula.
 */

private class GeometryTestRepository : SessionRepository {
    val aborted = mutableListOf<SessionId>()
    val created = mutableListOf<SessionId>()
    val createdSessions = mutableListOf<ExperimentSession>()

    override suspend fun createSession(session: ExperimentSession): ObserverResult<Unit> {
        created += session.sessionId
        createdSessions += session
        return ObserverResult.Success(Unit)
    }

    override suspend fun appendResponse(response: TrialResponse): ObserverResult<Unit> =
        ObserverResult.Success(Unit)

    override suspend fun completeSession(sessionId: SessionId, completedAtEpochMillis: Long): ObserverResult<Unit> =
        ObserverResult.Success(Unit)

    override suspend fun abortSession(
        sessionId: SessionId,
        reason: String,
        atEpochMillis: Long,
    ): ObserverResult<Unit> {
        aborted += sessionId
        return ObserverResult.Success(Unit)
    }

    override suspend fun updateHeartbeat(sessionId: SessionId, atEpochMillis: Long): ObserverResult<Unit> =
        ObserverResult.Success(Unit)

    override suspend fun markInterruptedOlderThan(cutoffEpochMillis: Long): ObserverResult<Int> =
        ObserverResult.Success(0)

    override suspend fun incrementResumeCount(sessionId: SessionId): ObserverResult<Unit> =
        ObserverResult.Success(Unit)

    override suspend fun getSession(sessionId: SessionId): ObserverResult<ExperimentSession> =
        error("not used by the U-08 create path")

    override suspend fun getResponses(sessionId: SessionId): ObserverResult<List<TrialResponse>> =
        ObserverResult.Success(emptyList())

    override suspend fun getSessions(): ObserverResult<List<ExperimentSession>> =
        ObserverResult.Success(emptyList())

    override suspend fun appendEvent(
        sessionId: SessionId,
        event: String,
        atEpochMillis: Long,
    ): ObserverResult<Unit> = ObserverResult.Success(Unit)

    override suspend fun recordConsent(
        version: String,
        acceptedAtEpochMillis: Long,
    ): ObserverResult<Unit> = ObserverResult.Success(Unit)

    override suspend fun deleteAllSessions(): ObserverResult<Unit> = ObserverResult.Success(Unit)
}

private class FixedTrialGenerator(private val trials: List<TrialSpec>) : TrialGenerator {
    override fun generate(protocol: ExperimentProtocol, seed: Long): List<TrialSpec> = trials
}

/** 1 practice + 1 readiness + 2 main trials, matching the synthetic protocol below. */
private fun geometryTestTrials(): List<TrialSpec> = listOf(
    TrialSpec(0, TrialBlock.PRACTICE, "A", Stimulus("", InkColor.RED), "RED"),
    TrialSpec(1, TrialBlock.READINESS, "A", Stimulus("", InkColor.RED), "RED"),
    TrialSpec(2, TrialBlock.MAIN, "A", Stimulus("", InkColor.RED), "RED"),
    TrialSpec(3, TrialBlock.MAIN, "B", Stimulus("", InkColor.RED), "RED"),
)

private fun geometryTestProtocol(): ExperimentProtocol = ExperimentProtocol(
    schemaVersion = 1,
    experimentId = ExperimentId("TEST"),
    protocolVersion = ProtocolVersion("1.0.0"),
    domain = CognitiveDomain.PERCEPTION,
    titleFa = "آزمون",
    titleEn = "Test",
    language = "fa-IR",
    design = DesignSpec(
        practiceTrialCount = 1,
        readinessTrialCount = 1,
        mainTrialCount = 2,
        conditionCounts = mapOf("A" to 1, "B" to 1),
        maxConsecutiveSameCondition = 3,
    ),
    scoring = ScoringPolicy(ScoringVersion("1.0.0"), 150.0, 3000.0, 1, 100, 0.95),
    dossier = ScientificDossier(
        construct = "c",
        operationalDefinition = "o",
        theoreticalBasis = "t",
        primaryReference = ScientificSource("ref"),
        secondaryReferences = emptyList(),
        knownReliability = "r",
        knownValidity = "v",
        limitations = listOf("l"),
        targetPopulation = "adults",
    ),
    protocolHash = ProtocolHash("hash"),
)

@OptIn(ExperimentalCoroutinesApi::class)
class RunnerViewModelGeometryTest {

    // viewModelScope needs a Main dispatcher. `runCurrent()` executes the init coroutine until
    // the heartbeat's 5 s delay suspends it; `runTest` is deliberately not used because its own
    // cleanup advances the scheduler and would spin that heartbeat loop forever.
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        injectedRepository: GeometryTestRepository = GeometryTestRepository(),
        itemGeometry: ItemGeometrySpec? = null,
    ): RunnerViewModel = RunnerViewModel(
        existingSessionId = null,
        repository = injectedRepository,
        clock = object : MonoClock {
            override fun nowNanos(): Long = 0L
        },
        frameTimer = FrameTimer(),
        participantId = "u-08",
        deviceProfile = DeviceProfile(
            manufacturer = "test",
            model = "jvm",
            androidApi = 34,
            refreshRateHz = 60f,
            locale = "fa-IR",
            fontScale = 1f,
            screenWidthPx = 1080,
            screenHeightPx = 1920,
        ),
        applicationVersion = "test",
        protocol = geometryTestProtocol(),
        generator = FixedTrialGenerator(geometryTestTrials()),
        itemGeometry = itemGeometry,
    )

    @Test
    fun `U-08 runner state carries the geometry spec unchanged`() {
        val spec = ItemGeometrySpec(3.2, 12.0, 24.0)
        val repository = GeometryTestRepository()
        val viewModel = viewModel(injectedRepository = repository, itemGeometry = spec)
        scheduler.runCurrent()

        assertEquals(RunnerPhase.INSTRUCTIONS, viewModel.state.value.phase)
        assertSame("the same instance must reach the state", spec, viewModel.state.value.itemGeometry)
        assertEquals("standard", repository.createdSessions.single().timingQuality)
        assertFalse(viewModel.state.value.stimulusPresented)

        // A normal transition goes through refresh() -> copy(); the spec must survive it.
        viewModel.beginPractice()
        scheduler.runCurrent()
        assertEquals(RunnerPhase.PRACTICE, viewModel.state.value.phase)
        assertSame(spec, viewModel.state.value.itemGeometry)
        assertFalse(viewModel.state.value.stimulusPresented)
    }

    @Test
    fun `U-08 runner state keeps null geometry null`() {
        val viewModel = viewModel(itemGeometry = null)
        scheduler.runCurrent()

        assertEquals(RunnerPhase.INSTRUCTIONS, viewModel.state.value.phase)
        assertNull(viewModel.state.value.itemGeometry)

        viewModel.beginPractice()
        scheduler.runCurrent()
        assertNull(viewModel.state.value.itemGeometry)
    }

    @Test
    fun `abort from instructions aborts the session and exits`() {
        val repository = GeometryTestRepository()
        val viewModel = viewModel(injectedRepository = repository)
        scheduler.runCurrent()
        assertEquals(RunnerPhase.INSTRUCTIONS, viewModel.state.value.phase)
        assertEquals(1, repository.created.size)

        val effects = mutableListOf<RunnerEffect>()
        val job = kotlinx.coroutines.CoroutineScope(dispatcher).launch {
            viewModel.effects.collect { effects += it }
        }
        scheduler.runCurrent()
        viewModel.abort()
        scheduler.runCurrent()

        assertEquals(listOf<RunnerEffect>(RunnerEffect.Exit), effects)
        assertEquals(1, repository.aborted.size)
        assertEquals(viewModel.state.value.sessionId, repository.aborted.single().value)
        job.cancel()
    }

    @Test
    fun `abort during practice aborts the active session and exits`() {
        val repository = GeometryTestRepository()
        val viewModel = viewModel(injectedRepository = repository)
        scheduler.runCurrent()
        viewModel.beginPractice()
        scheduler.runCurrent()
        assertEquals(RunnerPhase.PRACTICE, viewModel.state.value.phase)

        val effects = mutableListOf<RunnerEffect>()
        val job = kotlinx.coroutines.CoroutineScope(dispatcher).launch {
            viewModel.effects.collect { effects += it }
        }
        scheduler.runCurrent()
        viewModel.abort()
        scheduler.runCurrent()

        assertEquals(listOf<RunnerEffect>(RunnerEffect.Exit), effects)
        assertEquals(1, repository.aborted.size)
        assertEquals(viewModel.state.value.sessionId, repository.aborted.single().value)
        job.cancel()
    }
}
