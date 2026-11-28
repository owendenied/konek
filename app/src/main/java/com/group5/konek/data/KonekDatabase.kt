package com.group5.konek.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.CheckOutcome
import com.group5.konek.domain.CheckRecordEntity
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.SavedSpotEntity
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

    @TypeConverter
    fun fromActivityType(activity: ActivityType): String = activity.name

    @TypeConverter
    fun toActivityType(value: String): ActivityType =
        ActivityType.entries.firstOrNull { it.name == value } ?: ActivityType.ONLINE_QUIZ

    @TypeConverter
    fun fromCheckOutcome(outcome: CheckOutcome): String = outcome.name

    @TypeConverter
    fun toCheckOutcome(value: String): CheckOutcome =
        CheckOutcome.entries.firstOrNull { it.name == value } ?: CheckOutcome.ERROR
}

/**
 * v2 -> v3: adds the `check_history` table. Saved spots and switch logs are kept.
 * The column list must match what Room generates for [CheckRecordEntity]
 * (see app/schemas/com.group5.konek.data.KonekDatabase/3.json).
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `check_history` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`epochMs` INTEGER NOT NULL, " +
                "`pickedActivity` TEXT NOT NULL, " +
                "`overallScore` INTEGER, " +
                "`overallGrade` TEXT, " +
                "`pickedGrade` TEXT, " +
                "`latencyMs` INTEGER, " +
                "`jitterMs` INTEGER, " +
                "`failedCount` INTEGER, " +
                "`totalRequests` INTEGER NOT NULL, " +
                "`dataUsedKb` REAL, " +
                "`durationMs` INTEGER NOT NULL, " +
                "`transport` TEXT NOT NULL, " +
                "`networkDetail` TEXT, " +
                "`signalDbm` INTEGER, " +
                "`outcome` TEXT NOT NULL, " +
                "`trialRunId` INTEGER)"
        )
    }
}

/**
 * Local SQLite database storing user-saved spots, Switch Log entries, and check history.
 * Production builds start completely empty with zero demo or pre-seeded records.
 *
 * Version history: 2 = saved spots + switch logs; 3 = adds `check_history` ([MIGRATION_2_3]).
 */
@Database(
    entities = [SavedSpotEntity::class, SwitchLogEntity::class, CheckRecordEntity::class],
    version = 3,
    exportSchema = true
)
@TypeConverters(KonekTypeConverters::class)
abstract class KonekDatabase : RoomDatabase() {

    abstract fun spotDao(): SpotDao
    abstract fun switchLogDao(): SwitchLogDao
    abstract fun checkHistoryDao(): CheckHistoryDao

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
                    .addMigrations(MIGRATION_2_3)
                    // Only pre-v2 development databases are wiped; v2 data is migrated.
                    .fallbackToDestructiveMigrationFrom(1)
                    // Installing an older build over a newer one (e.g. switching branches)
                    // resets the database instead of crashing.
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
