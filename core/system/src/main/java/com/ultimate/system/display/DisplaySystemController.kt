package com.ultimate.system.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import com.ultimate.system.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class DisplayOverrideState(
    val physicalSize: String? = null,
    val overrideSize: String? = null,
    val physicalDensity: Int? = null,
    val overrideDensity: Int? = null,
    val sizeCommandAvailable: Boolean = false,
    val densityCommandAvailable: Boolean = false,
    val error: String? = null
) {
    val activeSize: String? get() = overrideSize ?: physicalSize
    val activeDensity: Int? get() = overrideDensity ?: physicalDensity
}

data class DisplayCapabilities(
    val currentRefreshRate: Float,
    val supportedRefreshRates: List<Float>,
    val currentMode: String?,
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int
)

data class NightModeStatus(
    val mode: String,
    val available: Boolean,
    val error: String? = null
)

class DisplaySystemController(
    private val context: Context,
    private val shizuku: ShizukuManager
) {
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

    fun capabilities(): DisplayCapabilities {
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        val modes = display.supportedModes
        return DisplayCapabilities(
            currentRefreshRate = display.mode?.refreshRate ?: 60f,
            supportedRefreshRates = modes.map { it.refreshRate }.distinct().sorted(),
            currentMode = display.mode?.let { "${it.physicalWidth} × ${it.physicalHeight} @ ${it.refreshRate.roundToInt()} Hz" },
            widthPx = display.mode?.physicalWidth ?: 0,
            heightPx = display.mode?.physicalHeight ?: 0,
            densityDpi = context.resources.configuration.densityDpi
        )
    }

    suspend fun readOverrideState(): DisplayOverrideState = withContext(Dispatchers.IO) {
        if (!shizuku.status.value.ready) {
            return@withContext DisplayOverrideState(
                physicalDensity = context.resources.configuration.densityDpi,
                error = "Shizuku is required to query and change window manager overrides"
            )
        }
        val sizeResult = shizuku.execute("wm size")
        val densityResult = shizuku.execute("wm density")
        var physicalSize: String? = null
        var overrideSize: String? = null
        var physicalDensity: Int? = null
        var overrideDensity: Int? = null

        sizeResult.stdout.lineSequence().forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("Physical size:", ignoreCase = true) ->
                    physicalSize = trimmed.substringAfter(":").trim()
                trimmed.startsWith("Override size:", ignoreCase = true) ->
                    overrideSize = trimmed.substringAfter(":").trim()
            }
        }
        densityResult.stdout.lineSequence().forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("Physical density:", ignoreCase = true) ->
                    physicalDensity = trimmed.substringAfter(":").trim().toIntOrNull()
                trimmed.startsWith("Override density:", ignoreCase = true) ->
                    overrideDensity = trimmed.substringAfter(":").trim().toIntOrNull()
            }
        }
        DisplayOverrideState(
            physicalSize = physicalSize,
            overrideSize = overrideSize,
            physicalDensity = physicalDensity,
            overrideDensity = overrideDensity,
            sizeCommandAvailable = sizeResult.success && physicalSize != null,
            densityCommandAvailable = densityResult.success && physicalDensity != null,
            error = if (!sizeResult.success && !densityResult.success) {
                sizeResult.output.ifBlank { densityResult.output }.ifBlank { "Window manager did not respond" }
            } else null
        )
    }

    suspend fun setSize(width: Int, height: Int): com.ultimate.system.shizuku.ShellResult {
        require(width in 320..10000 && height in 320..10000) { "Unsupported display size" }
        return shizuku.execute("wm size ${width}x${height}")
    }

    suspend fun resetSize(): com.ultimate.system.shizuku.ShellResult = shizuku.execute("wm size reset")

    suspend fun setDensity(dpi: Int): com.ultimate.system.shizuku.ShellResult {
        require(dpi in 100..1000) { "Unsupported density" }
        return shizuku.execute("wm density $dpi")
    }

    suspend fun resetDensity(): com.ultimate.system.shizuku.ShellResult = shizuku.execute("wm density reset")

    suspend fun readNightMode(): NightModeStatus = withContext(Dispatchers.IO) {
        if (!shizuku.status.value.ready) {
            return@withContext NightModeStatus(mode = "unknown", available = false, error = "Shizuku is required")
        }
        val result = shizuku.execute("cmd uimode night")
        val lower = result.output.lowercase()
        val mode = when {
            lower.contains("yes") || lower.contains("night: yes") -> "yes"
            lower.contains("no") || lower.contains("night: no") -> "no"
            lower.contains("auto") -> "auto"
            else -> "unknown"
        }
        NightModeStatus(mode, result.success)
    }

    suspend fun setNightMode(mode: String): NightModeStatus {
        require(mode in setOf("yes", "no", "auto")) { "Invalid night mode" }
        val result = shizuku.execute("cmd uimode night $mode")
        if (!result.success) {
            return NightModeStatus("unknown", false, result.output.ifBlank { "Command failed" })
        }
        delay(250)
        return readNightMode()
    }

    suspend fun toggleWifi(enable: Boolean): com.ultimate.system.shizuku.ShellResult {
        return shizuku.execute("svc wifi ${if (enable) "enable" else "disable"}")
    }
}
