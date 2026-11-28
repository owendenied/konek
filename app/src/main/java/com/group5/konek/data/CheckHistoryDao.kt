package com.group5.konek.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.group5.konek.domain.CheckRecordEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for the on-device check history (table `check_history`).
 */
@Dao
interface CheckHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: CheckRecordEntity): Long

    @Query("SELECT * FROM check_history ORDER BY epochMs DESC, id DESC")
    fun observeAll(): Flow<List<CheckRecordEntity>>

    @Query("SELECT * FROM check_history ORDER BY epochMs DESC, id DESC")
    suspend fun getAll(): List<CheckRecordEntity>

    @Query("SELECT * FROM check_history WHERE trialRunId = :trialRunId ORDER BY epochMs ASC, id ASC")
    suspend fun getByTrialRun(trialRunId: Long): List<CheckRecordEntity>

    @Query("DELETE FROM check_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM check_history")
    suspend fun clear()
}
