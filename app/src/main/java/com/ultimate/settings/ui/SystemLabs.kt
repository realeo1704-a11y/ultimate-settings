package com.ultimate.settings.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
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
import com.ultimate.designsystem.SettingRow
import com.ultimate.designsystem.StatTile
import com.ultimate.designsystem.StatusPill
import com.ultimate.designsystem.categoryIcon
import com.ultimate.designsystem.formatBytes
import com.ultimate.designsystem.formatRate
import com.ultimate.designsystem.formatUptime
import com.ultimate.designsystem.percentage
import com.ultimate.designsystem.relativeTime
import com.ultimate.model.AudioStreamState
import com.ultimate.model.SettingCatalog
import com.ultimate.model.SettingCategory
import com.ultimate.model.SettingValueState
import com.ultimate.settings.AppViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PerformanceScreen(viewModel: AppViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val snapshot by viewModel.snapshot.collectAsState()
    val states by viewModel.settingsState.collectAsState()
    val writing by viewModel.writing.collectAsState()
    val shizuku by viewModel.shizuku.status.collectAsState()
    val definitions = remember { SettingCatalog.byCategory(SettingCategory.PERFORMANCE) }
    val scope = rememberCoroutineScope()
    var selectedId by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val accent = LocalUltimateAccents.current

    LaunchedEffect(Unit) { viewModel.loadSnapshot() }

    SecondaryPage("Performance", "Measured headroom", onBack, actions = {
        IconButton(onClick = { scope.launch { viewModel.loadSnapshot() } }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh performance snapshot")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "No benchmark theatre",
                    title = "Where the device stands.",
                    description = "Live RAM, storage, thermal pressure and, where Android exposes it, CPU time. CPU governors and kernel tunables are outside the public framework and are not touched."
                )
            }
            val snap = snapshot
            if (snap == null) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Reading the device…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                val cpuPercent = snap.cpuUsagePercent
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            "CPU",
                            when {
                                !snap.cpuReadable -> "Restricted"
                                cpuPercent == null -> "Sampling"
                                else -> cpuPercent.roundToInt().toString() + "%"
                            },
                            caption = if (!snap.cpuReadable) "kernel blocks /proc/stat" else snap.cpuCores.size.toString() + " logical cores",
                            progress = cpuPercent?.div(100f),
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            "RAM",
                            formatBytes(snap.ramUsedBytes),
                            caption = formatBytes(snap.ramTotalBytes) + " total",
                            progress = percentage(snap.ramUsedBytes, snap.ramTotalBytes),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            "THERMAL",
                            snap.thermalStatus,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            "ARCH",
                            snap.cpuAbi.substringBefore("-"),
                            caption = snap.hardware,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            MetricBar(
                                "CPU utilisation",
                                when {
                                    !snap.cpuReadable -> "Not readable"
                                    cpuPercent == null -> "Sampling"
                                    else -> cpuPercent.roundToInt().toString() + "%"
                                },
                                (cpuPercent ?: 0f) / 100f
                            )
                            Spacer(Modifier.height(14.dp))
                            MetricBar("Memory pressure", percentage(snap.ramUsedBytes, snap.ramTotalBytes).let { (it * 100).roundToInt().toString() + "%" }, percentage(snap.ramUsedBytes, snap.ramTotalBytes))
                            Spacer(Modifier.height(14.dp))
                            MetricBar("Data partition", percentage(snap.storageUsedBytes, snap.storageTotalBytes).let { (it * 100).roundToInt().toString() + "%" }, percentage(snap.storageUsedBytes, snap.storageTotalBytes), tint = accent.warning)
                            Spacer(Modifier.height(14.dp))
                            MetricBar("Battery", (snap.battery.percent?.toString() ?: "—") + "%", (snap.battery.percent ?: 0) / 100f, tint = accent.success)
                        }
                    }
                }
                item { SectionHeader("Logical cores", subtitle = "Current frequency · not an overclock control") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            snap.cpuCores.forEach { core ->
                                val current = core.currentFreqMhz
                                val max = core.maxFreqMhz
                                val fraction = if (current != null && max != null && max > 0) current.toFloat() / max else 0f
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("CPU " + core.index, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(52.dp))
                                    Column(Modifier.weight(1f)) {
                                        MetricBar(
                                            "",
                                            if (current != null) current.toString() + " / " + (max?.toString() ?: "?") + " MHz" else "not readable",
                                            fraction
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item { SectionHeader("Storage & memory") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            DetailRow("Data used", formatBytes(snap.storageUsedBytes))
                            DetailRow("Data free", formatBytes(snap.storageFreeBytes))
                            DetailRow("RAM available", formatBytes(snap.ramAvailableBytes))
                            DetailRow("Uptime", formatUptime(snap.uptimeMs))
                            DetailRow("GLES", snap.glEsVersion)
                            DetailRow("Power save", if (snap.powerSaveMode) "Active" else "Off")
                        }
                    }
                }
                item { SectionHeader("Optimisation controls", subtitle = "Real framework toggles") }
                definitions.forEach { definition ->
                    item(key = definition.id) {
                        val state = states[definition.id]
                        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            SettingRow(
                                title = definition.title,
                                description = definition.description,
                                value = state?.displayValue ?: "Reading…",
                                icon = categoryIcon(definition.category),
                                badge = { if (state != null) StatusPill(if (state.isAvailable) "AVAILABLE" else "UNSUPPORTED") },
                                onClick = { state?.let { selectedId = definition.id } }
                            )
                        }
                    }
                }
                item {
                    InfoBanner(
                        "Android does not expose a generic performance mode. Setting CPU governors, GPU clocks or thermal limits requires root and is not implemented. What you can tune here is verified framework behaviour.",
                        tone = BannerTone.INFO
                    )
                }
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(8.dp)) {
                        TextButton(onClick = { onNavigate("animation") }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Adjust animation scales", modifier = Modifier.weight(1f))
                            Text("Open")
                        }
                        TextButton(onClick = { onNavigate("developer") }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Developer options", modifier = Modifier.weight(1f))
                            Text("Open")
                        }
                        TextButton(onClick = { onNavigate("battery") }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.BatteryFull, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Battery & power", modifier = Modifier.weight(1f))
                            Text("Open")
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Android Developer options") }
            }
        }
    }

    val selected = selectedId?.let { states[it] }
    if (selected != null) {
        SettingEditorSheet(
            state = selected,
            writing = writing == selected.definition.id,
            onDismiss = { selectedId = null },
            onApply = { value ->
                viewModel.writeSetting(selected.definition, value) { if (it.success) selectedId = null }
            },
            onNavigateShizuku = { selectedId = null; onNavigate("shizuku") },
            onNavigateHistory = { selectedId = null; onNavigate("history") }
        )
    }
}

