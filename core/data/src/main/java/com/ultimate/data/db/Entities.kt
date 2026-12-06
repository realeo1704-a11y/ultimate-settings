package com.ultimate.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "change_history")
data class ChangeRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long,
    val settingId: String?,
    val namespace: String,
    val key: String,
    val title: String,
    val previousValue: String?,
    val newValue: String,
    val method: String,
    val success: Boolean,
    val message: String
)

@Entity(tableName = "user_presets")
data class UserPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val payloadJson: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val enabled: Boolean,
    val conditionType: String,
    val threshold: Int,
    val startMinute: Int,
    val endMinute: Int,
    val actionType: String,
    val settingId: String?,
    val actionValue: String?,
    val createdAt: Long,
    val lastRunAt: Long?,
    val lastResult: String?
)
