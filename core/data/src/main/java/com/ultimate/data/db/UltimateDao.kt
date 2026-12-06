package com.ultimate.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert
    suspend fun insert(record: ChangeRecordEntity): Long

    @Query("SELECT * FROM change_history ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<ChangeRecordEntity>>

    @Query("SELECT * FROM change_history ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ChangeRecordEntity>>

    @Query("SELECT * FROM change_history ORDER BY timestamp DESC")
    suspend fun getAll(): List<ChangeRecordEntity>

    @Query("SELECT * FROM change_history WHERE id = :id")
    suspend fun find(id: Long): ChangeRecordEntity?

    @Query("DELETE FROM change_history WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM change_history")
    suspend fun clear()
}

@Dao
interface PresetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: UserPresetEntity)

    @Query("SELECT * FROM user_presets ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<UserPresetEntity>>

    @Query("SELECT * FROM user_presets ORDER BY updatedAt DESC")
    suspend fun getAll(): List<UserPresetEntity>

    @Query("SELECT * FROM user_presets WHERE id = :id")
    suspend fun find(id: String): UserPresetEntity?

    @Query("DELETE FROM user_presets WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface AutomationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: AutomationRuleEntity): Long

    @Update
    suspend fun update(rule: AutomationRuleEntity)

    @Delete
    suspend fun delete(rule: AutomationRuleEntity)

    @Query("SELECT * FROM automation_rules ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules ORDER BY createdAt DESC")
    suspend fun getAll(): List<AutomationRuleEntity>

    @Query("SELECT * FROM automation_rules WHERE id = :id")
    suspend fun find(id: Long): AutomationRuleEntity?

    @Query("UPDATE automation_rules SET lastRunAt = :timestamp, lastResult = :result WHERE id = :id")
    suspend fun markRun(id: Long, timestamp: Long, result: String)
}
