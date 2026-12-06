package com.ultimate.system.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.view.Display
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.isActive
import java.io.File
import java.util.Locale
import kotlin.math.abs

data class CpuCoreMetric(
    val index: Int,
    val currentFreqMhz: Int?,
    val maxFreqMhz: Int?
)

data class BatteryMetrics(
    val percent: Int?,
    val statusLabel: String,
    val pluggedLabel: String,
    val temperatureCelsius: Float?,
    val voltageMv: Int?,
    val currentMicroAmps: Long?,
    val technology: String?,
    val healthLabel: String,
    val chargeCounterUah: Long?,
    val chargeTimeRemainingMs: Long?,
    val powerWatts: Float?
)

data class DeviceSnapshot(
    val timestamp: Long,
    val battery: BatteryMetrics,
    val ramTotalBytes: Long,
    val ramAvailableBytes: Long,
    val ramUsedBytes: Long,
    val storageTotalBytes: Long,
    val storageFreeBytes: Long,
    val storageUsedBytes: Long,
    val cpuUsagePercent: Float?,
    val cpuReadable: Boolean,
    val cpuCores: List<CpuCoreMetric>,
    val cpuAbi: String,
    val thermalStatus: String,
    val thermalStatusValue: Int,
    val refreshRateHz: Float,
    val maxSupportedRefreshRateHz: Float,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val uptimeMs: Long,
    val rxBytesPerSecond: Long,
    val txBytesPerSecond: Long,
    val rxTotalBytes: Long,
    val txTotalBytes: Long,
    val dataTransport: String,
    val powerSaveMode: Boolean,
    val glEsVersion: String,
    val hardware: String
)

class DeviceMetricsProvider(private val context: Context) {

    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

    private var previousCpu: CpuTimes? = null
    private var previousRx: Long? = null
    private var previousTx: Long? = null
    private var previousTrafficTime: Long = 0L

    fun continuous(intervalMs: Long): Flow<DeviceSnapshot> = flow {
        while (currentCoroutineContext().isActive) {
            emit(snapshot())
            delay(intervalMs.coerceAtLeast(500L))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun snapshot(): DeviceSnapshot = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        val mode = display?.mode
        val maxRefresh = display?.supportedModes?.maxOfOrNull { it.refreshRate } ?: (mode?.refreshRate ?: 60f)
        val memory = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }
        val dataStat = StatFs(Environment.getDataDirectory().absolutePath)
        val storageFree = dataStat.availableBytes
        val storageTotal = dataStat.totalBytes
        val cpuTimes = readCpuTimes()
        val cpuUsage = cpuTimes?.let { current ->
            previousCpu?.let { previous ->
                val totalDelta = current.total - previous.total
                val idleDelta = current.idle - previous.idle
                if (totalDelta > 0) (((totalDelta - idleDelta).toFloat() / totalDelta) * 100f).coerceIn(0f, 100f) else null
            }
        }
        previousCpu = cpuTimes
        val traffic = networkTraffic()
        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val battery = readBattery(batteryIntent)
        val cpuCores = readCpuCores()
        val thermal = readThermal()

        DeviceSnapshot(
            timestamp = now,
            battery = battery,
            ramTotalBytes = memory.totalMem,
            ramAvailableBytes = memory.availMem,
            ramUsedBytes = (memory.totalMem - memory.availMem).coerceAtLeast(0),
            storageTotalBytes = storageTotal,
            storageFreeBytes = storageFree,
            storageUsedBytes = (storageTotal - storageFree).coerceAtLeast(0),
            cpuUsagePercent = cpuUsage,
            cpuReadable = cpuTimes != null,
            cpuCores = cpuCores,
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
            thermalStatus = thermal.first,
            thermalStatusValue = thermal.second,
            refreshRateHz = mode?.refreshRate ?: 60f,
            maxSupportedRefreshRateHz = maxRefresh,
            screenWidthPx = display?.width ?: 0,
            screenHeightPx = display?.height ?: 0,
            uptimeMs = SystemClock.elapsedRealtime(),
            rxBytesPerSecond = traffic.second,
            txBytesPerSecond = traffic.third,
            rxTotalBytes = traffic.first.first,
            txTotalBytes = traffic.first.second,
            dataTransport = traffic.fourth,
            powerSaveMode = powerManager.isPowerSaveMode,
            glEsVersion = activityManager.deviceConfigurationInfo.glEsVersion,
            hardware = Build.HARDWARE ?: "Unknown"
        )
    }

