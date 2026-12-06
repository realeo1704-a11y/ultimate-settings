package com.ultimate.data.repository

import com.ultimate.model.SettingCatalog
import com.ultimate.model.SettingDefinition
import com.ultimate.model.SettingValueType
import com.ultimate.system.settings.SettingWriteResult
import com.ultimate.system.settings.SettingsController

/**
 * The single write path used by the UI. Every successful and failed operation is
 * persisted before it is reported back to a screen.
 */
class ChangeManager(
    private val settings: SettingsController,
    private val history: HistoryRepository
) {
    suspend fun apply(settingId: String, targetValue: String, source: String = "Manual"): SettingWriteResult? {
        val definition = SettingCatalog.find(settingId) ?: return null
        val result = settings.write(definition, targetValue)
        history.record(result)
        return result
    }

    suspend fun apply(definition: SettingDefinition, targetValue: String): SettingWriteResult {
        val result = settings.write(definition, targetValue)
        history.record(result)
        return result
    }

    suspend fun restoreHistory(
        record: com.ultimate.data.db.ChangeRecordEntity
    ): SettingWriteResult? {
        if (!record.success) return null
        val settingId = record.settingId ?: return null
        val previous = record.previousValue ?: return null
        val definition = SettingCatalog.find(settingId) ?: return null
        if (!definition.writable || definition.type == SettingValueType.READ_ONLY) return null
        if (!definition.supportsApi(android.os.Build.VERSION.SDK_INT)) return null
        if (settings.validationError(definition, previous) != null) return null
        return apply(definition, previous)
    }

    suspend fun recordCommand(
        title: String,
        namespace: String,
        key: String,
        previous: String?,
        newValue: String,
        method: String,
        success: Boolean,
        message: String
    ) {
        history.record(null, namespace, key, title, previous, newValue, method, success, message)
    }
}
