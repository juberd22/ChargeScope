package com.chargescope.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ChargingSessionEntity::class],
    version = 1,
    exportSchema = true
)
abstract class ChargeScopeDatabase : RoomDatabase() {
    abstract fun chargingSessionDao(): ChargingSessionDao

    companion object {
        private const val DB_NAME = "chargescope.db"

        fun create(context: Context): ChargeScopeDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                ChargeScopeDatabase::class.java,
                DB_NAME
            ).build()
        }
    }
}
