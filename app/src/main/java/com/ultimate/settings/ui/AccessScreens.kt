package com.ultimate.settings.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultimate.designsystem.BannerTone
import com.ultimate.designsystem.DetailRow
import com.ultimate.designsystem.InfoBanner
import com.ultimate.designsystem.LocalUltimateAccents
import com.ultimate.designsystem.PrimaryButton
import com.ultimate.designsystem.ScreenIntro
import com.ultimate.designsystem.SecondaryButton
import com.ultimate.designsystem.SectionHeader
import com.ultimate.designsystem.StatusPill
import com.ultimate.designsystem.formatDuration
import com.ultimate.designsystem.relativeTime
import com.ultimate.settings.AppViewModel
import com.ultimate.settings.BuildConfig

fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun ShizukuScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val shizuku by viewModel.shizuku.status.collectAsState()
    val operations by viewModel.operations.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val accents = LocalUltimateAccents.current
    var testOutput by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    val ready = shizuku.ready
    var secureGranted by remember {
        mutableStateOf(
            context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var systemGranted by remember { mutableStateOf(Settings.System.canWrite(context)) }
    val adbGranted = secureGranted && systemGranted
    val adbPartial = secureGranted || systemGranted
    val grantCommand = "adb shell pm grant com.ultimate.settings android.permission.WRITE_SECURE_SETTINGS\n" +
        "adb shell appops set com.ultimate.settings android:write_settings allow"

    SecondaryPage("Access & permissions", "ADB grant or Shizuku", onBack, actions = {
        IconButton(onClick = { viewModel.refreshShizuku() }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh status")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = if (ready) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(Modifier.padding(22.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                                contentDescription = null,
                                tint = if (ready) accents.success else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                if (ready) "Shizuku connected"
                                else if (secureGranted) "Shizuku optional"
                                else "Shizuku not connected",
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusPill(
                                if (ready) "READY" else if (secureGranted) "OPTIONAL" else "SETUP",
                                container = if (ready) accents.success.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentColor = if (ready) accents.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            when {
                                ready -> "Privileged shell active · UID " + (shizuku.serverUid ?: 2000) +
                                    " · Shizuku " + (shizuku.managerVersion ?: shizuku.version?.toString() ?: "connected")
                                secureGranted -> "Direct settings writes are already active. Start Shizuku only for app and shell control."
                                else -> shizuku.headline
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Shizuku runs a privileged shell with the ADB identity through Android's binder. No root, no persistent daemon started by this app.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(16.dp))
                        when {
                            !shizuku.managerInstalled -> {
                                PrimaryButton(
                                    text = "Install Shizuku",
                                    onClick = { openUrl(context, "https://shizuku.rikka.app/") },
                                    icon = Icons.Rounded.OpenInNew
                                )
                            }
                            !shizuku.binderAvailable -> {
                                PrimaryButton(
                                    text = "Check again",
                                    onClick = { viewModel.refreshShizuku() },
                                    icon = Icons.Rounded.Refresh
                                )
                                Spacer(Modifier.height(8.dp))
                                SecondaryButton(
                                    text = "Open Shizuku",
                                    onClick = {
                                        val intent = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                                        if (intent != null) context.startActivity(intent)
                                        else openUrl(context, "https://shizuku.rikka.app/guide/setup/")
                                    },
                                    icon = Icons.Rounded.OpenInNew
                                )
                            }
                            !shizuku.permissionGranted -> {
                                PrimaryButton(
                                    text = "Request permission",
                                    onClick = { viewModel.requestShizuku() },
                                    icon = Icons.Rounded.LockOpen
                                )
                            }
                            !shizuku.serviceConnected -> {
                                Text(
                                    "Shizuku is running. Start this app's privileged service to finish — one tap, inside this app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                PrimaryButton(
                                    text = "Start shell service",
                                    onClick = { viewModel.connectShizuku() },
                                    icon = Icons.Rounded.Terminal
                                )
                            }
                            else -> {
                                PrimaryButton(
                                    text = if (testing) "Testing privileged shell…" else "Verify with id",
                                    onClick = {
                                        testing = true
                                        viewModel.executeCommand("id") { success, output ->
                                            testing = false
                                            testOutput = "exit " + (if (success) "0" else "1") + "\n" + output
                                        }
                                    },
                                    enabled = !testing,
                                    icon = Icons.Rounded.Terminal
                                )
                            }
                        }
                    }
                }
            }
            item { SectionHeader("Two access paths", subtitle = "Pick whichever fits your setup") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("One-time ADB grant", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(
                                if (adbGranted) "GRANTED" else if (adbPartial) "PARTIAL" else "NOT SET",
                                container = if (adbGranted) accents.success.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentColor = if (adbGranted) accents.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Unlocks Settings.System, Global and Secure writes directly. No Shizuku and no root. It stays granted until you uninstall the app or revoke it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                            Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    grantCommand,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { clipboard.setText(AnnotatedString(grantCommand)) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy ADB command", modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Run both lines from a PC with USB debugging enabled, then tap Recheck. This does not unlock app control or shell commands — Shizuku covers those.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(
                            text = if (adbPartial) "Recheck access" else "I ran it — recheck",
                            onClick = {
                                secureGranted = context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
                                systemGranted = Settings.System.canWrite(context)
                                viewModel.refreshAll()
                            },
                            icon = Icons.Rounded.Refresh
                        )
                    }
                }
            }
            if (!ready) {
                item {
                    SetupSteps(shizuku.managerInstalled, shizuku.binderAvailable)
                }
            }
            item { SectionHeader("Binder state", subtitle = "Live values from Shizuku API") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        DetailRow("Manager installed", if (shizuku.managerInstalled) "Yes" else "No")
                        DetailRow("Manager version", shizuku.managerVersion ?: "—")
                        DetailRow("Binder alive", if (shizuku.binderAvailable) "Yes" else "No")
                        DetailRow("Permission", if (shizuku.permissionGranted) "Granted" else "Not granted")
                        DetailRow("User service", if (shizuku.serviceConnected) "Connected" else "Disconnected")
                        DetailRow("Shizuku version", shizuku.version?.toString() ?: "—")
                        DetailRow("Patch version", shizuku.patchVersion?.toString() ?: "—")
                        DetailRow("Server UID", shizuku.serverUid?.toString() ?: "—")
                        DetailRow("Pre-v11 protocol", if (shizuku.preV11) "Yes" else "No")
                        DetailRow("Last checked", if (shizuku.lastCheckedAt > 0) relativeTime(shizuku.lastCheckedAt) else "Never")
                        if (shizuku.lastError != null) {
                            Spacer(Modifier.height(8.dp))
                            InfoBanner(shizuku.lastError ?: "", tone = BannerTone.WARNING)
                        }
                    }
                }
            }
            item { SectionHeader("What unlocks", subtitle = "Each capability is enforced by Android") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CapabilityRow("Protected namespace writes", "Settings.Global & Settings.Secure", secureGranted)
                        CapabilityRow("Verified framework writes", if (adbPartial) "Direct permission, read back after every write" else "Written through the ADB shell identity", adbPartial || ready)
                        CapabilityRow("Package state", "Enable, disable and force-stop apps", ready)
                        CapabilityRow("Display overrides", "wm size, wm density and night mode", ready)
                        CapabilityRow("Radio commands", "svc wifi and shell tooling", ready)
                    }
                }
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Shell audit", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.weight(1f))
                            Text(operations.size.toString() + " entries", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        if (operations.isEmpty()) {
                            Text(
                                "Commands executed through Shizuku appear here with exit code and duration. Nothing is hidden.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            operations.take(12).forEachIndexed { index, operation ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
                                    Icon(
                                        if (operation.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (operation.success) accents.success else accents.danger,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            operation.command,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            "exit " + operation.exitCode + " · " + formatDuration(operation.durationMs) + " · " + relativeTime(operation.timestamp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (operation.message != null) {
                                            Text(operation.message ?: "", style = MaterialTheme.typography.labelSmall, color = accents.danger)
                                        }
                                    }
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(operation.command)) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy command", modifier = Modifier.size(15.dp))
                                    }
                                }
                                if (index < operations.take(12).size - 1) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                }
                            }
                        }
                    }
                }
            }
            item {
                InfoBanner(
                    "Security: this app never bundles a su binary and never silently starts Shizuku. You remain in control of the ADB grant and can revoke it at any time.",
                    tone = BannerTone.INFO
                )
            }
            item {
                TextButton(onClick = { openUrl(context, "https://shizuku.rikka.app/guide/setup/") }) {
                    Text("Official Shizuku setup guide")
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                }
            }
        }
    }

    if (testOutput != null) {
        AlertDialog(
            onDismissRequest = { testOutput = null },
            title = { Text("Privileged shell") },
            text = {
                Text(testOutput ?: "", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            },
            confirmButton = { TextButton(onClick = { testOutput = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun CapabilityRow(title: String, subtitle: String, available: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (available) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = if (available) LocalUltimateAccents.current.success else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            if (available) "Unlocked" else "Locked",
            style = MaterialTheme.typography.labelSmall,
            color = if (available) LocalUltimateAccents.current.success else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SetupSteps(installed: Boolean, binder: Boolean) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(18.dp)) {
            Text("Set up in three steps", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            SetupStep("1", if (installed) "Shizuku is installed" else "Install Shizuku from its official site or Play Store")
            SetupStep("2", if (binder) "Shizuku is running" else "Start Shizuku using Wireless debugging or ADB")
            SetupStep("3", "Return here and grant access, then connect the shell service")
            Spacer(Modifier.height(10.dp))
            Text(
                "Android 11+ can start Shizuku from Wireless debugging without a PC. Some OEMs still require one-time ADB.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SetupStep(number: String, text: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
            Text(
                number,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ScannerScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val report by viewModel.scanReport.collectAsState()
    val scanning by viewModel.scanning.collectAsState()
    val progress by viewModel.scanProgress.collectAsState()
    val shizuku by viewModel.shizuku.status.collectAsState()
    val accents = LocalUltimateAccents.current

    SecondaryPage("Firmware scanner", "Device intelligence", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Honest discovery",
                    title = "What this firmware actually exposes.",
                    description = "A live audit of the settings providers, curated coverage and the special access this build can use."
                )
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            if (report == null) "No scan yet" else "Last scan " + relativeTime(report!!.timestamp),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            if (shizuku.ready) "Privileged reads are available. The scan can inspect protected namespaces."
                            else "Standard reads are available. Connect Shizuku or grant ADB write access for protected namespaces.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                        if (scanning) {
                            Spacer(Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { progress.first.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                progress.second + " · " + (progress.first * 100).toInt() + "%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        PrimaryButton(
                            text = if (scanning) "Scanning…" else if (report == null) "Run firmware scan" else "Rescan device",
                            onClick = { viewModel.runScan() },
                            enabled = !scanning,
                            icon = Icons.Rounded.Insights
                        )
                    }
                }
            }
            val result = report
            if (result != null) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ScanStat("Discovered", result.discoveredTotal.toString(), "keys exposed", Modifier.weight(1f))
                        ScanStat("Readable", result.readableTotal.toString(), "by this access", Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ScanStat("Curated", result.curatedAvailable.toString(), "of " + result.curatedTotal + " available", Modifier.weight(1f))
                        ScanStat("Writable", result.curatedWritable.toString(), "verified-capable", Modifier.weight(1f))
                    }
                }
                item {
                    InfoBanner(
                        "The scanner counts keys exposed by this device. It does not enumerate secret or redacted values. Scan time: " + formatDuration(result.durationMs) + ".",
                        tone = BannerTone.INFO
                    )
                }
                item { SectionHeader("Namespaces", subtitle = "Provider-by-provider coverage") }
                items(result.namespaces) { namespace ->
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(namespace.namespace.label, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.weight(1f))
                                StatusPill(namespace.readable.toString() + " readable")
                            }
                            Spacer(Modifier.height(8.dp))
                            DetailRow("Discovered", namespace.discovered.toString())
                            DetailRow("Readable now", namespace.readable.toString())
                            DetailRow("Curated writable", namespace.curatedWritable.toString())
                            DetailRow("Curated read-only", namespace.curatedReadOnly.toString())
                            if (namespace.sampleKeys.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    namespace.sampleKeys.take(6).joinToString("  ·  "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item { SectionHeader("Access on this device") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            DetailRow("Shizuku binder", if (result.shizukuAvailable) "Available" else "Not running")
                            DetailRow("Shizuku permission", if (result.shizukuPermission) "Granted" else "Not granted")
                            DetailRow("Root binary", if (result.rootAvailable) "Detected" else "Not detected")
                            DetailRow("Android", result.device.androidRelease + " · SDK " + result.device.sdkInt)
                            DetailRow("Firmware", result.device.oemSkin.label)
                            DetailRow("Security patch", result.device.securityPatch)
                            if (result.specialAccessSummary.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                result.specialAccessSummary.forEach { line ->
                                    Text("• " + line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = accents.warning, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("What a scan cannot do", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Android does not publish every OEM key, and some protected values are redacted even through ADB. Those are reported as unavailable; this app never substitutes a guessed value.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanStat(label: String, value: String, caption: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(15.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AboutScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val device by viewModel.device.collectAsState()
    val context = LocalContext.current
    SecondaryPage("About", "Ultimate Settings", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            "US",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Ultimate Settings", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Version " + BuildConfig.VERSION_NAME + " · Android control center",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                Text(
                    "A precise, transparent control surface for the Android settings you already own. Built with Kotlin, Jetpack Compose and Material 3 Expressive.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            item { SectionHeader("Device") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        DetailRow("Device", device?.displayName ?: "Reading…")
                        DetailRow("Model", device?.model ?: "—")
                        DetailRow("Device codename", device?.device ?: "—")
                        DetailRow("Android", (device?.androidRelease ?: "—") + " · SDK " + (device?.sdkInt?.toString() ?: "—"))
                        DetailRow("Firmware family", device?.oemSkin?.label ?: "—")
                        DetailRow("Security patch", device?.securityPatch ?: "—")
                        DetailRow("ABIs", device?.supportedAbis?.joinToString(", ") ?: "—")
                        DetailRow("Resolution", (device?.displayWidthPx?.toString() ?: "—") + " × " + (device?.displayHeightPx?.toString() ?: "—") + " px")
                        DetailRow("Density", (device?.displayDensityDpi?.toString() ?: "—") + " dpi")
                    }
                }
            }
            item { SectionHeader("Design principles") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Principle("Real data only", "Every label is backed by a framework read, a package query or a verified command result.")
                        Principle("Writes are verified", "A successful shell exit is not enough. The provider is read again and the captured value is compared.")
                        Principle("Reversible by default", "Successful changes store their previous value so History can restore it.")
                        Principle("Risk is visible", "Access tier, firmware availability and risk classification are shown before applying.")
                        Principle("No silent privilege", "Shizuku is optional, user-installed and never bundled. Root is detected, not exploited.")
                    }
                }
            }
            item { SectionHeader("Limitations") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Limitation("Firmware variance", "OEMs may hide, rename or protect framework keys. Unavailable keys are shown as unavailable.")
                        Limitation("No universal root", "This app does not root the device, flash partitions or bypass verified boot.")
                        Limitation("Shizuku dependency", "Package management, display overrides and shell commands require Shizuku. Protected namespace writes also accept a one-time WRITE_SECURE_SETTINGS grant.")
                        Limitation("WorkManager cadence", "Automation is evaluated at Android's discretion, at best roughly every 15 minutes. It is not a real-time daemon.")
                        Limitation("Notification contents", "Notification access must be granted manually. Contents stay in memory and are never uploaded.")
                    }
                }
            }
            item { SectionHeader("Credits & links") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(8.dp)) {
                        LinkButton("Shizuku by Rikka", "https://shizuku.rikka.app/", context)
                        LinkButton("Android settings documentation", "https://developer.android.com/reference/android/provider/Settings", context)
                        LinkButton("Material 3 Expressive", "https://m3.material.io/", context)
                        HorizontalDivider(Modifier.padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Column(Modifier.padding(12.dp)) {
                            Text("Privacy", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "No analytics, accounts, ads or remote telemetry. Backups are created only when you ask and stay on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    "Built with care for people who want to understand their device — not just toggle it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LinkButton(title: String, url: String, context: android.content.Context) {
    TextButton(onClick = { openUrl(context, url) }, modifier = Modifier.fillMaxWidth()) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun Principle(title: String, body: String) {
    Row {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)) {
            Box(Modifier.padding(5.dp)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Limitation(title: String, body: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}