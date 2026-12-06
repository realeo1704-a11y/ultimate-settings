package com.ultimate.settings.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ultimate.designsystem.BannerTone
import com.ultimate.designsystem.DetailRow
import com.ultimate.designsystem.EmptyState
import com.ultimate.designsystem.InfoBanner
import com.ultimate.designsystem.LocalUltimateAccents
import com.ultimate.designsystem.PrimaryButton
import com.ultimate.designsystem.ScreenIntro
import com.ultimate.designsystem.SecondaryButton
import com.ultimate.designsystem.SectionHeader
import com.ultimate.designsystem.SettingRow
import com.ultimate.designsystem.StatusPill
import com.ultimate.designsystem.UltimateSheet
import com.ultimate.designsystem.formatBytes
import com.ultimate.designsystem.relativeTime
import com.ultimate.model.InstalledApp
import com.ultimate.model.PermissionKind
import com.ultimate.model.PermissionSummary
import com.ultimate.settings.AppViewModel

@Composable
fun AppManagerScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val state by viewModel.appsState.collectAsState()
    val shizuku by viewModel.shizuku.status.collectAsState()
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) }
    var actionApp by remember { mutableStateOf<InstalledApp?>(null) }
    var pending by remember { mutableStateOf<PendingAppAction?>(null) }
    var working by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var feedbackError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadApps() }

    val apps = state.apps
        .filter { app ->
            (query.isBlank() || app.label.contains(query, true) || app.packageName.contains(query, true)) &&
                when (filter) {
                    1 -> !app.isSystem
                    2 -> app.isSystem
                    3 -> !app.isEnabled
                    else -> true
                }
        }
        .sortedWith(compareBy({ it.isSystem }, { it.label.lowercase() }))

    SecondaryPage("App manager", "Packages, under control", onBack, actions = {
        IconButton(onClick = { viewModel.loadApps(force = true) }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Reload packages")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Package manager inventory",
                    title = "Enable, disable, or stop.",
                    description = "Disabling a package uses the package manager through Shizuku and verifies the component state afterwards. Force-stop ends the app's processes immediately."
                )
            }
            if (!shizuku.ready) {
                item { InfoBanner("Without Shizuku, package state can be listed but not changed.", tone = BannerTone.WARNING) }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps or package names") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    singleLine = true
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "User", "System", "Disabled").forEachIndexed { index, label ->
                        FilterChip(selected = filter == index, onClick = { filter = index }, label = { Text(label) })
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallStat("Installed", apps.size.toString(), Modifier.weight(1f))
                    SmallStat("Enabled", apps.count { it.isEnabled }.toString(), Modifier.weight(1f))
                    SmallStat("System", apps.count { it.isSystem }.toString(), Modifier.weight(1f))
                }
            }
            if (feedback != null) {
                item { InfoBanner(feedback ?: "", tone = if (feedbackError) BannerTone.ERROR else BannerTone.INFO) }
            }
            if (state.loading && apps.isEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Enumerating packages…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            state.error?.let { error ->
                item { InfoBanner(error, tone = BannerTone.ERROR) }
            }
            if (!state.loading && apps.isEmpty() && state.error == null) {
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            Text("No matching packages", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            items(apps, key = { it.packageName }) { app ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = { actionApp = app }
                ) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                            Box(size = 38.dp) {
                                Text(
                                    app.label.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                app.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(if (app.isEnabled) "ENABLED" else "DISABLED")
                                if (app.isSystem) StatusPill("SYSTEM")
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    actionApp?.let { app ->
        AppActionsSheet(
            app = app,
            shizukuReady = shizuku.ready,
            working = working,
            onDismiss = { if (!working) actionApp = null },
            onToggle = {
                actionApp = null
                pending = PendingAppAction(app, enable = !app.isEnabled)
            },
            onForceStop = {
                actionApp = null
                pending = PendingAppAction(app, enable = null)
            },
            onInfo = {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + app.packageName)))
                }
                actionApp = null
            }
        )
    }

    val action = pending
    if (action != null) {
        val enabling = action.enable
        AlertDialog(
            onDismissRequest = { if (!working) pending = null },
            title = {
                Text(
                    when (enabling) {
                        true -> "Enable " + action.app.label + "?"
                        false -> "Disable " + action.app.label + "?"
                        null -> "Force-stop " + action.app.label + "?"
                    }
                )
            },
            text = {
                Column {
                    Text(action.app.packageName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when (enabling) {
                            true -> "The package will be re-enabled. Apps that depend on it may become available again."
                            false -> if (action.app.isSystem) "This is a system package. Disabling it can break system features, updates or other apps. You may need Shizuku or a factory reset to recover it." else "The app disappears from the launcher until it is re-enabled. Its data is preserved."
                            null -> "All processes for this app are killed. Any unsaved state is lost. The app may restart automatically."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !working && shizuku.ready,
                    onClick = {
                        working = true
                        if (enabling == null) {
                            viewModel.forceStop(action.app) { success, message ->
                                working = false
                                feedback = message
                                feedbackError = !success
                                pending = null
                            }
                        } else {
                            viewModel.setAppEnabled(action.app, enabling) { success, message ->
                                working = false
                                feedback = message
                                feedbackError = !success
                                pending = null
                            }
                        }
                    }
                ) { Text(if (working) "Working…" else "Confirm") }
            },
            dismissButton = { TextButton(onClick = { pending = null }, enabled = !working) { Text("Cancel") } }
        )
    }
}

private data class PendingAppAction(val app: InstalledApp, val enable: Boolean?)

@Composable
private fun Box(size: androidx.compose.ui.unit.Dp, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    androidx.compose.foundation.layout.Box(Modifier.size(size), content = content)
}

@Composable
private fun SmallStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun AppActionsSheet(
    app: InstalledApp,
    shizukuReady: Boolean,
    working: Boolean,
    onDismiss: () -> Unit,
    onToggle: () -> Unit,
    onForceStop: () -> Unit,
    onInfo: () -> Unit
) {
    UltimateSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(app.label, style = MaterialTheme.typography.headlineSmall)
            Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            DetailRow("Version", (app.versionName ?: "—") + " (" + app.versionCode + ")")
            DetailRow("Target SDK", app.targetSdk.toString())
            DetailRow("UID", app.uid.toString())
            DetailRow("APK size", formatBytes(app.apkSizeBytes))
            DetailRow("Updated", relativeTime(app.updatedAt))
            DetailRow("Installer", app.installer ?: "Unknown")
            Spacer(Modifier.height(16.dp))
            if (!shizukuReady) InfoBanner("Shizuku is required to change package state.", tone = BannerTone.WARNING)
            Spacer(Modifier.height(8.dp))
            PrimaryButton(
                text = if (app.isEnabled) "Disable package" else "Enable package",
                enabled = shizukuReady && !working,
                onClick = onToggle
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(text = "App info", onClick = onInfo, enabled = !working)
                SecondaryButton(text = "Force stop", onClick = onForceStop, enabled = shizukuReady && !working)
            }
        }
    }
}

