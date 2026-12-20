package com.observer

import android.content.Context
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.observer.core.model.ObserverResult
import com.observer.core.model.ResponseValidity
import com.observer.core.model.SessionId
import com.observer.core.model.SessionStatus
import com.observer.core.model.TrialBlock
import com.observer.experiments.changedetection.ChangeDetectionAnalysis
import com.observer.experiments.changedetection.ChangeDetectionProtocol
import com.observer.experiments.changedetection.ChangeDetectionTrialGenerator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end UI flows on the real app. Every test starts from a clean install state, so the
 * onboarding screen appears first. The tests read the same Persian labels the user sees.
 */
@RunWith(AndroidJUnit4::class)
class UiFlowTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearState() {
        context.getSharedPreferences("observer_language", Context.MODE_PRIVATE).edit().clear().commit()
        val graph = (context.applicationContext as ObserverApplication).graph
        kotlinx.coroutines.runBlocking {
            graph.preferences.clearConsent()
            graph.repository.deleteAllSessions()
        }
    }

    private fun launch(): ActivityScenario<MainActivity> =
        ActivityScenario.launch(MainActivity::class.java)

    private fun acceptConsent() {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(isToggleable()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(isToggleable()).performClick()
        composeRule.onNodeWithText("شروع").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("ادراک").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openDomain(title: String) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(title).performClick()
    }

    private fun startSession() {
        openDomain("ادراک")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("آزمون استروپ").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("آزمون استروپ").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("شروع تمرین").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("شروع تمرین").performClick()
    }

    private fun waitForStimulus(index: Int) {
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithTag("stimulus_$index").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun answerTrial(index: Int) {
        waitForStimulus(index)
        composeRule.onNodeWithTag("answer_RED").performClick()
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithTag("stimulus_$index").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun consentToHomeToExperiment() {
        launch().use {
            acceptConsent()
            composeRule.onNodeWithText("حوزه‌های شناختی").assertIsDisplayed()
            openDomain("ادراک")
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمون استروپ").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("آزمون استروپ").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("شروع تمرین").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("راهنمای آزمون").assertIsDisplayed()
        }
    }

    @Test
    fun homeShowsDomainsAndOnlyDomainExperiments() {
        launch().use {
            acceptConsent()
            composeRule.onNodeWithText("حوزه‌های شناختی").assertIsDisplayed()
            composeRule.onAllNodesWithText("آزمون استروپ").assertCountEquals(0)
            openDomain("ادراک")
            composeRule.onNodeWithText("آزمون استروپ").assertIsDisplayed()
            composeRule.onNodeWithText("آزمون تشخیص سیگنال").assertIsDisplayed()
            composeRule.onAllNodesWithText("آزمون تشخیص تغییر حافظه بینایی").assertCountEquals(0)
            composeRule.onNodeWithText("بازگشت").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("حوزه‌های شناختی").fetchSemanticsNodes().isNotEmpty()
            }
            openDomain("حافظه")
            composeRule.onNodeWithText("آزمون تشخیص تغییر حافظه بینایی").assertIsDisplayed()
            composeRule.onAllNodesWithText("آزمون استروپ").assertCountEquals(0)
        }
    }

    @Test
    fun practiceToReadinessAndPauseResume() {
        launch().use {
            acceptConsent()
            startSession()
            // 12 practice trials and 8 readiness trials must finish before the countdown.
            for (index in 0 until 20) answerTrial(index)
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("stimulus_20").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("pause_button").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمایش متوقف شد").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("ادامه").performClick()
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("stimulus_20").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("answer_RED").assertIsDisplayed()
        }
    }

    @Test
    fun sessionRecoveryAfterActivityDeath() {
        val scenario = launch()
        try {
            acceptConsent()
            startSession()
            answerTrial(0)
            answerTrial(1)
            answerTrial(2)
        } finally {
            scenario.close()
        }
        launch().use {
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("ادامه جلسه").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("ادامه جلسه").performClick()
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("stimulus_3").fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    private fun pressSystemBack(scenario: ActivityScenario<MainActivity>) {
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun instructionsBackCancelKeepsInstructions() {
        launch().use { scenario ->
            acceptConsent()
            openDomain("ادراک")
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمون استروپ").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("آزمون استروپ").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("راهنمای آزمون").fetchSemanticsNodes().isNotEmpty()
            }

            pressSystemBack(scenario)
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("جلسه پایان یابد؟").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("بازگشت").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText("راهنمای آزمون").assertIsDisplayed()
            composeRule.onAllNodesWithText("جلسه پایان یابد؟").assertCountEquals(0)
        }
    }

    @Test
    fun instructionsBackConfirmReturnsToDomain() {
        launch().use { scenario ->
            acceptConsent()
            openDomain("ادراک")
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمون استروپ").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("آزمون استروپ").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("راهنمای آزمون").fetchSemanticsNodes().isNotEmpty()
            }

            pressSystemBack(scenario)
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("جلسه پایان یابد؟").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("پایان دادن").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمون‌ها").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("آزمون استروپ").assertIsDisplayed()

            val graph = (context.applicationContext as ObserverApplication).graph
            val sessions = runBlocking {
                (graph.repository.getSessions() as ObserverResult.Success).value
            }
            assertEquals(1, sessions.size)
            assertEquals(SessionStatus.ABORTED, sessions.single().status)
        }
    }

    @Test
    fun practiceBackAbortReturnsToDomain() {
        launch().use { scenario ->
            acceptConsent()
            startSession()
            waitForStimulus(0)

            pressSystemBack(scenario)
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("جلسه پایان یابد؟").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("پایان دادن").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمون‌ها").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("آزمون استروپ").assertIsDisplayed()

            val graph = (context.applicationContext as ObserverApplication).graph
            val sessions = runBlocking {
                (graph.repository.getSessions() as ObserverResult.Success).value
            }
            assertEquals(1, sessions.size)
            assertEquals(SessionStatus.ABORTED, sessions.single().status)
        }
    }

    @Test
    fun resumedSessionBackAbortReturnsHome() {
        val first = launch()
        try {
            acceptConsent()
            startSession()
            answerTrial(0)
        } finally {
            first.close()
        }
        launch().use { scenario ->
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("ادامه جلسه").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("ادامه جلسه").performClick()
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("stimulus_1").fetchSemanticsNodes().isNotEmpty()
            }

            pressSystemBack(scenario)
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("جلسه پایان یابد؟").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("پایان دادن").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("حوزه‌های شناختی").fetchSemanticsNodes().isNotEmpty()
            }

            val graph = (context.applicationContext as ObserverApplication).graph
            val sessions = runBlocking {
                (graph.repository.getSessions() as ObserverResult.Success).value
            }
            assertEquals(1, sessions.size)
            assertEquals(SessionStatus.ABORTED, sessions.single().status)
        }
    }

    @Test
    fun visualSearchRunsThroughTheSameEngine() {
        launch().use {
            acceptConsent()
            openDomain("ادراک")
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمون جستجوی دیداری").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("آزمون جستجوی دیداری").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("راهنمای جستجوی دیداری").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("شروع تمرین").performClick()
            // 8 practice + 4 readiness trials, then the countdown and the main block.
            for (index in 0 until 12) {
                waitForStimulus(index)
                composeRule.onNodeWithTag("answer_PRESENT").performClick()
                composeRule.waitUntil(20_000) {
                    composeRule.onAllNodesWithTag("stimulus_$index").fetchSemanticsNodes().isEmpty()
                }
            }
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("stimulus_12").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("pause_button").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمایش متوقف شد").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("ادامه").performClick()
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("stimulus_12").fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    @Test
    fun signalDetectionRunsThroughTheSameEngine() {
        launch().use {
            acceptConsent()
            openDomain("ادراک")
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمون تشخیص سیگنال").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("آزمون تشخیص سیگنال").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("راهنمای تشخیص سیگنال").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("شروع تمرین").performClick()
            for (index in 0 until 20) {
                waitForStimulus(index)
                composeRule.onNodeWithTag("answer_PRESENT").performClick()
                composeRule.waitUntil(20_000) {
                    composeRule.onAllNodesWithTag("stimulus_$index").fetchSemanticsNodes().isEmpty()
                }
            }
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("stimulus_20").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("pause_button").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمایش متوقف شد").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("ادامه").performClick()
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("stimulus_20").fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    @Test
    fun completionToResults() {
        launch().use {
            acceptConsent()
            startSession()
            for (index in 0 until 140) answerTrial(index)
            composeRule.waitUntil(30_000) {
                composeRule.onAllNodesWithText("نتیجه جلسه").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("نتیجه جلسه").assertIsDisplayed()
        }
    }

    private fun waitForChangeTestPhase() {
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithText("تغییر کرده / بدون تغییر").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun answerChangeDetection(index: Int, answer: String, paceMs: Long = 350) {
        waitForStimulus(index)
        // The answer surfaces only accept a response once the test array is on screen.
        waitForChangeTestPhase()
        // Pace the tap so the reaction time lands inside the configured 200-4000 ms window.
        SystemClock.sleep(paceMs)
        tapWithProductionClock(if (answer == "CHANGED") "answer_CHANGED" else "answer_UNCHANGED")
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithTag("stimulus_$index").fetchSemanticsNodes().isEmpty()
        }
    }

    /**
     * Phase 5 + 6: one complete P04 session through the real UI, then the real export
     * service. The test asserts the exported files exist and carry the session identity;
     * the byte-level comparison against the database is done outside the device.
     */
    @Test
    fun changeDetectionEndToEndWithExport() {
        launch().use {
            acceptConsent()
            openDomain("حافظه")
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمون تشخیص تغییر حافظه بینایی").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("آزمون تشخیص تغییر حافظه بینایی").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("راهنمای تشخیص تغییر").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("شروع تمرین").performClick()

            // Replay the seeded generator to know each trial's correct answer. The seed is
            // stored with the session row that was just created.
            val graph = (context.applicationContext as ObserverApplication).graph
            val started = runBlocking {
                (graph.repository.getSessions() as ObserverResult.Success).value.single()
            }
            val trials = ChangeDetectionTrialGenerator()
                .generate(ChangeDetectionProtocol.protocol, started.randomSeed)
            val answers = trials.associate { it.index to it.correctAnswer }
            // One deliberate error on a main CHANGE trial: the session then contains an
            // incorrect-but-valid response, which must be scored as a miss.
            val wrongIndex = trials.first {
                it.block == TrialBlock.MAIN &&
                    it.condition == ChangeDetectionProtocol.CONDITION_CHANGE
            }.index

            // 12 practice + 8 readiness trials, answered from the generated answer key.
            for (index in 0 until 20) {
                answerChangeDetection(index, answers.getValue(index))
            }

            // Countdown, then the first main trial: pause and resume it.
            waitForStimulus(20)
            composeRule.onNodeWithTag("pause_button").performClick()
            composeRule.waitUntil(30_000) {
                composeRule.onAllNodesWithText("آزمایش متوقف شد").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("ادامه").performClick()
            waitForStimulus(20)

            // Remaining 120 main trials, with exactly one wrong answer.
            for (index in 20 until 140) {
                val answer = if (index == wrongIndex) {
                    if (answers.getValue(index) == "CHANGED") "UNCHANGED" else "CHANGED"
                } else {
                    answers.getValue(index)
                }
                answerChangeDetection(index, answer)
            }

            composeRule.waitUntil(40_000) {
                composeRule.onAllNodesWithText("نتیجه جلسه").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("نتیجه جلسه").assertIsDisplayed()

            val session = runBlocking {
                (graph.repository.getSessions() as ObserverResult.Success).value.single()
            }
            assertEquals("P04", session.experimentId.value)
            assertEquals(120, session.totalMainTrials)
            assertEquals(SessionStatus.COMPLETED, session.status)

            // --- on-device reaction times and scoring -------------------------
            val stored = runBlocking {
                (graph.repository.getResponses(session.sessionId) as ObserverResult.Success).value
            }
            assertEquals(140, stored.size)
            val notValid = stored.filter { it.validity != ResponseValidity.VALID }
            assertTrue("invalid responses: ${notValid.map { it.trialIndex }}", notValid.isEmpty())
            val rts = stored.mapNotNull { it.reactionTimeMs }
            assertEquals("every response needs a reaction time", 140, rts.size)
            assertTrue(
                "RT outside window: ${rts.filter { it !in 200.0..4_000.0 }}",
                rts.all { it in 200.0..4_000.0 },
            )
            assertEquals("exactly one deliberate error", 1, stored.count { !it.isCorrect })

            val metrics = ChangeDetectionAnalysis.analyze(stored, ChangeDetectionProtocol.protocol)
            println(
                "P04 METRICS accuracy=${metrics.accuracy} hitRate=${metrics.hitRate} " +
                    "faRate=${metrics.falseAlarmRate} dPrime=${metrics.dPrime} " +
                    "c=${metrics.criterion} k=${metrics.kOverall} hits=${metrics.hits} " +
                    "misses=${metrics.misses} fa=${metrics.falseAlarms} " +
                    "exclusions=${metrics.exclusions} insufficient=${metrics.insufficientData}",
            )
            assertEquals(60, metrics.validChangeCount)
            assertEquals(60, metrics.validNoChangeCount)
            assertNotNull("hit rate", metrics.hitRate)
            assertNotNull("false-alarm rate", metrics.falseAlarmRate)
            assertNotNull("d-prime", metrics.dPrime)
            assertNotNull("criterion c", metrics.criterion)
            assertNotNull("Cowan's K", metrics.kOverall)
            assertTrue("accuracy=${metrics.accuracy}", metrics.accuracy!! > 0.95)
            assertTrue("hitRate=${metrics.hitRate}", metrics.hitRate!! > 0.9)
            assertEquals(0.0, metrics.falseAlarmRate!!, 1e-9)
            assertEquals(1, metrics.exclusions.incorrect)
            assertEquals(0, metrics.exclusions.invalid)
            assertEquals(0, metrics.exclusions.missingPayload)
            assertEquals(0, metrics.exclusions.inconsistentPayload)
            assertEquals(0, metrics.exclusions.tooFast)
            assertEquals(0, metrics.exclusions.tooSlow)
            assertTrue("a full valid session must not be insufficient", !metrics.insufficientData)

            val csvResult = runBlocking { graph.exportService.exportCsv(session.sessionId) }
            val jsonResult = runBlocking { graph.exportService.exportJson(session.sessionId) }
            assertTrue("CSV export failed", csvResult is ObserverResult.Success)
            assertTrue("JSON export failed", jsonResult is ObserverResult.Success)

            val csv = readExport((csvResult as ObserverResult.Success).value)
            val json = readExport((jsonResult as ObserverResult.Success).value)

            // UTF-8 BOM, header and one row per stored response.
            assertTrue("CSV BOM", csv.startsWith("\uFEFF"))
            val lines = csv.removePrefix("\uFEFF").trimEnd().split("\n")
            assertEquals(1 + 140, lines.size)
            assertTrue(lines.first().contains("protocol_version"))
            assertTrue(lines.first().contains("protocol_hash"))
            assertTrue(lines.first().contains("stimulus_payload"))
            val rows = lines.drop(1)
            // session_id, protocol_version, protocol_hash, trial_index, …
            assertEquals((0 until 140).map { it.toString() }, rows.map { it.split(",")[3] })
            assertTrue("payload format", rows.all { it.contains("v2|size=") })

            val root = org.json.JSONObject(json)
            assertEquals("P04", root.getString("experiment_id"))
            assertEquals(session.protocolHash.value, root.getString("protocol_hash"))
            assertEquals(session.scoringVersion.value, root.getString("scoring_version"))
            assertEquals(120, root.getInt("total_main_trials"))
            val responses = root.getJSONArray("responses")
            assertEquals(140, responses.length())
            assertEquals(0, responses.getJSONObject(0).getInt("trial_index"))
            assertEquals(139, responses.getJSONObject(139).getInt("trial_index"))
            for (i in 0 until responses.length()) {
                assertTrue(
                    "response $i payload",
                    responses.getJSONObject(i).getString("stimulus_payload").startsWith("v2|size="),
                )
            }
        }
    }

    @Test
    fun backgroundForegroundKeepsTheSessionRunning() {
        val scenario = launch()
        try {
            acceptConsent()
            startSession()
            answerTrial(0)
            answerTrial(1)
            // Stop and resume the activity: the session and its ViewModel must survive.
            scenario.moveToState(Lifecycle.State.CREATED)
            scenario.moveToState(Lifecycle.State.RESUMED)
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("stimulus_2").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("answer_RED").assertIsDisplayed()
        } finally {
            scenario.close()
        }
    }

    private fun readExport(uri: String): String =
        context.contentResolver.openInputStream(android.net.Uri.parse(uri))!!.use {
            it.readBytes().toString(Charsets.UTF_8)
        }

    /**
     * Sends a real touch whose eventTime is [SystemClock.uptimeMillis] — the base of the
     * production clock. Compose's `performClick` injects events on the test clock, which
     * would make every reaction time negative.
     */
    private fun tapWithProductionClock(tag: String) {
        val center = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow.center
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, center.x, center.y, 0)
        val up = MotionEvent.obtain(downTime, downTime + 16, MotionEvent.ACTION_UP, center.x, center.y, 0)
        down.source = InputDevice.SOURCE_TOUCHSCREEN
        up.source = InputDevice.SOURCE_TOUCHSCREEN
        instrumentation.sendPointerSync(down)
        instrumentation.sendPointerSync(up)
        down.recycle()
        up.recycle()
        composeRule.waitForIdle()
    }

    /** Fast probe: one P04 trial answered with a real timestamp must be VALID. */
    @Test
    fun p04RealClockProbe() {
        launch().use {
            acceptConsent()
            openDomain("حافظه")
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("آزمون تشخیص تغییر حافظه بینایی").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("آزمون تشخیص تغییر حافظه بینایی").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("راهنمای تشخیص تغییر").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("شروع تمرین").performClick()
            waitForStimulus(0)
            waitForChangeTestPhase()
            tapWithProductionClock("answer_CHANGED")
            composeRule.waitUntil(20_000) {
                composeRule.onAllNodesWithTag("stimulus_0").fetchSemanticsNodes().isEmpty()
            }
            val graph = (context.applicationContext as ObserverApplication).graph
            val session = runBlocking {
                (graph.repository.getSessions() as ObserverResult.Success).value.single()
            }
            val responses = runBlocking {
                (graph.repository.getResponses(session.sessionId) as ObserverResult.Success).value
            }
            val first = responses.first { it.trialIndex == 0 }
            println(
                "PROBE trial0 validity=${first.validity} rtMs=${first.reactionTimeMs} " +
                    "presented=${first.presentedAtNanos} responded=${first.respondedAtNanos}",
            )
            assertEquals(ResponseValidity.VALID, first.validity)
            assertNotNull(first.reactionTimeMs)
            assertTrue("rt=${first.reactionTimeMs}", first.reactionTimeMs!! in 0.0..4_000.0)
        }
    }
}
