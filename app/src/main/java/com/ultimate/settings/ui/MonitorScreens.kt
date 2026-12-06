package com.ultimate.settings.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloat
import com.ultimate.designsystem.BannerTone
import com.ultimate.designsystem.DetailRow
import com.ultimate.designsystem.EmptyState
import com.ultimate.designsystem.InfoBanner
import com.ultimate.designsystem.LocalUltimateAccents
import com.ultimate.designsystem.MetricBar
import com.ultimate.designsystem.PrimaryButton
import com.ultimate.designsystem.ScreenIntro
import com.ultimate.designsystem.SecondaryButton
import com.ultimate.designsystem.SectionHeader
import com.ultimate.designsystem.SegmentedTabs
import com.ultimate.designsystem.SettingRow
import com.ultimate.designsystem.Sparkline
import com.ultimate.designsystem.StatTile
import com.ultimate.designsystem.StatusPill
import com.ultimate.designsystem.categoryIcon
import com.ultimate.designsystem.formatBytes
import com.ultimate.designsystem.formatRate
import com.ultimate.designsystem.formatUptime
import com.ultimate.designsystem.percentage
import com.ultimate.designsystem.relativeTime
import com.ultimate.model.MonitorProfile
import com.ultimate.model.SettingCatalog
import com.ultimate.model.SettingDefinition
import com.ultimate.model.SettingValueType
import com.ultimate.settings.AppViewModel
import com.ultimate.system.device.DeviceSnapshot
import com.ultimate.system.display.DisplayOverrideState
import com.ultimate.system.display.NightModeStatus
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MonitorScreen(viewModel: AppViewModel, onBack: () -> Unit, topLevel: Boolean = false) {
    val preferences by viewModel.preferences.collectAsState()
    val profile = preferences.monitorProfile
    var running by remember { mutableStateOf(true) }
    val initial = remember { viewModel.snapshot.value }
    val scope = rememberCoroutineScope()
    val samples by produceState(initialValue = listOfNotNull(initial), profile) {
        viewModel.observeMetrics(profile).collect { sample ->
            if (running) value = (value + sample).takeLast(90)
        }
    }
    val current = samples.lastOrNull()
    val loading = current == null

    LaunchedEffect(Unit) {
        if (viewModel.snapshot.value == null) viewModel.loadSnapshot()
    }

    SecondaryPage("Live monitor", "Measured, not estimated", onBack, showBack = !topLevel, actions = {
        IconButton(onClick = { running = !running }) {
            Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (running) "Pause sampling" else "Resume sampling")
        }
        IconButton(onClick = { scope.launch { viewModel.loadSnapshot() } }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh snapshot")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = if (running) "Sampling every " + (profile.intervalMs / 1000) + "s" else "Sampling paused",
                    title = "The device, as it is now.",
                    description = "CPU time, memory pressure, thermal state and traffic come from Android's public frameworks. When the kernel withholds a metric, the monitor says so instead of inventing a number."
                )
            }
            item {
                SegmentedTabs(
                    options = MonitorProfile.entries.map { it.label },
                    selected = MonitorProfile.entries.indexOf(profile),
                    onSelect = { viewModel.setMonitorProfile(MonitorProfile.entries[it]) }
                )
            }
            if (loading) {
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Taking the first snapshot…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            val snap = current
            if (snap != null) {
                val cpuPercent = snap.cpuUsagePercent
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "CPU",
                            value = when {
                                !snap.cpuReadable -> "Restricted"
                                cpuPercent == null -> "—"
                                else -> cpuPercent.roundToInt().toString() + "%"
                            },
                            caption = when {
                                !snap.cpuReadable -> "kernel blocks /proc/stat"
                                cpuPercent == null -> "since last sample"
                                else -> "aggregate across " + snap.cpuCores.size + " cores"
                            },
                            progress = cpuPercent?.div(100f),
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "MEMORY",
                            value = (percentage(snap.ramUsedBytes, snap.ramTotalBytes) * 100).roundToInt().toString() + "%",
                            caption = formatBytes(snap.ramUsedBytes) + " of " + formatBytes(snap.ramTotalBytes),
                            progress = if (snap.ramTotalBytes > 0) snap.ramUsedBytes.toFloat() / snap.ramTotalBytes else 0f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "BATTERY",
                            value = (snap.battery.percent?.toString() ?: "—") + "%",
                            caption = snap.battery.statusLabel + " · " + (snap.battery.temperatureCelsius?.let { oneDecimal(it) + " °C" } ?: "temp n/a"),
                            progress = snap.battery.percent?.div(100f),
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "THERMAL",
                            value = snap.thermalStatus,
                            caption = if (snap.powerSaveMode) "Battery saver on" else "Battery saver off",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("CPU utilisation", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.weight(1f))
                                StatusPill(
                                    if (!snap.cpuReadable) "LIMITED" else if (running) "LIVE" else "PAUSED",
                                    leadingDot = running && snap.cpuReadable
                                )
                            }
                            if (snap.cpuReadable) {
                                Spacer(Modifier.height(8.dp))
                                Sparkline(
                                    values = samples.mapNotNull { it.cpuUsagePercent }.takeLast(60),
                                    modifier = Modifier.fillMaxWidth().height(78.dp),
                                    maxValue = 100f
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (cpuPercent == null) "Waiting for a second sample to compute a delta."
                                    else "Aggregate time across " + snap.cpuCores.size + " logical cores. Instantaneous, not a benchmark.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Android blocks /proc/stat for apps on this device, so aggregate CPU time cannot be read without a shell. No percentage is invented; memory, thermal and traffic metrics above remain live.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricBar(
                                "Memory used",
                                formatBytes(snap.ramUsedBytes) + " / " + formatBytes(snap.ramTotalBytes),
                                if (snap.ramTotalBytes > 0) snap.ramUsedBytes.toFloat() / snap.ramTotalBytes else 0f
                            )
                            MetricBar(
                                "Data partition",
                                formatBytes(snap.storageUsedBytes) + " / " + formatBytes(snap.storageTotalBytes),
                                if (snap.storageTotalBytes > 0) snap.storageUsedBytes.toFloat() / snap.storageTotalBytes else 0f
                            )
                            MetricBar(
                                "Battery",
                                (snap.battery.percent?.toString() ?: "—") + "%" + (snap.battery.powerWatts?.let { " · " + oneDecimal(it) + " W" } ?: ""),
                                (snap.battery.percent ?: 0) / 100f
                            )
                        }
                    }
                }
                item { SectionHeader("CPU cores", subtitle = snap.hardware + " · " + snap.cpuAbi) }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            snap.cpuCores.forEach { core ->
                                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("CPU " + core.index, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(56.dp))
                                    val currentFreq = core.currentFreqMhz
                                    val maxFreq = core.maxFreqMhz
                                    val fraction = if (currentFreq != null && maxFreq != null && maxFreq > 0) currentFreq.toFloat() / maxFreq else 0f
                                    Column(Modifier.weight(1f)) {
                                        Sparkline(
                                            values = listOf(fraction * 100f, fraction * 100f),
                                            maxValue = 100f,
                                            fill = false,
                                            modifier = Modifier.fillMaxWidth().height(9.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        if (currentFreq != null) currentFreq.toString() + " MHz" else "frequency unavailable",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                item { SectionHeader("Thermal & power", subtitle = "From the framework and battery service") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            DetailRow("Thermal status", snap.thermalStatus)
                            DetailRow("Battery status", snap.battery.statusLabel + " · " + snap.battery.pluggedLabel)
                            DetailRow("Temperature", snap.battery.temperatureCelsius?.let { oneDecimal(it) + " °C" } ?: "Not exposed")
                            DetailRow("Voltage", snap.battery.voltageMv?.let { it.toString() + " mV" } ?: "Not exposed")
                            DetailRow("Current", snap.battery.currentMicroAmps?.let { (it / 1000).toString() + " mA" } ?: "Not exposed")
                            DetailRow("Health", snap.battery.healthLabel)
                            DetailRow("Technology", snap.battery.technology ?: "Not exposed")
                            DetailRow("Uptime", formatUptime(snap.uptimeMs))
                            DetailRow("GLES", snap.glEsVersion)
                        }
                    }
                }
                item { SectionHeader("Network now", subtitle = "Kernel interface counters") }
                item {
                    val maxObservedRate = samples.maxOfOrNull { maxOf(it.rxBytesPerSecond, it.txBytesPerSecond) }?.coerceAtLeast(1L) ?: 1L
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            MetricBar("Download", formatRate(snap.rxBytesPerSecond), snap.rxBytesPerSecond.toFloat() / maxObservedRate)
                            Spacer(Modifier.height(10.dp))
                            MetricBar("Upload", formatRate(snap.txBytesPerSecond), snap.txBytesPerSecond.toFloat() / maxObservedRate)
                            Spacer(Modifier.height(10.dp))
                            DetailRow("Transport", snap.dataTransport)
                            DetailRow("Session received", formatBytes(snap.rxTotalBytes))
                            DetailRow("Session sent", formatBytes(snap.txTotalBytes))
                        }
                    }
                }
                item { SectionHeader("Display now") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            DetailRow("Resolution", snap.screenWidthPx.toString() + " × " + snap.screenHeightPx + " px")
                            DetailRow("Refresh", oneDecimal(snap.refreshRateHz) + " Hz")
                            DetailRow("Panel maximum", oneDecimal(snap.maxSupportedRefreshRateHz) + " Hz")
                            DetailRow("Last sample", relativeTime(snap.timestamp))
                        }
                    }
                }
                item {
                    InfoBanner(
                        "Sampling stops when this screen leaves composition. Network rates are derived from interval deltas and can briefly spike after a stall.",
                        tone = BannerTone.INFO
                    )
                }
            }
        }
    }
}

