package com.ultimate.model

import kotlinx.serialization.Serializable

@Serializable
data class TweakDefinition(
    val id: String,
    val settingId: String,
    val title: String,
    val description: String,
    val category: SettingCategory,
    val targetValue: String,
    val risk: RiskLevel = RiskLevel.LOW,
    val tags: List<String> = emptyList(),
    val isRecommended: Boolean = false,
    val requiresShizuku: Boolean = true
) {
    fun searchableText(): String = "${title} ${description} ${category.label} ${tags.joinToString(" ")}"
}

@Serializable
data class PresetAction(
    val settingId: String,
    val targetValue: String
)

@Serializable
data class PresetDefinition(
    val id: String,
    val name: String,
    val description: String,
    val symbol: String,
    val actions: List<PresetAction>,
    val builtIn: Boolean = true,
    val accent: Long = 0xFF5C6BC0,
    val authorNote: String = "",
    val createdAt: Long = 0L
) {
    val riskLevel: RiskLevel
        get() {
            val highRiskIds = setOf(
                "peak_refresh_rate", "min_refresh_rate", "ui_night_mode", "policy_control"
            )
            val definitionRisk = actions.mapNotNull { SettingCatalog.find(it.settingId)?.risk }
                .maxByOrNull { it.ordinal }
            val declaredRisk = if (actions.any { it.settingId in highRiskIds }) RiskLevel.MEDIUM else RiskLevel.LOW
            return if (definitionRisk != null && definitionRisk.ordinal > declaredRisk.ordinal) {
                definitionRisk
            } else {
                declaredRisk
            }
        }

    fun searchableText(): String = "${name} ${description} ${authorNote}"
}

data class TweakWithState(
    val tweak: TweakDefinition,
    val setting: SettingDefinition,
    val currentValue: String?,
    val available: Boolean,
    val applied: Boolean
)

data class PresetDiffEntry(
    val definition: SettingDefinition,
    val currentValue: String?,
    val targetValue: String,
    val available: Boolean,
    val risk: RiskLevel,
    val alreadyAtTarget: Boolean = false
)

data class PresetRunResult(
    val presetId: String,
    val presetName: String,
    val applied: Int,
    val skipped: Int,
    val failed: Int,
    val details: List<String>,
    val timestamp: Long = System.currentTimeMillis()
)
