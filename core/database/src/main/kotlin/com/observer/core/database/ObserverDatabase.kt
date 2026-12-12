package com.observer.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SessionEntity::class,
        TrialResponseEntity::class,
        SessionEventEntity::class,
        ConsentEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class ObserverDatabase : RoomDatabase() {
    abstract fun observerDao(): ObserverDao

    companion object {
        private const val NAME = "observer.db"

        /**
         * v2 adds the immutable stimulus payload for visual-search trials. Existing rows
         * get an empty payload; P01 sessions keep every value.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE trial_responses ADD COLUMN stimulusPayload TEXT NOT NULL DEFAULT ''",
                )
            }
        }

        fun build(context: Context): ObserverDatabase =
            Room.databaseBuilder(context, ObserverDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