private fun oneDecimal(value: Float): String = (value * 10f).roundToInt().let { if (it % 10 == 0) (it / 10).toString() else (it / 10f).toString() }

private data class PendingDisplayWrite(
    val title: String,
    val target: String,
    val warning: String,
    val execute: suspend () -> String
)

@Composable
fun DisplayLabScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val snapshot by viewModel.snapshot.collectAsState()
    val shizuku by viewModel.shizuku.status.collectAsState()
    val scope = rememberCoroutineScope()
    val capabilities = remember { viewModel.displayCapabilities() }
    var overrides by remember { mutableStateOf<DisplayOverrideState?>(null) }
    var nightMode by remember { mutableStateOf<NightModeStatus?>(null) }
    var loading by remember { mutableStateOf(true) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var widthText by remember { mutableStateOf("") }
    var heightText by remember { mutableStateOf("") }
    var densityText by remember { mutableStateOf("") }
    var nightSelection by remember { mutableStateOf("auto") }
    var pending by remember { mutableStateOf<PendingDisplayWrite?>(null) }
    var executing by remember { mutableStateOf(false) }

    suspend fun reload() {
        loading = true
        error = null
        try {
            val state = viewModel.readDisplayOverrides()
            overrides = state
            state.activeSize?.split("x")?.let { parts ->
                if (parts.size == 2) {
                    widthText = parts[0].trim()
                    heightText = parts[1].trim()
                }
            }
            state.activeDensity?.let { densityText = it.toString() }
            val night = viewModel.readNightMode()
            nightMode = night
            if (night.available && night.mode in setOf("yes", "no", "auto")) nightSelection = night.mode
            if (state.error != null) error = state.error
        } catch (t: Throwable) {
            error = t.message ?: "Unable to read window manager state"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadSnapshot()
        reload()
    }

    SecondaryPage("Display lab", "Panel & window manager", onBack, actions = {
        IconButton(onClick = { scope.launch { reload() } }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh display state")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Measured display state",
                    title = "Resolution, density, night mode.",
                    description = "Window-manager overrides are reversible. Panel modes and HDR remain under the system compositor."
                )
            }
            if (!shizuku.ready) {
                item {
                    InfoBanner(
                        "Display overrides require Shizuku. Current panel facts below are still read natively.",
                        tone = BannerTone.WARNING
                    )
                }
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SettingsBrightness, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Panel as reported", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.weight(1f))
                            if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        }
                        Spacer(Modifier.height(8.dp))
                        DetailRow("Physical mode", capabilities.currentMode ?: "Not exposed")
                        DetailRow("Physical size", capabilities.widthPx.toString() + " × " + capabilities.heightPx + " px")
                        DetailRow("Density", capabilities.densityDpi.toString() + " dpi")
                        DetailRow("Current refresh", oneDecimal(capabilities.currentRefreshRate) + " Hz")
                        DetailRow("Supported refresh", capabilities.supportedRefreshRates.joinToString(", ") { oneDecimal(it) + " Hz" })
                        if (snapshot != null) {
                            DetailRow("App window", (snapshot?.screenWidthPx ?: 0).toString() + " × " + (snapshot?.screenHeightPx ?: 0) + " px (excludes system bars)")
                        }
                    }
                }
            }
            if (overrides?.error != null || error != null) {
                item { InfoBanner(error ?: overrides?.error ?: "", tone = BannerTone.ERROR) }
            }
            if (feedback != null) {
                item { InfoBanner(feedback ?: "", tone = BannerTone.INFO) }
            }
            item { SectionHeader("Window size override", subtitle = "wm size · logical display area") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        DetailRow("Physical", overrides?.physicalSize ?: "—")
                        DetailRow("Override", overrides?.overrideSize ?: "None")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = widthText,
                                onValueChange = { widthText = it.filter(Char::isDigit) },
                                label = { Text("Width") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            )
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = { heightText = it.filter(Char::isDigit) },
                                label = { Text("Height") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = "Apply size",
                                onClick = {
                                    val width = widthText.toIntOrNull()
                                    val height = heightText.toIntOrNull()
                                    if (width == null || height == null || width !in 320..10000 || height !in 320..10000) {
                                        error = "Enter a width and height between 320 and 10000 px"
                                        return@PrimaryButton
                                    }
                                    pending = PendingDisplayWrite(
                                        "Override display size",
                                        width.toString() + " × " + height + " px",
                                        "Apps and the system UI will relayout for this logical size. A reboot or a reset restores the physical size.",
                                    ) {
                                        val result = viewModel.setDisplaySize(width, height)
                                        result.output.ifBlank { if (result.success) "Size command completed" else "Size command failed" }
                                    }
                                },
                                enabled = shizuku.ready && !executing
                            )
                            SecondaryButton(
                                text = "Reset",
                                onClick = {
                                    pending = PendingDisplayWrite(
                                        "Reset display size",
                                        overrides?.physicalSize ?: "Physical size",
                                        "The window manager override is removed. The screen may briefly flicker.",
                                    ) {
                                        val result = viewModel.resetDisplaySize()
                                        result.output.ifBlank { if (result.success) "Size override reset" else "Reset failed" }
                                    }
                                },
                                enabled = shizuku.ready && !executing
                            )
                        }
                    }
                }
            }
            item { SectionHeader("Density override", subtitle = "wm density · scale in dpi") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        DetailRow("Physical density", overrides?.physicalDensity?.toString()?.plus(" dpi") ?: "—")
                        DetailRow("Override density", overrides?.overrideDensity?.toString()?.plus(" dpi") ?: "None")
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = densityText,
                            onValueChange = { densityText = it.filter(Char::isDigit) },
                            label = { Text("Density (dpi)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = "Apply density",
                                onClick = {
                                    val dpi = densityText.toIntOrNull()
                                    if (dpi == null || dpi !in 100..1000) {
                                        error = "Enter a density between 100 and 1000 dpi"
                                        return@PrimaryButton
                                    }
                                    pending = PendingDisplayWrite(
                                        "Override display density",
                                        dpi.toString() + " dpi",
                                        "Every app will re-layout at the new density. Very high values can make some screens unusable until reset.",
                                    ) {
                                        val result = viewModel.setDensity(dpi)
                                        result.output.ifBlank { if (result.success) "Density command completed" else "Density command failed" }
                                    }
                                },
                                enabled = shizuku.ready && !executing
                            )
                            SecondaryButton(
                                text = "Reset density",
                                onClick = {
                                    pending = PendingDisplayWrite(
                                        "Reset display density",
                                        overrides?.physicalDensity?.toString()?.plus(" dpi") ?: "Physical density",
                                        "The density override is removed.",
                                    ) {
                                        val result = viewModel.resetDensity()
                                        result.output.ifBlank { if (result.success) "Density override reset" else "Reset failed" }
                                    }
                                },
                                enabled = shizuku.ready && !executing
                            )
                        }
                    }
                }
            }
            item { SectionHeader("Night mode", subtitle = "cmd uimode night · verified readback") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        DetailRow("Current mode", nightMode?.mode?.replaceFirstChar { it.uppercase() } ?: "Not read")
                        Spacer(Modifier.height(10.dp))
                        SegmentedTabs(
                            options = listOf("Auto", "On", "Off"),
                            selected = when (nightSelection) { "yes" -> 1; "no" -> 2; else -> 0 },
                            onSelect = { nightSelection = listOf("auto", "yes", "no")[it] }
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton(
                            text = "Apply night mode",
                            onClick = {
                                val label = when (nightSelection) { "yes" -> "On"; "no" -> "Off"; else -> "Auto" }
                                pending = PendingDisplayWrite(
                                    "Night mode",
                                    label,
                                    "Night mode changes the global UI mode and may restart some activities.",
                                ) {
                                    val result = viewModel.setNightMode(nightSelection)
                                    if (result.available) "Night mode is now " + result.mode else result.error ?: "Night mode failed"
                                }
                            },
                            enabled = shizuku.ready && !executing
                        )
                        if (nightMode?.error != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(nightMode?.error ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            item { SectionHeader("Refresh & colour", subtitle = "Framework requests and system settings") }
            item {
                val refreshDef = SettingCatalog.find("peak_refresh_rate")
                if (refreshDef != null) {
                    val refreshState = viewModel.settingsState.value[refreshDef.id]
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            DetailRow("Peak refresh request", refreshState?.displayValue ?: "Not loaded")
                            DetailRow("Minimum refresh request", viewModel.settingsState.value[SettingCatalog.find("min_refresh_rate")?.id]?.displayValue ?: "Not loaded")
                            Text(
                                "Supports " + capabilities.supportedRefreshRates.joinToString(", ") { oneDecimal(it) } + " Hz. The panel chooses the actual mode from these requests.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                InfoBanner(
                    "Supported modes come from Display.Mode. Forcing a specific physical mode is not a public framework API; this app only requests refresh bounds and reports what the panel is actually using.",
                    tone = BannerTone.INFO
                )
            }
            item {
                OutlinedButton(
                    onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) } },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Android display settings") }
            }
        }
    }

    val write = pending
    if (write != null) {
        AlertDialog(
            onDismissRequest = { if (!executing) pending = null },
            title = { Text(write.title) },
            text = {
                Column {
                    Text(write.target, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(write.warning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !executing,
                    onClick = {
                        executing = true
                        scope.launch {
                            try {
                                val result = write.execute()
                                feedback = result.lineSequence().firstOrNull() ?: "Command completed"
                                pending = null
                                reload()
                            } catch (t: Throwable) {
                                error = t.message ?: "Display command failed"
                                pending = null
                            } finally {
                                executing = false
                            }
                        }
                    }
                ) { Text("Apply & verify") }
            },
            dismissButton = { TextButton(onClick = { pending = null }, enabled = !executing) { Text("Cancel") } }
        )
    }
}

@Composable
fun AnimationStudioScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val states by viewModel.settingsState.collectAsState()
    val writing by viewModel.writing.collectAsState()
    val context = LocalContext.current
    val definitions = remember { SettingCatalog.byCategory(com.ultimate.model.SettingCategory.ANIMATION) }
    val values = remember { mutableStateMapOf<String, Float>() }
    val initialised = remember { mutableStateOf(false) }
    val loadedStates = states
    LaunchedEffect(loadedStates) {
        if (!initialised.value && definitions.all { loadedStates[it.id] != null }) {
            definitions.forEach { def ->
                values[def.id] = loadedStates[def.id]?.rawValue?.toFloatOrNull() ?: 1f
            }
            initialised.value = true
        }
    }
    var pending by remember { mutableStateOf<Pair<SettingDefinition, String>?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val accent = LocalUltimateAccents.current

    SecondaryPage("Animation studio", "Motion with intent", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Developer animation scales",
                    title = "Speed you can feel.",
                    description = "These are the real global animation scales. The preview below is illustrative; the write itself is verified against Settings.Global."
                )
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Motion preview", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        AnimationPreview(
                            windowScale = values["window_animation_scale"] ?: 1f,
                            transitionScale = values["transition_animation_scale"] ?: 1f,
                            animatorScale = values["animator_duration_scale"] ?: 1f
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Preview only. Android applies the captured scales to system transitions after a verified write.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                    }
                }
            }
            definitions.forEach { definition ->
                item(key = definition.id) {
                    val state = states[definition.id]
                    val local = values[definition.id] ?: 1f
                    val available = state?.isAvailable == true
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(definition.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (available) "Current " + (state?.displayValue ?: "—") else "Not exposed by this firmware",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (available) MaterialTheme.colorScheme.onSurfaceVariant else accent.warning
                                    )
                                }
                                Text(oneDecimal(local) + "×", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(8.dp))
                            Slider(
                                value = local,
                                onValueChange = { values[definition.id] = (it * 10f).roundToInt() / 10f },
                                valueRange = 0f..2f,
                                steps = 19,
                                enabled = available
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0f, 0.5f, 1f, 1.5f).forEach { preset ->
                                    FilterChip(
                                        selected = kotlin.math.abs(local - preset) < 0.01f,
                                        onClick = { values[definition.id] = preset },
                                        label = { Text(if (preset == 0f) "Off" else oneDecimal(preset) + "×") }
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(
                                    onClick = { pending = definition to oneDecimal(local) },
                                    enabled = available && writing == null
                                ) { Text("Apply") }
                            }
                            Text(
                                definition.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (feedback != null) item { InfoBanner(feedback ?: "", tone = BannerTone.INFO) }
            item {
                InfoBanner(
                    "A scale of 0 removes that class of animations. 1× is Android's default. Values above 1× slow motion down. This does not change app-internal animations that ignore system scales.",
                    tone = BannerTone.INFO
                )
            }
            item {
                OutlinedButton(
                    onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Developer options") }
            }
        }
    }

    val pair = pending
    if (pair != null) {
        RiskConfirmationDialog(
            definition = pair.first,
            current = states[pair.first.id]?.displayValue ?: "Not readable",
            target = pair.second + "×",
            onDismiss = { pending = null },
            onConfirm = {
                viewModel.writeSetting(pair.first, pair.second) { result ->
                    pending = null
                    feedback = result.message
                }
            }
        )
    }
}

@Composable
private fun AnimationPreview(windowScale: Float, transitionScale: Float, animatorScale: Float) {
    val scales = listOf(windowScale, transitionScale, animatorScale)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        scales.forEachIndexed { index, scale ->
            val duration = (500 + 900 * scale.coerceIn(0f, 2f)).roundToInt()
            val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "preview" + index)
            val progress by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    animation = androidx.compose.animation.core.tween(duration, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                ),
                label = "bar" + index
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.45f)) {
                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            when (index) { 0 -> "Window"; 1 -> "Transition"; else -> "Animator" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(7.dp))
                        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(42.dp)) {
                            val w = size.width
                            val h = size.height
                            val x = 6.dp.toPx() + (w - 24.dp.toPx() - 12.dp.toPx()) * progress
                            drawRoundRect(
                                color = androidx.compose.ui.graphics.Color(0xFF3B5BA9),
                                topLeft = androidx.compose.ui.geometry.Offset(x, h * 0.25f),
                                size = androidx.compose.ui.geometry.Size(20.dp.toPx(), h * 0.4f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                            )
                        }
                        Text(oneDecimal(scale) + "×", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
}