    private fun readBattery(intent: Intent?): BatteryMetrics {
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else null
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val temperature = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?.takeUnless { it == Int.MIN_VALUE }?.div(10f)
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, Int.MIN_VALUE)
            ?.takeUnless { it == Int.MIN_VALUE }
        val health = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
        val technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
        val currentUa = batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            .takeUnless { it == Long.MIN_VALUE || it == 0L && percent == null }
        val chargeCounter = batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            .takeUnless { it == Long.MIN_VALUE || it == 0L }
        val remaining = if (Build.VERSION.SDK_INT >= 28) {
            batteryManager.computeChargeTimeRemaining().takeIf { it > 0 }
        } else null
        val power = if (currentUa != null && voltage != null) {
            abs(currentUa.toFloat()) * voltage.toFloat() / 1_000_000_000f
        } else null

        return BatteryMetrics(
            percent = percent,
            statusLabel = when (status) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                BatteryManager.BATTERY_STATUS_FULL -> "Full"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
                else -> "Unknown"
            },
            pluggedLabel = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "AC charger"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
                0 -> "Battery"
                else -> "External power"
            },
            temperatureCelsius = temperature,
            voltageMv = voltage,
            currentMicroAmps = currentUa,
            technology = technology,
            healthLabel = when (health) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheating"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Service required"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Unspecified failure"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                else -> "Not reported"
            },
            chargeCounterUah = chargeCounter,
            chargeTimeRemainingMs = remaining,
            powerWatts = power
        )
    }

    private fun readCpuTimes(): CpuTimes? {
        return try {
            val line = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return null
            val parts = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size < 4) return null
            val idle = parts[3] + parts.getOrElse(4) { 0L }
            CpuTimes(total = parts.sum(), idle = idle)
        } catch (_: Throwable) {
            null
        }
    }

    private fun readCpuCores(): List<CpuCoreMetric> {
        val availableProcessors = Runtime.getRuntime().availableProcessors().coerceAtMost(16)
        return (0 until availableProcessors).map { index ->
            val base = "/sys/devices/system/cpu/cpu$index/cpufreq"
            val current = readMhz("$base/scaling_cur_freq")
                ?: readMhz("$base/cpuinfo_cur_freq")
            val max = readMhz("$base/cpuinfo_max_freq")
                ?: readMhz("$base/scaling_max_freq")
            CpuCoreMetric(index = index, currentFreqMhz = current, maxFreqMhz = max)
        }
    }

    private fun readMhz(path: String): Int? = try {
        val value = File(path).readText().trim().toLongOrNull()
        if (value == null || value <= 0) null else (value / 1000L).toInt()
    } catch (_: Throwable) {
        null
    }

    private fun readThermal(): Pair<String, Int> {
        if (Build.VERSION.SDK_INT < 29) return "Not exposed" to 0
        return try {
            val status = powerManager.currentThermalStatus
            val label = when (status) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light throttling"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate throttling"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe throttling"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown imminent"
                else -> "Unknown"
            }
            label to status
        } catch (_: Throwable) {
            "Not exposed" to 0
        }
    }

    private fun networkTraffic(): Quadruple {
        val rx = android.net.TrafficStats.getTotalRxBytes().coerceAtLeast(0)
        val tx = android.net.TrafficStats.getTotalTxBytes().coerceAtLeast(0)
        val now = SystemClock.elapsedRealtime()
        val elapsed = (now - previousTrafficTime).coerceAtLeast(1L)
        val rxPerSecond = previousRx?.let { ((rx - it).coerceAtLeast(0) * 1000L / elapsed) } ?: 0L
        val txPerSecond = previousTx?.let { ((tx - it).coerceAtLeast(0) * 1000L / elapsed) } ?: 0L
        previousRx = rx
        previousTx = tx
        previousTrafficTime = now

        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val caps = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
            else -> "Connected"
        }
        return Quadruple(rx to tx, rxPerSecond, txPerSecond, transport)
    }

    private fun formatFraction(value: Long): String =
        String.format(Locale.US, "%.2f", value.toDouble())

    private data class CpuTimes(val total: Long, val idle: Long)
    private data class Quadruple(
        val first: Pair<Long, Long>,
        val second: Long,
        val third: Long,
        val fourth: String
    )
}