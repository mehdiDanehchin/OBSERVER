package com.observer.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Upgrades a v1 database to v2. The test fails if the schema or the migration no longer
 * match, and checks that old sessions survive with an empty stimulus payload.
 */
@RunWith(AndroidJUnit4::class)
class ObserverMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ObserverDatabase::class.java,
    )

    @Test
    fun v1ToV2KeepsSessionsAndAddsPayload() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL(
                """
                INSERT INTO experiment_sessions VALUES (
                    'old-session', 'participant', 'P01', '1.0.0', 'hash', '1.0.0', '0.1.1',
                    42, 1000, NULL, 'COMPLETED', 120, 0, '60.0', 'Google', 'emulator', 36, 60.0,
                    'fa-IR', 1.0, 1080, 2400, 1000, NULL
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO trial_responses (
                    sessionId, trialIndex, block, condition, stimulusWord, stimulusInk,
                    correctAnswer, userAnswer, isCorrect, reactionTimeMs, presentedAtNanos,
                    respondedAtNanos, droppedFrames, validity, invalidityReason
                ) VALUES (
                    'old-session', 0, 'MAIN', 'CONGRUENT', 'قرمز', 'RED', 'RED', 'RED', 1,
                    450.0, 100, 450000100, 0, 'VALID', NULL
                )
                """.trimIndent(),
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB,
            2,
            true,
            ObserverDatabase.MIGRATION_1_2,
        )
        db.query("SELECT count(*) FROM experiment_sessions").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }
        db.query("SELECT stimulusPayload FROM trial_responses").use { cursor ->
            cursor.moveToFirst()
            assertEquals("", cursor.getString(0))
        }
        db.close()
    }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}
