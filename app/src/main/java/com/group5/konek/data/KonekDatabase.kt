package com.group5.konek.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.domain.SavedSpotEntity
import com.group5.konek.domain.ScoringEngine
import com.group5.konek.domain.SwitchLogEntity

/**
 * Room type converters for domain enums stored in SQLite.
 */
class KonekTypeConverters {
    @TypeConverter
    fun fromConnectionGrade(grade: ConnectionGrade): String = grade.name

    @TypeConverter
    fun toConnectionGrade(value: String): ConnectionGrade =
        ConnectionGrade.entries.firstOrNull { it.name == value } ?: ConnectionGrade.POOR
}

/**
 * Local SQLite database storing saved spots and Switch Log entries.
 */
@Database(
    entities = [SavedSpotEntity::class, SwitchLogEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(KonekTypeConverters::class)
abstract class KonekDatabase : RoomDatabase() {

    abstract fun spotDao(): SpotDao
    abstract fun switchLogDao(): SwitchLogDao

    companion object {
        private const val DB_NAME = "konek.db"

        @Volatile
        private var instance: KonekDatabase? = null

        fun getInstance(context: Context): KonekDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KonekDatabase::class.java,
                    DB_NAME
                )
                    .addCallback(PrepopulateCallback())
                    .build()
                    .also { instance = it }
            }
        }
    }

    private class PrepopulateCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            val nowMs = System.currentTimeMillis()
            db.beginTransaction()
            try {
                KonekSeedData.initialSpots(nowMs).forEach { spot ->
                    db.insert("saved_spots", SQLiteDatabase.CONFLICT_REPLACE, spot.toContentValues())
                }
                KonekSeedData.initialSwitchLogs(nowMs).forEach { log ->
                    db.insert("switch_logs", SQLiteDatabase.CONFLICT_REPLACE, log.toContentValues())
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }
}

/**
 * Realistic starter spots and Switch Log samples aligned with the mockup.
 */
object KonekSeedData {

    fun initialSpots(nowMs: Long = System.currentTimeMillis()): List<SavedSpotEntity> = listOf(
        seededSpot(
            buildingName = "Main Building",
            spotName = "Library corner",
            scoreOverride = 86,
            networkType = "Wi-Fi",
            timestampLabel = "today 9:15 AM",
            epochMs = nowMs - 29 * 60_000L,
            latencyMs = 42,
            jitterMs = 8,
            failedCount = 0,
            signalDbm = -52
        ),
        seededSpot(
            buildingName = "Main Building",
            spotName = "3rd floor lobby",
            scoreOverride = 82,
            networkType = "Wi-Fi",
            timestampLabel = "today 9:42 AM",
            epochMs = nowMs - 2 * 60_000L,
            latencyMs = 48,
            jitterMs = 9,
            failedCount = 0,
            signalDbm = -58
        ),
        seededSpot(
            buildingName = "Main Building",
            spotName = "Room 304",
            scoreOverride = 61,
            networkType = "Mobile data",
            timestampLabel = "yesterday 3:10 PM",
            epochMs = nowMs - 18 * 3_600_000L,
            latencyMs = 185,
            jitterMs = 45,
            failedCount = 0,
            signalDbm = -86
        ),
        seededSpot(
            buildingName = "Main Building",
            spotName = "Room 304",
            scoreOverride = 34,
            networkType = "Wi-Fi",
            timestampLabel = "yesterday 3:05 PM",
            epochMs = nowMs - 18 * 3_600_000L - 5 * 60_000L,
            latencyMs = 420,
            jitterMs = 160,
            failedCount = 2,
            signalDbm = -82
        ),
        seededSpot(
            buildingName = "Boarding house",
            spotName = "Study desk",
            scoreOverride = 79,
            networkType = "Wi-Fi",
            timestampLabel = "yesterday 8:20 PM",
            epochMs = nowMs - 13 * 3_600_000L,
            latencyMs = 64,
            jitterMs = 12,
            failedCount = 0,
            signalDbm = -61
        ),
        seededSpot(
            buildingName = "Boarding house",
            spotName = "Window side",
            scoreOverride = 74,
            networkType = "Mobile data",
            timestampLabel = "yesterday 6:15 PM",
            epochMs = nowMs - 15 * 3_600_000L,
            latencyMs = 85,
            jitterMs = 18,
            failedCount = 0,
            signalDbm = -69
        )
    )