@Composable
fun BatteryScreen(viewModel: AppViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val snapshot by viewModel.snapshot.collectAsState()
    val states by viewModel.settingsState.collectAsState()
    val writing by viewModel.writing.collectAsState()
    val context = LocalContext.current
    val accent = LocalUltimateAccents.current
    val definitions = remember { SettingCatalog.byCategory(SettingCategory.BATTERY) }
    val scope = rememberCoroutineScope()
    var selectedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadSnapshot() }

    SecondaryPage("Battery & power", "What Android reports", onBack, actions = {
        IconButton(onClick = { scope.launch { viewModel.loadSnapshot() } }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh battery snapshot")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Battery service telemetry",
                    title = "Charge, heat, and the real story.",
                    description = "Voltage, current, temperature and health come straight from Android's battery broadcast. No estimated battery life is invented."
                )
            }
            val snap = snapshot
            if (snap == null) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Reading battery service…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                val battery = snap.battery
                item {
                    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.padding(22.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (battery.pluggedLabel != "Unplugged") Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                                    contentDescription = null,
                                    modifier = Modifier.size(34.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        (battery.percent?.toString() ?: "—") + "%",
                                        style = MaterialTheme.typography.displaySmall
                                    )
                                    Text(
                                        battery.statusLabel + " · " + battery.pluggedLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    )
                                }
                                StatusPill(
                                    if (snap.powerSaveMode) "SAVER ON" else "NORMAL",
                                    container = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                MiniFact("Temperature", battery.temperatureCelsius?.let { oneDecimalText(it.toDouble()) + " °C" } ?: "—")
                                MiniFact("Voltage", battery.voltageMv?.let { it.toString() + " mV" } ?: "—")
                                MiniFact("Current", battery.currentMicroAmps?.let { (it / 1000).toString() + " mA" } ?: "—")
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            "POWER",
                            battery.powerWatts?.let { oneDecimalText(it.toDouble()) + " W" } ?: "—",
                            caption = "instant estimate",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            "HEALTH",
                            battery.healthLabel,
                            caption = battery.technology ?: "technology n/a",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            DetailRow("Status", battery.statusLabel)
                            DetailRow("Power source", battery.pluggedLabel)
                            DetailRow("Charge counter", battery.chargeCounterUah?.let { (it / 1000).toString() + " mAh" } ?: "Not exposed")
                            DetailRow("Reported time left", battery.chargeTimeRemainingMs?.let { formatUptime(it) } ?: "Not exposed")
                            DetailRow("Battery saver", if (snap.powerSaveMode) "Active" else "Off")
                            DetailRow("Data partition", formatBytes(snap.storageUsedBytes) + " used")
                        }
                    }
                }
                if (battery.healthLabel != "Good" && battery.healthLabel != "Unknown") {
                    item {
                        InfoBanner(
                            "The framework reports battery health as “" + battery.healthLabel + "”. This is a device-supplied enum, not a diagnosis. For hardware issues contact the manufacturer.",
                            tone = BannerTone.WARNING
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = "Battery saver",
                        onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) } }
                    )
                    SecondaryButton(
                        text = "Usage",
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY)) } }
                    )
                }
            }
            item { SectionHeader("Battery settings", subtitle = "Curated and verified on write") }
            definitions.forEach { definition ->
                item(key = definition.id) {
                    val state = states[definition.id]
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        SettingRow(
                            title = definition.title,
                            description = definition.description,
                            value = state?.displayValue ?: "Reading…",
                            icon = categoryIcon(definition.category),
                            badge = { if (state != null) StatusPill(if (state.isAvailable) "AVAILABLE" else "UNSUPPORTED") },
                            onClick = { state?.let { selectedId = definition.id } }
                        )
                    }
                }
            }
            item {
                InfoBanner(
                    "Android's battery saver is a power-service state. This app opens the official control instead of writing an undocumented key behind your back.",
                    tone = BannerTone.INFO
                )
            }
            item {
                OutlinedButton(
                    onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) } },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Android battery settings") }
            }
        }
    }

    val selected = selectedId?.let { states[it] }
    if (selected != null) {
        SettingEditorSheet(
            state = selected,
            writing = writing == selected.definition.id,
            onDismiss = { selectedId = null },
            onApply = { value -> viewModel.writeSetting(selected.definition, value) { if (it.success) selectedId = null } },
            onNavigateShizuku = { selectedId = null; onNavigate("shizuku") },
            onNavigateHistory = { selectedId = null; onNavigate("history") }
        )
    }
}

