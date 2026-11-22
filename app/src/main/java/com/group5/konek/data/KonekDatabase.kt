package com.group5.konek.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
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
}

/**
 * Local SQLite database storing user-saved spots and Switch Log entries.
 * Production builds start completely empty with zero demo or pre-seeded records.
 */
@Database(
    entities = [SavedSpotEntity::class, SwitchLogEntity::class],
    version = 2,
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
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
