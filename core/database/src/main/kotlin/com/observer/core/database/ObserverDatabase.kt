package com.observer.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SessionEntity::class,
        TrialResponseEntity::class,
        SessionEventEntity::class,
        ConsentEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class ObserverDatabase : RoomDatabase() {
    abstract fun observerDao(): ObserverDao

    companion object {
        private const val NAME = "observer.db"

        fun build(context: Context): ObserverDatabase =
            Room.databaseBuilder(context, ObserverDatabase::class.java, NAME)
                .build()
    }
}
