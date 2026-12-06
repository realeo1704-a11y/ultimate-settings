package com.ultimate.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ChangeRecordEntity::class, UserPresetEntity::class, AutomationRuleEntity::class],
    version = 1,
    exportSchema = true
)
abstract class UltimateDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun presetDao(): PresetDao
    abstract fun automationDao(): AutomationDao

    companion object {
        @Volatile private var instance: UltimateDatabase? = null

        fun get(context: Context): UltimateDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                UltimateDatabase::class.java,
                "ultimate_settings.db"
            ).fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