@Composable
fun PrivacyScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val state by viewModel.privacy.collectAsState()
    var writeAccess by remember { mutableStateOf(viewModel.canWriteSettings()) }
    var notifyAccess by remember { mutableStateOf(viewModel.notificationAccess()) }
    var usageAccess by remember { mutableStateOf(viewModel.usageAccess()) }
    var dndAccess by remember { mutableStateOf(viewModel.dndAccess()) }
    var batteryExempt by remember { mutableStateOf(viewModel.batteryOptimizationIgnored()) }
    var refreshKey by remember { mutableStateOf(0) }
    val accent = LocalUltimateAccents.current

    LaunchedEffect(Unit) { viewModel.loadPrivacy() }
    LaunchedEffect(refreshKey) {
        writeAccess = viewModel.canWriteSettings()
        notifyAccess = viewModel.notificationAccess()
        usageAccess = viewModel.usageAccess()
        dndAccess = viewModel.dndAccess()
        batteryExempt = viewModel.batteryOptimizationIgnored()
    }

    fun open(action: String) {
        runCatching { context.startActivity(Intent(action)) }
    }

    SecondaryPage("Privacy center", "Sensors and grants", onBack, actions = {
        IconButton(onClick = { viewModel.loadPrivacy(); refreshKey++ }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh privacy state")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Permissions and high-risk access",
                    title = "Who can see what.",
                    description = "This screen reports permissions held by installed apps. It does not claim to show real-time sensor use; that requires UsageStats and privileged auditing."
                )
            }
            if (state.loading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Inspecting packages and grants…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            state.error?.let { error ->
                item { InfoBanner(error, tone = BannerTone.ERROR) }
            }
            val snap = state.snapshot
            if (snap != null) {
                item { SectionHeader("Sensitive permission holders", subtitle = "Granted, not necessarily in active use") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            val camera = snap.summaries.firstOrNull { it.kind == PermissionKind.CAMERA }
                            val mic = snap.summaries.firstOrNull { it.kind == PermissionKind.MICROPHONE }
                            val location = snap.summaries.firstOrNull { it.kind == PermissionKind.LOCATION }
                            val contacts = snap.summaries.firstOrNull { it.kind == PermissionKind.CONTACTS }
                            SensitiveRow(Icons.Rounded.CameraAlt, "Camera", camera, accent.warning)
                            SensitiveRow(Icons.Rounded.Mic, "Microphone", mic, accent.warning)
                            SensitiveRow(Icons.Rounded.LocationOn, "Location", location, accent.warning)
                            SensitiveRow(Icons.Rounded.Security, "Contacts", contacts, accent.warning)
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            Text(
                                "Camera: " + snap.cameraApps.size + " app(s) · Microphone: " + snap.microphoneApps.size +
                                    " · Location: " + snap.locationApps.size + " · Contacts: " + snap.contactsApps.size,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                item { SectionHeader("Special access", subtitle = "These grants bypass normal app sandboxes") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(8.dp)) {
                            AccessRow("Modify system settings", writeAccess, "Needed for direct Settings writes when Shizuku is unavailable") {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + context.packageName))
                                    )
                                }
                            }
                            AccessRow("Notification listener", notifyAccess, "Reads and dismisses notifications") {
                                open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            }
                            AccessRow("Usage access", usageAccess, "App usage and foreground history") {
                                open(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                            }
                            AccessRow("Do Not Disturb access", dndAccess, "Reads the current DND filter") {
                                open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                            }
                            AccessRow("Battery optimization exemption", batteryExempt, "Not required; the app does not request it automatically") {
                                open(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            }
                        }
                    }
                }
                item { SectionHeader("Background & control surfaces") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            DetailRow("Device administrators", if (snap.administrators.isEmpty()) "None" else snap.administrators.joinToString(", "))
                            DetailRow("Accessibility services", if (snap.accessibilityServices.isEmpty()) "None enabled" else snap.accessibilityServices.joinToString(", "))
                            DetailRow("VPN active", if (snap.vpnActive) "Yes" else "No")
                            DetailRow("Private DNS", snap.privateDnsHost ?: "Off")
                            DetailRow("ADB enabled", if (snap.adbEnabled) "Yes" else "No")
                            DetailRow("Developer settings", if (snap.developmentSettings) "On" else "Off")
                        }
                    }
                }
                if (snap.administrators.isNotEmpty() || snap.accessibilityServices.isNotEmpty()) {
                    item {
                        InfoBanner(
                            "Device administrators and accessibility services can observe or control large parts of the device. Review them periodically and remove anything you do not recognize.",
                            tone = BannerTone.WARNING
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(text = "Privacy dashboard", onClick = { open("android.settings.PRIVACY_SETTINGS") })
                    SecondaryButton(text = "Permission manager", onClick = { runCatching { context.startActivity(Intent("android.settings.MANAGE_PERMISSIONS")) } })
                }
            }
            item {
                OutlinedButton(
                    onClick = { open(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Review accessibility services") }
            }
            item {
                InfoBanner(
                    "No sensor data is recorded here. The app lists permission grants and enabled control surfaces only.",
                    tone = BannerTone.INFO
                )
            }
        }
    }
}

@Composable
private fun SensitiveRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, summary: PermissionSummary?, accent: androidx.compose.ui.graphics.Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (summary?.granted == true) accent else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        if (summary == null) {
            Text("not declared", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            StatusPill(
                if (summary.granted) summary.apps.toString() + " APPS" else "NONE",
                container = if (summary.granted) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = if (summary.granted) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AccessRow(title: String, granted: Boolean, description: String, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            modifier = Modifier.size(19.dp),
            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onOpen) { Text(if (granted) "Manage" else "Grant") }
    }
}
