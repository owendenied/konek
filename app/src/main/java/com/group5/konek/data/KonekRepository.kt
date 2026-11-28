package com.group5.konek.data

import android.content.Context
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.CheckEvaluation
import com.group5.konek.domain.CheckRecordEntity
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.RoomNetworkAdvice
import com.group5.konek.domain.SavedSpotEntity
import com.group5.konek.domain.SwitchLogEntity
import com.group5.konek.domain.startOfTodayEpochMs
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth coordinating Room persistence, per-activity spot ranking,
 * building tab counts, and dynamic Wi-Fi vs Mobile data room advice.
 */
class KonekRepository(
    private val spotDao: SpotDao,
    private val switchLogDao: SwitchLogDao,
    private val checkHistoryDao: CheckHistoryDao
) {

    val spots: Flow<List<SavedSpotEntity>> = spotDao.observeAllSpots()
    val switchLogs: Flow<List<SwitchLogEntity>> = switchLogDao.observeAllLogs()
    val todaySwitchCount: Flow<Int> = switchLogDao.observeCountSince(startOfTodayEpochMs())

    /** Every recorded check, newest first. */
    val checkHistory: Flow<List<CheckRecordEntity>> = checkHistoryDao.observeAll()

    /**
     * Inserts or updates a spot measurement keyed by (buildingName, spotName, networkType),
     * preserving separate Wi-Fi and Mobile data rows for the same room so advice can compare them.
     */
    suspend fun saveSpot(spot: SavedSpotEntity): Long {
        val normalizedSpot = spot.copy(
            buildingName = spot.buildingName.trim(),
            spotName = spot.spotName.trim(),
            networkType = spot.networkType.trim()
        )
        val existing = spotDao.findMatchingSpot(
            buildingName = normalizedSpot.buildingName,
            spotName = normalizedSpot.spotName,
            networkType = normalizedSpot.networkType
        )
        val entityToSave = if (existing != null) {
            normalizedSpot.copy(id = existing.id)
        } else {
            normalizedSpot
        }
        return spotDao.upsertSpot(entityToSave)
    }

    /**
     * Converts a live [CheckEvaluation] into a [SavedSpotEntity] and persists it under [buildingName].
     */
    suspend fun saveEvaluationAsSpot(
        evaluation: CheckEvaluation,
        buildingName: String,
        spotName: String,
        epochMs: Long = System.currentTimeMillis()
    ): Long {
        val networkLabel = when {
            evaluation.networkSnapshot.isWifiInUse -> "Wi-Fi"
            evaluation.networkSnapshot.isMobileInUse -> "Mobile data"
            else -> evaluation.networkSnapshot.transport
        }
        val spot = SavedSpotEntity(
            buildingName = buildingName,
            spotName = spotName,
            score = evaluation.overallScore,
            networkType = networkLabel,
            timestampLabel = evaluation.timestampLabel,
            epochMs = epochMs,
            latencyMs = evaluation.metrics.latencyMs,
            jitterMs = evaluation.metrics.jitterMs,
            failedCount = evaluation.metrics.failedCount,
            gradeMessaging = evaluation.activityGrades[ActivityType.MESSAGING] ?: ConnectionGrade.POOR,
            gradeQuiz = evaluation.activityGrades[ActivityType.ONLINE_QUIZ] ?: ConnectionGrade.POOR,
            gradeVideo = evaluation.activityGrades[ActivityType.VIDEO_CALL] ?: ConnectionGrade.POOR,
            gradeGames = evaluation.activityGrades[ActivityType.MOBILE_GAMES] ?: ConnectionGrade.POOR,
            gradeSubmit = evaluation.activityGrades[ActivityType.SUBMIT_FILE] ?: ConnectionGrade.POOR
        )
        return saveSpot(spot)
    }

    suspend fun deleteSpot(spotId: Long) {
        spotDao.deleteSpot(spotId)
    }

    suspend fun clearAllSpots() {
        spotDao.deleteAllSpots()
    }

    suspend fun recordSwitch(log: SwitchLogEntity): Long {
        return switchLogDao.insertLog(log)
    }

    suspend fun clearAllSwitchLogs() {
        switchLogDao.deleteAllLogs()
    }

    suspend fun recordCheck(record: CheckRecordEntity): Long = checkHistoryDao.insert(record)

    /** One-shot read of the full history, newest first (e.g. for CSV export). */
    suspend fun getCheckHistory(): List<CheckRecordEntity> = checkHistoryDao.getAll()

    /** Every check recorded by one trial run, oldest first. */
    suspend fun getTrialRunRecords(trialRunId: Long): List<CheckRecordEntity> =
        checkHistoryDao.getByTrialRun(trialRunId)

    suspend fun deleteCheckRecord(id: Long) {
        checkHistoryDao.deleteById(id)
    }

    suspend fun clearCheckHistory() {
        checkHistoryDao.clear()
    }

    fun buildingNamesAndCounts(spots: List<SavedSpotEntity>): List<Pair<String, Int>> =
        Companion.buildingNamesAndCounts(spots)

    fun rankSpotsForBuilding(
        spots: List<SavedSpotEntity>,
        buildingName: String,
        activity: ActivityType
    ): List<SavedSpotEntity> = Companion.rankSpotsForBuilding(spots, buildingName, activity)

    fun computeRoomAdvice(
        spots: List<SavedSpotEntity>,
        buildingName: String,
        activity: ActivityType
    ): List<RoomNetworkAdvice> = Companion.computeRoomAdvice(spots, buildingName, activity)

    companion object {
        fun create(context: Context): KonekRepository {
            val db = KonekDatabase.getInstance(context)
            return KonekRepository(db.spotDao(), db.switchLogDao(), db.checkHistoryDao())
        }

        /**
         * Returns ordered (buildingName, uniqueSpotCount) pairs for the My Spots filter tabs.
         */
        fun buildingNamesAndCounts(spots: List<SavedSpotEntity>): List<Pair<String, Int>> {
            if (spots.isEmpty()) return emptyList()
            val grouped = linkedMapOf<String, MutableList<SavedSpotEntity>>()
            spots.forEach { spot ->
                val key = spot.buildingName.trim()
                grouped.getOrPut(key) { mutableListOf() }.add(spot)
            }
            return grouped.entries
                .map { (building, entries) ->
                    val uniqueSpotCount = entries
                        .map { it.spotName.trim().lowercase() }
                        .distinct()
                        .size
                    val latestEpoch = entries.maxOf { it.epochMs }
                    Triple(building, uniqueSpotCount, latestEpoch)
                }
                .sortedByDescending { it.third }
                .map { (building, count, _) -> building to count }
        }

        /**
         * Ranks distinct spots in [buildingName] for [activity] using grade priority first
         * (Good > Fair > Poor), then overall score descending, then latency ascending.
         */
        fun rankSpotsForBuilding(
            spots: List<SavedSpotEntity>,
            buildingName: String,
            activity: ActivityType
        ): List<SavedSpotEntity> {
            val buildingSpots = spots.filter {
                it.buildingName.trim().equals(buildingName.trim(), ignoreCase = true)
            }
            if (buildingSpots.isEmpty()) return emptyList()

            // Keep the latest record per (spotName, networkType), then pick the best transport per spot.
            val latestPerTransport = buildingSpots
                .groupBy {
                    it.spotName.trim().lowercase() to it.networkType.trim().lowercase()
                }
                .values
                .mapNotNull { group -> group.maxByOrNull { it.epochMs } }

            val bestPerSpot = latestPerTransport
                .groupBy { it.spotName.trim().lowercase() }
                .values
                .mapNotNull { variants ->
                    variants.maxWithOrNull(
                        compareBy<SavedSpotEntity>(
                            { it.gradeFor(activity).rankWeight },
                            { it.score },
                            { -it.latencyMs },
                            { it.epochMs }
                        )
                    )
                }

            return bestPerSpot.sortedWith(
                compareByDescending<SavedSpotEntity> { it.gradeFor(activity).rankWeight }
                    .thenByDescending { it.score }
                    .thenBy { it.latencyMs }
                    .thenBy { it.spotName.lowercase() }
            )
        }

        /**
         * Dynamically builds Wi-Fi vs Mobile data advice cards for every spot in [buildingName]
         * that has measurements on both transports.
         */
        fun computeRoomAdvice(
            spots: List<SavedSpotEntity>,
            buildingName: String,
            activity: ActivityType
        ): List<RoomNetworkAdvice> {
            val buildingSpots = spots.filter {
                it.buildingName.trim().equals(buildingName.trim(), ignoreCase = true)
            }
            if (buildingSpots.isEmpty()) return emptyList()

            return buildingSpots
                .groupBy { it.spotName.trim().lowercase() }
                .values
                .mapNotNull { entries ->
                    val latestWifi = entries
                        .filter { it.networkType.contains("Wi-Fi", ignoreCase = true) }
                        .maxByOrNull { it.epochMs }
                    val latestMobile = entries
                        .filter { it.networkType.contains("Mobile", ignoreCase = true) }
                        .maxByOrNull { it.epochMs }

                    if (latestWifi == null || latestMobile == null) {
                        return@mapNotNull null
                    }

                    val wifiGrade = latestWifi.gradeFor(activity)
                    val mobileGrade = latestMobile.gradeFor(activity)
                    val recommendation = recommendTransport(
                        wifiGrade = wifiGrade,
                        wifiScore = latestWifi.score,
                        mobileGrade = mobileGrade,
                        mobileScore = latestMobile.score
                    )

                    RoomNetworkAdvice(
                        roomName = latestMobile.spotName,
                        wifiGrade = wifiGrade,
                        mobileGrade = mobileGrade,
                        recommendationText = recommendation
                    )
                }
                .sortedBy { it.roomName.lowercase() }
        }

        private fun recommendTransport(
            wifiGrade: ConnectionGrade,
            wifiScore: Int,
            mobileGrade: ConnectionGrade,
            mobileScore: Int
        ): String {
            if (wifiGrade == ConnectionGrade.POOR && mobileGrade == ConnectionGrade.POOR) {
                return when {
                    mobileScore > wifiScore + 5 ->
                        "Mobile data is stronger, though both are weak here."
                    wifiScore > mobileScore + 5 ->
                        "Wi-Fi is stronger, though both are weak here."
                    else -> "Both Wi-Fi and mobile data are weak in this room."
                }
            }

            return when {
                mobileGrade.rankWeight > wifiGrade.rankWeight ->
                    "Use mobile data in this room."
                wifiGrade.rankWeight > mobileGrade.rankWeight ->
                    "Use Wi-Fi in this room."
                mobileScore > wifiScore ->
                    "Use mobile data in this room."
                wifiScore > mobileScore ->
                    "Use Wi-Fi in this room."
                else -> "Both Wi-Fi and mobile data perform similarly here."
            }
        }
    }
}
