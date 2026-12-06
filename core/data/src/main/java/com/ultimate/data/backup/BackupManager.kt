package com.ultimate.data.backup

import com.ultimate.data.repository.ChangeManager
import com.ultimate.data.repository.HistoryRepository
import com.ultimate.data.repository.PresetRepository
import com.ultimate.model.BackupFile
import com.ultimate.model.BackupSetting
import com.ultimate.model.ImportPreview
import com.ultimate.model.SettingCatalog
import com.ultimate.model.SettingValueType
import com.ultimate.system.settings.SettingsController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupManager(
    private val settings: SettingsController,
    private val presets: PresetRepository,
    private val history: HistoryRepository,
    private val changes: ChangeManager
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    suspend fun createBackup(deviceLabel: String, androidRelease: String): BackupFile = withContext(Dispatchers.IO) {
        val states = settings.states()
        val snapshots = SettingCatalog.entries.map { def ->
            val state = states[def.id]
            BackupSetting(
                id = def.id,
                namespace = def.namespace.folder,
                key = def.key,
                title = def.title,
                value = state?.rawValue,
                captured = state?.isAvailable == true,
                writable = def.writable,
                risk = def.risk.name
            )
        }
        val historyRows = history.exportRows().take(200)
        BackupFile(
            createdAt = System.currentTimeMillis(),
            deviceLabel = deviceLabel,
            androidRelease = androidRelease,
            settings = snapshots,
            presets = presets.allCustom(),
            historyEntries = historyRows.size,
            history = historyRows
        )
    }

    fun encode(backup: BackupFile): String = json.encodeToString(backup)

    fun decode(text: String): Result<BackupFile> = try {
        val parsed = json.decodeFromString<BackupFile>(text)
        if (parsed.schemaVersion !in 1..SUPPORTED_SCHEMA) {
            Result.failure(IllegalArgumentException("Unsupported backup schema ${parsed.schemaVersion}"))
        } else {
            Result.success(parsed)
        }
    } catch (t: Throwable) {
        Result.failure(IllegalArgumentException("Invalid Ultimate Settings backup: ${t.message}"))
    }

    fun preview(backup: BackupFile): ImportPreview {
        val compatible = mutableListOf<BackupSetting>()
        val skipped = mutableListOf<BackupSetting>()
        backup.settings.forEach { item ->
            val def = SettingCatalog.find(item.id)
            if (def != null && item.captured && def.writable && def.supportsApi(android.os.Build.VERSION.SDK_INT)) {
                compatible += item
            } else {
                skipped += item
            }
        }
        val importablePresets = backup.presets.filter { preset ->
            !preset.builtIn && preset.actions.isNotEmpty() && preset.actions.all { action ->
                val def = SettingCatalog.find(action.settingId)
                def != null && def.writable && def.supportsApi(android.os.Build.VERSION.SDK_INT) &&
                    def.type != SettingValueType.READ_ONLY
            }
        }
        return ImportPreview(backup, compatible, skipped, importablePresets)
    }

    suspend fun importPresets(preview: ImportPreview): Int {
        var count = 0
        preview.importedPresets.forEach {
            presets.upsertRaw(it.copy(builtIn = false))
            count++
        }
        return count
    }

    suspend fun restoreSettings(items: List<BackupSetting>): List<String> {
        val messages = mutableListOf<String>()
        for (item in items) {
            val def = SettingCatalog.find(item.id)
            val value = item.value
            if (def == null || value == null || !def.writable || !def.supportsApi(android.os.Build.VERSION.SDK_INT)) {
                messages += "${item.title}: skipped (unsupported or no captured value)"
                continue
            }
            if (com.ultimate.model.settingsValuesEquivalent(value, settings.read(def))) {
                messages += "${item.title}: already at target"
                continue
            }
            val result = changes.apply(def, value)
            messages += "${item.title}: ${if (result.success) "restored" else result.message}"
        }
        return messages
    }

    companion object {
        private const val SUPPORTED_SCHEMA = 1
    }
}
