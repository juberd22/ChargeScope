package com.chargescope.app.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChargingSessionDao {
    @Query("SELECT * FROM charging_sessions WHERE isComplete = 1 ORDER BY startTimestampMs DESC")
    fun observeCompletedSessions(): Flow<List<ChargingSessionEntity>>

    @Query("SELECT * FROM charging_sessions WHERE isComplete = 0 ORDER BY startTimestampMs DESC LIMIT 1")
    suspend fun getLatestActiveSession(): ChargingSessionEntity?

    @Query("SELECT * FROM charging_sessions WHERE isComplete = 0 ORDER BY startTimestampMs DESC")
    suspend fun getAllActiveSessions(): List<ChargingSessionEntity>

    @Query("SELECT * FROM charging_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Long): ChargingSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ChargingSessionEntity): Long

    @Update
    suspend fun update(entity: ChargingSessionEntity)

    @Query("DELETE FROM charging_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM charging_sessions WHERE isComplete = 1")
    suspend fun deleteAllCompleted()

    @Query("DELETE FROM charging_sessions")
    suspend fun deleteAll()
}
