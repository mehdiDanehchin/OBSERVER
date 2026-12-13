package com.observer

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
            composeRule.onAllNodesWithText("شروع جلسه جدید").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun startSession() {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("شروع جلسه جدید").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("شروع جلسه جدید").performClick()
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
            composeRule.onNodeWithText("شروع جلسه جدید").assertIsDisplayed()
            composeRule.onNodeWithText("شروع جلسه جدید").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("شروع تمرین").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("راهنمای آزمون").assertIsDisplayed()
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

    @Test
    fun visualSearchRunsThroughTheSameEngine() {
        launch().use {
            acceptConsent()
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
}
