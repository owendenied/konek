package com.group5.konek.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.group5.konek.domain.SwitchLogEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for recorded Wi-Fi <-> Mobile data vertical handoff events.
 */
@Dao
interface SwitchLogDao {

    @Query("SELECT * FROM switch_logs ORDER BY epochMs DESC")
    fun observeAllLogs(): Flow<List<SwitchLogEntity>>

    @Query("SELECT * FROM switch_logs ORDER BY epochMs DESC")
    suspend fun getAllLogs(): List<SwitchLogEntity>

    @Query("SELECT COUNT(*) FROM switch_logs WHERE dayGroup = 'TODAY'")
    fun observeTodayCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM switch_logs WHERE epochMs >= :sinceEpochMs")
    fun observeCountSince(sinceEpochMs: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SwitchLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<SwitchLogEntity>)

    @Query("DELETE FROM switch_logs")
    suspend fun deleteAllLogs()

    @Query("SELECT COUNT(*) FROM switch_logs")
    suspend fun countLogs(): Int
}
