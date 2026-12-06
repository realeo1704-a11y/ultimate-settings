package com.ultimate.data.repository

import com.ultimate.model.PresetDefinition
import com.ultimate.model.PresetDiffEntry
import com.ultimate.model.PresetRunResult
import com.ultimate.model.SettingCatalog
import com.ultimate.system.settings.SettingsController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PresetEngine(
    private val settings: SettingsController,
    private val changes: ChangeManager
) {
    suspend fun preview(preset: PresetDefinition): List<PresetDiffEntry> = withContext(Dispatchers.IO) {
        val states = settings.states()
        preset.actions.mapNotNull { action ->
            val definition = SettingCatalog.find(action.settingId) ?: return@mapNotNull null
            val state = states[definition.id]
            val available = state?.isAvailable == true && state.isPresent &&
                definition.supportsApi(android.os.Build.VERSION.SDK_INT) && settings.canWriteNow(definition)
            PresetDiffEntry(
                definition = definition,
                currentValue = state?.rawValue,
                targetValue = action.targetValue,
                available = available,
                risk = definition.risk,
                alreadyAtTarget = available && com.ultimate.model.settingsValuesEquivalent(
                    action.targetValue,
                    state?.rawValue
                )
            )
        }
    }

    suspend fun apply(preset: PresetDefinition): PresetRunResult = withContext(Dispatchers.IO) {
        val states = settings.states()
        var applied = 0
        var skipped = 0
        var failed = 0
        val details = mutableListOf<String>()
        for (action in preset.actions) {
            val definition = SettingCatalog.find(action.settingId)
            if (definition == null) {
                skipped++
                details += "Skipped unknown setting ${action.settingId}"
                continue
            }
            val state = states[definition.id]
            if (state?.isAvailable != true) {
                skipped++
                details += "${definition.title}: unavailable on this device"
                continue
            }
            if (!state.isPresent) {
                skipped++
                details += "${definition.title}: no stored value to replace"
                continue
            }
            if (!settings.canWriteNow(definition)) {
                skipped++
                details += "${definition.title}: needs WRITE_SECURE_SETTINGS or Shizuku"
                continue
            }
            if (com.ultimate.model.settingsValuesEquivalent(action.targetValue, state.rawValue)) {
                skipped++
                details += "${definition.title}: already at target"
                continue
            }
            val result = changes.apply(definition, action.targetValue)
            if (result.success) {
                applied++
                details += "${definition.title}: applied"
            } else {
                failed++
                details += "${definition.title}: ${result.message}"
            }
        }
        PresetRunResult(
            presetId = preset.id,
            presetName = preset.name,
            applied = applied,
            skipped = skipped,
            failed = failed,
            details = details
        )
    }
}
