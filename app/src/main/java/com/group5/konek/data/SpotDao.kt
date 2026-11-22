package com.group5.konek.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.group5.konek.domain.SavedSpotEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for saved campus and boarding-house connection spots.
 */
@Dao
interface SpotDao {

    @Query("SELECT * FROM saved_spots ORDER BY epochMs DESC")
    fun observeAllSpots(): Flow<List<SavedSpotEntity>>

    @Query("SELECT * FROM saved_spots ORDER BY epochMs DESC")
    suspend fun getAllSpots(): List<SavedSpotEntity>

    @Query(
        "SELECT * FROM saved_spots " +
            "WHERE buildingName = :buildingName COLLATE NOCASE " +
            "AND spotName = :spotName COLLATE NOCASE " +
            "AND networkType = :networkType COLLATE NOCASE " +
            "LIMIT 1"
    )
    suspend fun findMatchingSpot(
        buildingName: String,
        spotName: String,
        networkType: String
    ): SavedSpotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSpot(spot: SavedSpotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(spots: List<SavedSpotEntity>)

    @Query("DELETE FROM saved_spots WHERE id = :spotId")
    suspend fun deleteSpot(spotId: Long)

    @Query("DELETE FROM saved_spots")
    suspend fun deleteAllSpots()

    @Query("SELECT COUNT(*) FROM saved_spots")
    suspend fun countSpots(): Int
}
