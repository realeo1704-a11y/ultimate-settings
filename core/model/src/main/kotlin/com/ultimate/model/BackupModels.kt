package com.ultimate.model

import kotlinx.serialization.Serializable

@Serializable
data class BackupSetting(
    val id: String,
    val namespace: String,
    val key: String,
    val title: String,
    val value: String?,
    val captured: Boolean,
    val writable: Boolean,
    val risk: String
)

@Serializable
data class BackupHistoryEntry(
    val timestamp: Long,
    val settingId: String?,
    val title: String,
    val namespace: String,
    val key: String,
    val previousValue: String?,
    val newValue: String,
    val method: String,
    val success: Boolean,
    val message: String
)

@Serializable
data class BackupFile(
    val schemaVersion: Int = 1,
    val appVersion: String = "1.0.0",
    val createdAt: Long,
    val deviceLabel: String,
    val androidRelease: String,
    val settings: List<BackupSetting> = emptyList(),
    val presets: List<PresetDefinition> = emptyList(),
    val historyEntries: Int = 0,
    val history: List<BackupHistoryEntry> = emptyList()
)

@Serializable
data class ImportPreview(
    val source: BackupFile,
    val compatibleSettings: List<BackupSetting>,
    val skippedSettings: List<BackupSetting>,
    val importedPresets: List<PresetDefinition>
)

@Serializable
data class UserPresetPayload(
    val preset: PresetDefinition
)
