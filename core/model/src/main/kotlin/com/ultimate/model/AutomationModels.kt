package com.ultimate.model

import kotlinx.serialization.Serializable

@Serializable
data class AutomationRule(
    val id: Long = 0L,
    val name: String,
    val enabled: Boolean = true,
    val conditionType: AutomationConditionType,
    val threshold: Int = 20,
    val startMinute: Int = 22 * 60,
    val endMinute: Int = 7 * 60,
    val actionType: AutomationActionType,
    val settingId: String? = null,
    val actionValue: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastRunAt: Long? = null,
    val lastResult: String? = null
) {
    fun conditionLabel(): String = when (conditionType) {
        AutomationConditionType.BATTERY_BELOW -> "Battery < ${threshold}%"
        AutomationConditionType.BATTERY_ABOVE -> "Battery > ${threshold}%"
        AutomationConditionType.CHARGING -> "While charging"
        AutomationConditionType.NOT_CHARGING -> "While on battery"
        AutomationConditionType.TIME_WINDOW -> "${formatMinute(startMinute)} – ${formatMinute(endMinute)}"
    }

    fun actionLabel(): String = when (actionType) {
        AutomationActionType.SET_SETTING -> "Set " + (
            settingId?.let { id -> SettingCatalog.find(id)?.title } ?: settingId ?: "setting"
        )
        AutomationActionType.WIFI_ON -> "Turn Wi-Fi on"
        AutomationActionType.WIFI_OFF -> "Turn Wi-Fi off"
        AutomationActionType.OPEN_APP -> "Open control center"
    }

    private fun formatMinute(minuteOfDay: Int): String {
        val normalized = ((minuteOfDay % 1440) + 1440) % 1440
        return "%02d:%02d".format(normalized / 60, normalized % 60)
    }
}
