package com.ultimate.model

import kotlin.math.abs
import kotlinx.serialization.Serializable

@Serializable
data class SettingChoice(
    val value: String,
    val label: String
)

@Serializable
data class SettingDefinition(
    val id: String,
    val key: String,
    val namespace: SettingNamespace,
    val title: String,
    val description: String,
    val category: SettingCategory,
    val type: SettingValueType,
    val access: AccessMethod,
    val risk: RiskLevel,
    val writable: Boolean,
    val minSdk: Int = 26,
    val maxSdk: Int? = null,
    val minValue: Float? = null,
    val maxValue: Float? = null,
    val step: Float? = null,
    val choices: List<SettingChoice> = emptyList(),
    val unit: String = "",
    val keywords: List<String> = emptyList(),
    val manufacturer: String? = null,
    val requiresFeature: String? = null,
    val readOnlyReason: String? = null,
    val warning: String? = null,
    val isDeveloperOption: Boolean = false,
    val isHiddenGem: Boolean = false,
    val defaultForReset: String? = null
) {
    val technicalName: String
        get() = "${namespace.label}.${key}"

    fun supportsApi(sdk: Int): Boolean = sdk >= minSdk && (maxSdk == null || sdk <= maxSdk)

    fun riskRequiresConfirmation(): Boolean =
        risk == RiskLevel.HIGH || risk == RiskLevel.CRITICAL || writable && risk == RiskLevel.MEDIUM

    fun formatStoredValue(rawValue: String?): String {
        if (rawValue.isNullOrBlank()) return "Not set"
        return when (type) {
            SettingValueType.BOOLEAN -> if (rawValue == "1") "On" else "Off"
            SettingValueType.CHOICE -> choices
                .firstOrNull { it.value == rawValue }?.label
                ?: if (rawValue == "2147483647" && unit == "ms") "Never"
                else if (unit == "ms") formatLong(rawValue.toLongOrNull() ?: 0L)
                else rawValue
            SettingValueType.FLOAT -> {
                val number = rawValue.toFloatOrNull()
                if (number == null) rawValue
                else "${trimNumber(number)}${unit.let { if (it.isBlank()) "" else " " + it }}"
            }
            SettingValueType.INTEGER -> {
                val number = rawValue.toLongOrNull()
                if (number == null) rawValue
                else "${formatLong(number)}${unit.let { if (it.isBlank()) "" else " " + it }}"
            }
            else -> rawValue
        }.replaceFirstChar { it.uppercase() }
    }

    private fun trimNumber(value: Float): String {
        val rounded = kotlin.math.round(value * 100f) / 100f
        return if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
    }

    private fun formatLong(value: Long): String = when {
        unit == "ms" && value >= 1000 -> {
            val seconds = value / 1000.0
            if (seconds % 1.0 == 0.0) "${seconds.toInt()} s" else "${seconds} s"
        }
        value >= 100_000_000 -> "${value / 1_000_000_000.0} GB"
        value >= 1_000_000 -> "${value / 1_000_000.0} MB"
        else -> value.toString()
    }

    fun searchableText(): String = buildString {
        append(title).append(' ')
        append(description).append(' ')
        append(key).append(' ')
        append(namespace.label).append(' ')
        append(category.label).append(' ')
        append(keywords.joinToString(" ")).append(' ')
        append(technicalName)
    }
}

data class SettingValueState(
    val definition: SettingDefinition,
    val rawValue: String?,
    val isReadable: Boolean,
    val isAvailable: Boolean,
    val isPresent: Boolean = true,
    val accessTier: AccessTier,
    val accessNote: String,
    /** True only when this app can actually perform a verified write right now. */
    val canWrite: Boolean,
    val capabilityNote: String? = null
) {
    val displayValue: String
        get() = when {
            !isAvailable -> "Not supported on this Android build"
            !isReadable -> "Requires privileged read"
            !isPresent -> "Not set"
            rawValue.isNullOrBlank() -> "Not set"
            else -> definition.formatStoredValue(rawValue)
        }
}

/**
 * Compares Android framework values the way the framework stores them:
 * booleans as 0/1 or false/true, numeric values with harmless precision
 * differences, and surrounding whitespace ignored.
 */
fun settingsValuesEquivalent(expected: String?, actual: String?): Boolean {
    val wanted = expected?.trim()
    val current = actual?.trim()
    if (wanted == null) return current.isNullOrEmpty()
    if (current == null) return wanted.isEmpty()
    if (wanted == current) return true
    val wantedBool = when (wanted.lowercase()) {
        "1", "true" -> true
        "0", "false" -> false
        else -> null
    }
    if (wantedBool != null) {
        val currentBool = when (current.lowercase()) {
            "1", "true" -> true
            "0", "false" -> false
            else -> null
        }
        if (currentBool != null) return wantedBool == currentBool
    }
    val wantedNumber = wanted.toFloatOrNull()
    val currentNumber = current.toFloatOrNull()
    if (wantedNumber != null && currentNumber != null) {
        return abs(wantedNumber - currentNumber) < 0.001f
    }
    return wanted.isEmpty() && current.isEmpty()
}