@Composable
private fun MiniFact(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f))
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
fun NetworkScreen(viewModel: AppViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val network by viewModel.network.collectAsState()
    val snapshot by viewModel.snapshot.collectAsState()
    val states by viewModel.settingsState.collectAsState()
    val shizuku by viewModel.shizuku.status.collectAsState()
    val writing by viewModel.writing.collectAsState()
    val context = LocalContext.current
    val accent = LocalUltimateAccents.current
    val scope = rememberCoroutineScope()
    var selectedId by remember { mutableStateOf<String?>(null) }
    var wifiTarget by remember { mutableStateOf<Boolean?>(null) }
    var toggling by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val definitions = remember { SettingCatalog.byCategory(SettingCategory.NETWORK) }

    LaunchedEffect(Unit) { viewModel.loadNetwork(); viewModel.loadSnapshot() }

    SecondaryPage("Network", "Connectivity, inspected", onBack, actions = {
        IconButton(onClick = { scope.launch { viewModel.loadNetwork(); viewModel.loadSnapshot() } }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh network state")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Kernel & connectivity service",
                    title = "Every link, accounted for.",
                    description = "Transport, Wi-Fi details, private DNS and interface counters are read live. Changing radios requires Shizuku; the UI says so before acting."
                )
            }
            val net = network
            if (net == null) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Querying connectivity…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                item {
                    Surface(shape = MaterialTheme.shapes.extraLarge, color = if (net.connected) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(Modifier.padding(22.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (net.transport.contains("Wi-Fi", true)) Icons.Rounded.Wifi else Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(if (net.connected) net.transport else "Disconnected", style = MaterialTheme.typography.headlineSmall)
                                    Text(
                                        net.wifiSsid?.let { "Wi-Fi · " + it } ?: net.mobileNetworkOperator ?: "No active transport",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    if (net.connected) "ONLINE" else "OFFLINE",
                                    leadingDot = true,
                                    container = if (net.connected) accent.success.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentColor = if (net.connected) accent.success else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                MiniFact("Wi-Fi", if (net.wifiEnabled) "On" else "Off")
                                MiniFact("Airplane", if (net.airplaneMode) "On" else "Off")
                                MiniFact("VPN", if (net.vpnActive) "Active" else "Off")
                                MiniFact("NFC", if (net.nfcEnabled) "On" else "Off")
                            }
                        }
                    }
                }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            DetailRow("Active transport", net.transport)
                            val ssid = net.wifiSsid
                            if (ssid != null) {
                                DetailRow("Wi-Fi SSID", ssid)
                                DetailRow("Frequency", net.wifiFrequencyMhz?.let { it.toString() + " MHz" } ?: "Not exposed")
                                DetailRow("Link speed", net.wifiLinkSpeedMbps?.let { it.toString() + " Mbps" } ?: "Not exposed")
                            }
                            val mobileType = net.mobileDataType
                            if (mobileType != null) {
                                DetailRow("Mobile data", mobileType)
                                DetailRow("Operator", net.mobileNetworkOperator ?: "Not exposed")
                            }
                            DetailRow("Private DNS", if (net.privateDnsActive) net.privateDnsHost ?: "Active" else "Off")
                            DetailRow("Hotspot", when (net.hotspotActive) { true -> "Active"; false -> "Off"; null -> "Not readable" })
                            DetailRow("Bluetooth", if (net.bluetoothEnabled) net.bluetoothName ?: "On" else "Off")
                            DetailRow("GPS", if (net.gpsEnabled) "On" else "Off")
                            DetailRow("UWB hardware", if (net.uwbSupported) "Present" else "Not present")
                            DetailRow("Session traffic", formatBytes(net.rxBytes) + " in · " + formatBytes(net.txBytes) + " out")
                        }
                    }
                }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Live throughput", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            if (snapshot != null) {
                                val maxRate = maxOf(snapshot!!.rxBytesPerSecond, snapshot!!.txBytesPerSecond).coerceAtLeast(1L)
                                MetricBar("Download", formatRate(snapshot!!.rxBytesPerSecond), snapshot!!.rxBytesPerSecond.toFloat() / maxRate)
                                Spacer(Modifier.height(10.dp))
                                MetricBar("Upload", formatRate(snapshot!!.txBytesPerSecond), snapshot!!.txBytesPerSecond.toFloat() / maxRate)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Active interface counters · sampled " + relativeTime(snapshot!!.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text("Snapshot not available yet.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                item { SectionHeader("Radio controls", subtitle = "Only actions with a real framework path") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Wi-Fi radio", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (shizuku.ready) "svc wifi through Shizuku" else "Shizuku required to toggle",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { wifiTarget = !net.wifiEnabled }, enabled = shizuku.ready && !toggling) {
                                    Text(if (net.wifiEnabled) "Turn off" else "Turn on")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Disabling Wi-Fi also disconnects any current Wi-Fi network. Mobile data is unaffected.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (feedback != null) item { InfoBanner(feedback ?: "", tone = BannerTone.INFO) }
            }
            item { SectionHeader("Network settings", subtitle = "Wi-Fi, DNS and tethering keys") }
            definitions.forEach { definition ->
                item(key = definition.id) {
                    val state = states[definition.id]
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        SettingRow(
                            title = definition.title,
                            description = definition.description,
                            value = state?.displayValue ?: "Reading…",
                            icon = categoryIcon(definition.category),
                            badge = { if (state != null) StatusPill(if (state.isAvailable) "AVAILABLE" else "UNSUPPORTED") },
                            onClick = { state?.let { selectedId = definition.id } }
                        )
                    }
                }
            }
            item {
                val dns = remember { viewModel.networkDns() }
                if (!dns.isNullOrBlank()) {
                    InfoBanner("Resolver information (from system properties)\n" + dns, tone = BannerTone.INFO)
                }
            }
            item {
                OutlinedButton(
                    onClick = {
                        val intent = if (android.os.Build.VERSION.SDK_INT >= 29) Intent("android.settings.NETWORK_PROVIDER_SETTINGS") else Intent(Settings.ACTION_WIRELESS_SETTINGS)
                        runCatching { context.startActivity(intent) }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Internet settings") }
            }
        }
    }

    val target = wifiTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { wifiTarget = null },
            title = { Text(if (target) "Turn Wi-Fi on?" else "Turn Wi-Fi off?") },
            text = {
                Column {
                    Text("The command runs as “svc wifi " + (if (target) "enable" else "disable") + "” through the Shizuku shell identity.")
                    Spacer(Modifier.height(8.dp))
                    Text("Interface counters will reset when the radio reconnects. Some apps may lose their connection.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(enabled = !toggling, onClick = {
                    toggling = true
                    scope.launch {
                        try {
                            val result = viewModel.toggleWifi(target)
                            feedback = result.output.ifBlank { if (result.success) "Wi-Fi command completed" else "Wi-Fi command failed" }
                            wifiTarget = null
                            viewModel.loadNetwork()
                            viewModel.loadSnapshot()
                        } catch (t: Throwable) {
                            feedback = t.message ?: "Wi-Fi toggle failed"
                            wifiTarget = null
                        } finally {
                            toggling = false
                        }
                    }
                }) { Text(if (target) "Turn on" else "Turn off") }
            },
            dismissButton = { TextButton(onClick = { wifiTarget = null }) { Text("Cancel") } }
        )
    }

    val selected = selectedId?.let { states[it] }
    if (selected != null) {
        SettingEditorSheet(
            state = selected,
            writing = writing == selected.definition.id,
            onDismiss = { selectedId = null },
            onApply = { value -> viewModel.writeSetting(selected.definition, value) { if (it.success) selectedId = null } },
            onNavigateShizuku = { selectedId = null; onNavigate("shizuku") },
            onNavigateHistory = { selectedId = null; onNavigate("history") }
        )
    }
}

