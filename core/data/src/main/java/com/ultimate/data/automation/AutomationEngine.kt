package com.ultimate.data.automation

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.ultimate.data.repository.AutomationRepository
import com.ultimate.data.repository.ChangeManager
import com.ultimate.data.repository.HistoryRepository
import com.ultimate.model.AutomationActionType
import com.ultimate.model.AutomationConditionType
import com.ultimate.model.AutomationRule
import com.ultimate.model.SettingCatalog
import com.ultimate.system.network.NetworkInfoProvider
import com.ultimate.system.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalTime

data class AutomationRunSummary(
    val evaluated: Int,
    val triggered: Int,
    val succeeded: Int,
    val failed: Int,
    val messages: List<String>
)

class AutomationEngine(
    private val context: Context,
    private val repository: AutomationRepository,
    private val changes: ChangeManager,
    private val history: HistoryRepository,
    private val shizuku: ShizukuManager,
    private val network: NetworkInfoProvider
) {
    suspend fun runAll(manual: Boolean = false): AutomationRunSummary = withContext(Dispatchers.IO) {
        val rules = repository.getAll()
        var triggered = 0
        var succeeded = 0
        var failed = 0
        val messages = mutableListOf<String>()
        for (rule in rules) {
            if (!rule.enabled) continue
            val batteryInfo = batteryInfo()
            if (!conditionMatches(rule, batteryInfo.first, batteryInfo.second)) continue
            triggered++
            val message = execute(rule)
            val ok = !message.startsWith("Failed", ignoreCase = true)
            if (ok) succeeded++ else failed++
            repository.markRun(rule.id, message)
            messages += "${rule.name}: $message"
        }
        AutomationRunSummary(
            evaluated = rules.size,
            triggered = triggered,
            succeeded = succeeded,
            failed = failed,
            messages = messages
        )
    }

    suspend fun execute(rule: AutomationRule): String = when (rule.actionType) {
        AutomationActionType.SET_SETTING -> {
            val settingId = rule.settingId
            val value = rule.actionValue
            if (settingId == null || value == null) {
                "Failed: automation has no setting or value"
            } else {
                val definition = SettingCatalog.find(settingId)
                if (definition == null) {
                    "Failed: setting is not in the verified catalog"
                } else {
                    val result = changes.apply(definition, value)
                    if (result.success) "Applied ${definition.title}" else "Failed: ${result.message}"
                }
            }
        }
        AutomationActionType.WIFI_ON, AutomationActionType.WIFI_OFF -> {
            if (!shizuku.status.value.ready) {
                "Failed: Shizuku is not connected"
            } else {
                val enable = rule.actionType == AutomationActionType.WIFI_ON
                val result = shizuku.execute("svc wifi ${if (enable) "enable" else "disable"}")
                delay(900)
                val summary = network.read()
                val verified = summary.wifiEnabled == enable
                history.recordCommand(
                    title = if (enable) "Wi-Fi on" else "Wi-Fi off",
                    namespace = "command",
                    key = "svc wifi",
                    previous = (!enable).toString(),
                    newValue = enable.toString(),
                    method = "Shizuku / ADB",
                    success = result.success && verified,
                    message = if (verified) "Wi-Fi state verified" else "Wi-Fi state could not be verified"
                )
                if (result.success && verified) {
                    "Wi-Fi ${if (enable) "enabled" else "disabled"}"
                } else {
                    "Failed: ${result.output.ifBlank { "Wi-Fi state did not change" }}"
                }
            }
        }
        AutomationActionType.OPEN_APP ->
            "Skipped: background apps cannot launch activities on modern Android. Open the app from its own launcher."
    }

    private fun conditionMatches(rule: AutomationRule, battery: Int, charging: Boolean): Boolean =
        when (rule.conditionType) {
            AutomationConditionType.BATTERY_BELOW -> battery in 0..rule.threshold
            AutomationConditionType.BATTERY_ABOVE -> battery >= rule.threshold
            AutomationConditionType.CHARGING -> charging
            AutomationConditionType.NOT_CHARGING -> !charging
            AutomationConditionType.TIME_WINDOW -> inTimeWindow(rule.startMinute, rule.endMinute)
        }

    private fun inTimeWindow(startMinute: Int, endMinute: Int): Boolean {
        val now = LocalTime.now()
        val nowMinute = now.hour * 60 + now.minute
        return if (startMinute <= endMinute) {
            nowMinute in startMinute until endMinute
        } else {
            nowMinute >= startMinute || nowMinute < endMinute
        }
    }

    private fun batteryInfo(): Pair<Int, Boolean> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return 0 to false
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = level * 100 / scale
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        return percent to (plugged || status == BatteryManager.BATTERY_STATUS_CHARGING)
    }
}
