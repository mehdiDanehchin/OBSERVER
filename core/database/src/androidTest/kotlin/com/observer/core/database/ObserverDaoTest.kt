package com.observer.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ObserverDaoTest {

    private lateinit var database: ObserverDatabase
    private lateinit var dao: ObserverDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ObserverDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.observerDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun session(id: String = "s1") = SessionEntity(
        sessionId = id,
        participantId = "p1",
        experimentId = "P01",
        protocolVersion = "1.0.0",
        protocolHash = "hash",
        scoringVersion = "1.0.0",
        applicationVersion = "0.1.0",
        randomSeed = 1L,
        startedAtEpochMillis = 1L,
        completedAtEpochMillis = null,
        status = "RUNNING",
        totalMainTrials = 120,
        resumeCount = 0,
        timingQuality = "standard",
        manufacturer = "m",
        model = "m",
        androidApi = 34,
        refreshRateHz = 60f,
        locale = "fa-IR",
        fontScale = 1f,
        screenWidthPx = 1080,
        screenHeightPx = 2400,
        lastHeartbeatAtEpochMillis = 1L,
        abortReason = null,
    )

    private fun response(index: Int) = TrialResponseEntity(
        sessionId = "s1",
        trialIndex = index,
        block = "MAIN",
        condition = "CONGRUENT",
        stimulusWord = "قرمز",
        stimulusInk = "RED",
        correctAnswer = "RED",
        userAnswer = "RED",
        isCorrect = true,
        reactionTimeMs = 500.0,
        presentedAtNanos = 1L,
        respondedAtNanos = 2L,
        droppedFrames = 0,
        validity = "VALID",
        invalidityReason = null,
    )

    @Test
    fun duplicateTrialIndexIsRejected() = runBlocking {
        dao.insertSession(session())
        dao.insertResponse(response(1))
        var failed = false
        try {
            dao.insertResponse(response(1))
        } catch (expected: Exception) {
            failed = true
        }
        assertEquals(true, failed)
        assertEquals(1, dao.getResponses("s1").size)
    }

    @Test
    fun appendResponseAlsoUpdatesHeartbeatInOneTransaction() = runBlocking {
        dao.insertSession(session())
        dao.appendResponseAndHeartbeat(response(0), heartbeatAt = 123_456L)
        assertEquals(123_456L, dao.getSession("s1")!!.lastHeartbeatAtEpochMillis)
        assertEquals(1, dao.getResponses("s1").size)
    }

    @Test
    fun deletingSessionCascadesToResponses() = runBlocking {
        dao.insertSession(session())
        dao.appendResponseAndHeartbeat(response(0), heartbeatAt = 1L)
        dao.deleteSession("s1")
        assertEquals(0, dao.getResponses("s1").size)
        assertEquals(null, dao.getSession("s1"))
    }

    @Test
    fun runningSessionBecomesInterruptedWhenHeartbeatIsStale() = runBlocking {
        dao.insertSession(session())
        val changed = dao.markInterrupted(2L)
        assertEquals(1, changed)
        assertEquals("INTERRUPTED", dao.getSession("s1")!!.status)
    }

    @Test
    fun sessionWithoutProtocolHashIsStillStoredButVisible() = runBlocking {
        dao.insertSession(session("s2"))
        assertNotNull(dao.getSession("s2"))
    }
}