@Composable
fun AudioScreen(viewModel: AppViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val streams by viewModel.audioStreams.collectAsState()
    val states by viewModel.settingsState.collectAsState()
    val writing by viewModel.writing.collectAsState()
    val context = LocalContext.current
    val accent = LocalUltimateAccents.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val sliders = remember { mutableStateMapOf<Int, Float>() }
    var selectedId by remember { mutableStateOf<String?>(null) }
    val definitions = remember { SettingCatalog.byCategory(SettingCategory.AUDIO) }

    LaunchedEffect(Unit) { viewModel.loadAudio() }
    LaunchedEffect(streams) {
        streams.forEach { stream ->
            if (!sliders.containsKey(stream.streamType)) sliders[stream.streamType] = stream.current.toFloat()
        }
    }

    SecondaryPage("Audio", "Real audio streams", onBack, actions = {
        IconButton(onClick = { viewModel.loadAudio() }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh audio streams")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "AudioManager streams",
                    title = "Volume that actually moves.",
                    description = "Each slider maps to an AudioManager stream and writes through the system audio service. Hardware effects remain the responsibility of the audio HAL."
                )
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        DetailRow("Output devices", viewModel.audioDevices().joinToString(", ").ifBlank { "No active output reported" })
                        DetailRow("Do Not Disturb", viewModel.dndLabel())
                        DetailRow(
                            "Ringer mode",
                            when (audioManager.ringerMode) {
                                AudioManager.RINGER_MODE_SILENT -> "Silent"
                                AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                                AudioManager.RINGER_MODE_NORMAL -> "Normal"
                                else -> "Unknown"
                            }
                        )
                    }
                }
            }
            if (streams.isEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Reading audio streams…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            streams.forEach { stream ->
                item(key = stream.streamType) {
                    AudioStreamCard(
                        stream = stream,
                        localValue = sliders[stream.streamType] ?: stream.current.toFloat(),
                        onValueChange = { sliders[stream.streamType] = it },
                        onValueChangeFinished = {
                            viewModel.setVolume(stream.streamType, (sliders[stream.streamType] ?: stream.current.toFloat()).roundToInt())
                        }
                    )
                }
            }
            item {
                InfoBanner(
                    "Volume changes are applied immediately by AudioManager. This app does not fake an equalizer or spatial-audio engine; those require vendor DSP APIs that are not public.",
                    tone = BannerTone.INFO
                )
            }
            item { SectionHeader("Audio settings", subtitle = "Accessibility and haptics") }
            definitions.forEach { definition ->
                item(key = definition.id) {
                    val state = states[definition.id]
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        SettingRow(
                            title = definition.title,
                            description = definition.description,
                            value = state?.displayValue ?: "Reading…",
                            icon = categoryIcon(definition.category),
                            badge = { if (state != null) StatusPill(if (state.isAvailable) "AVAILABLE" else "UNSUPPORTED") },
                            onClick = { state?.let { selectedId = definition.id } }
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = "Sound settings",
                        onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) } }
                    )
                    SecondaryButton(
                        text = "DND settings",
                        onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) } }
                    )
                }
            }
        }
    }

    val selected = selectedId?.let { states[it] }
    if (selected != null) {
        SettingEditorSheet(
            state = selected,
            writing = writing == selected.definition.id,
            onDismiss = { selectedId = null },
            onApply = { value -> viewModel.writeSetting(selected.definition, value) { if (it.success) selectedId = null } },
            onNavigateShizuku = { selectedId = null; onNavigate("shizuku") },
            onNavigateHistory = { selectedId = null; onNavigate("history") }
        )
    }
}

@Composable
private fun AudioStreamCard(
    stream: AudioStreamState,
    localValue: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    val accent = LocalUltimateAccents.current
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (localValue <= stream.min.toFloat()) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (localValue <= stream.min.toFloat()) accent.warning else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(stream.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Stream " + stream.streamType + " · " + stream.current + " of " + stream.max + if (stream.muted) " · muted" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    ((localValue - stream.min) / (stream.max - stream.min).coerceAtLeast(1)).times(100).roundToInt().toString() + "%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(4.dp))
            Slider(
                value = localValue.coerceIn(stream.min.toFloat(), stream.max.toFloat()),
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = stream.min.toFloat()..stream.max.toFloat(),
                steps = (stream.max - stream.min - 1).coerceAtLeast(0)
            )
            Row {
                Text(stream.min.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text(stream.max.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
private fun oneDecimalText(value: Double): String = String.format(Locale.US, "%.1f", value)