    fun initialSwitchLogs(nowMs: Long = System.currentTimeMillis()): List<SwitchLogEntity> = listOf(
        SwitchLogEntity(
            fromNetwork = "Wi-Fi",
            toNetwork = "Mobile data",
            fromIp = "192.168.1.23",
            toIp = "10.84.17.5",
            gapSeconds = 0.4,
            timeLabel = "9:47 AM",
            dayGroup = "TODAY",
            statusBadge = "Check interrupted",
            epochMs = nowMs - 10 * 60_000L
        ),
        SwitchLogEntity(
            fromNetwork = "Mobile data",
            toNetwork = "Wi-Fi",
            fromIp = "10.84.17.5",
            toIp = "192.168.1.23",
            gapSeconds = 0.0,
            timeLabel = "9:12 AM",
            dayGroup = "TODAY",
            statusBadge = "Seamless",
            epochMs = nowMs - 45 * 60_000L
        ),
        SwitchLogEntity(
            fromNetwork = "Wi-Fi",
            toNetwork = "Mobile data",
            fromIp = "192.168.0.105",
            toIp = "10.84.17.5",
            gapSeconds = 1.8,
            timeLabel = "7:58 AM",
            dayGroup = "TODAY",
            statusBadge = null,
            epochMs = nowMs - 120 * 60_000L
        )
    )

    private fun seededSpot(
        buildingName: String,
        spotName: String,
        scoreOverride: Int,
        networkType: String,
        timestampLabel: String,
        epochMs: Long,
        latencyMs: Int,
        jitterMs: Int,
        failedCount: Int,
        signalDbm: Int
    ): SavedSpotEntity {
        val metrics = ProbeMetrics(
            latencyMs = latencyMs,
            jitterMs = jitterMs,
            failedCount = failedCount,
            totalRequests = 10,
            dataUsedKb = 9.6
        )
        val grades = ScoringEngine.gradeAllActivities(metrics, signalDbm)
        return SavedSpotEntity(
            buildingName = buildingName,
            spotName = spotName,
            score = scoreOverride,
            networkType = networkType,
            timestampLabel = timestampLabel,
            epochMs = epochMs,
            latencyMs = latencyMs,
            jitterMs = jitterMs,
            failedCount = failedCount,
            gradeMessaging = grades[ActivityType.MESSAGING] ?: ConnectionGrade.POOR,
            gradeQuiz = grades[ActivityType.ONLINE_QUIZ] ?: ConnectionGrade.POOR,
            gradeVideo = grades[ActivityType.VIDEO_CALL] ?: ConnectionGrade.POOR,
            gradeGames = grades[ActivityType.MOBILE_GAMES] ?: ConnectionGrade.POOR,
            gradeSubmit = grades[ActivityType.SUBMIT_FILE] ?: ConnectionGrade.POOR
        )
    }
}

private fun SavedSpotEntity.toContentValues(): ContentValues = ContentValues().apply {
    put("buildingName", buildingName)
    put("spotName", spotName)
    put("score", score)
    put("networkType", networkType)
    put("timestampLabel", timestampLabel)
    put("epochMs", epochMs)
    put("latencyMs", latencyMs)
    put("jitterMs", jitterMs)
    put("failedCount", failedCount)
    put("gradeMessaging", gradeMessaging.name)
    put("gradeQuiz", gradeQuiz.name)
    put("gradeVideo", gradeVideo.name)
    put("gradeGames", gradeGames.name)
    put("gradeSubmit", gradeSubmit.name)
}

private fun SwitchLogEntity.toContentValues(): ContentValues = ContentValues().apply {
    put("fromNetwork", fromNetwork)
    put("toNetwork", toNetwork)
    put("fromIp", fromIp)
    put("toIp", toIp)
    put("gapSeconds", gapSeconds)
    put("timeLabel", timeLabel)
    put("dayGroup", dayGroup)
    if (statusBadge != null) {
        put("statusBadge", statusBadge)
    } else {
        putNull("statusBadge")
    }
    put("epochMs", epochMs)
}
