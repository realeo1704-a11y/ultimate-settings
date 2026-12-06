package com.ultimate.settings.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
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
import com.ultimate.designsystem.SegmentedTabs
import com.ultimate.designsystem.SettingRow
import com.ultimate.designsystem.StatusPill
import com.ultimate.designsystem.categoryIcon
import com.ultimate.designsystem.relativeTime
import com.ultimate.model.NotificationSummary
import com.ultimate.model.SettingCatalog
import com.ultimate.model.SettingCategory
import com.ultimate.settings.AppViewModel

@Composable
fun NotificationsScreen(viewModel: AppViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val active by viewModel.notifications().collectAsState()
    val history by viewModel.notificationHistory().collectAsState()
    val connected by viewModel.notificationConnection().collectAsState()
    val states by viewModel.settingsState.collectAsState()
    val writing by viewModel.writing.collectAsState()
    var access by remember { mutableStateOf(viewModel.notificationAccess()) }
    var showHistory by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    val definitions = remember { SettingCatalog.byCategory(SettingCategory.NOTIFICATIONS) }
    val list = if (showHistory) history else active

    LaunchedEffect(connected) { access = viewModel.notificationAccess() }

    SecondaryPage("Notifications", "Your feed, in memory", onBack, actions = {
        IconButton(onClick = { access = viewModel.notificationAccess() }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Recheck notification access")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Notification listener service",
                    title = "Read what's on the shade.",
                    description = "Titles, text and channels are held in memory only. Nothing is sent anywhere and the history disappears when the process ends."
                )
            }
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (access) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (access) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (access) "Notification access granted" else "Notification access required", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (connected) "Listener connected · " + active.size + " active notification(s)"
                                    else if (access) "Granted, but the listener is not connected. Reopen the app or Android Settings."
                                    else "Grant this app notification-listener access to read and dismiss notifications.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(if (connected) "LIVE" else if (access) "WAITING" else "OFF", leadingDot = connected)
                        }
                        if (!access) {
                            Spacer(Modifier.height(12.dp))
                            PrimaryButton(
                                text = "Open notification access",
                                onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }
                            )
                        }
                    }
                }
            }
            item {
                SegmentedTabs(
                    options = listOf("Active (" + active.size + ")", "History (" + history.size + ")"),
                    selected = if (showHistory) 1 else 0,
                    onSelect = { showHistory = it == 1 }
                )
            }
            if (!access) {
                item {
                    InfoBanner(
                        "Android grants notification access through a dedicated system screen. This app cannot grant it to itself, and no workaround is attempted.",
                        tone = BannerTone.INFO
                    )
                }
            } else if (list.isEmpty()) {
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            Text(if (showHistory) "No notifications seen yet" else "No active notifications", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (showHistory) "New notifications will appear here while the listener is connected." else "The shade is clear.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(list.size, key = { index -> list[index].key.ifBlank { list[index].packageName + list[index].postedAt + index } }) { index ->
                    val item = list[index]
                    NotificationCard(
                        summary = item,
                        history = showHistory,
                        onDismiss = { if (!item.key.isBlank()) viewModel.cancelNotification(item.key) }
                    )
                }
            }
            if (showHistory && history.isNotEmpty()) {
                item {
                    TextButton(onClick = { viewModel.clearNotificationHistory() }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clear in-memory history")
                    }
                }
            }
            item { SectionHeader("Notification settings", subtitle = "Curated framework keys") }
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
                    "Dismissing a notification sends cancelNotification through the listener service. Ongoing and system-pinned notifications cannot be dismissed by design.",
                    tone = BannerTone.INFO
                )
            }
            item {
                OutlinedButton(
                    onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) } },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Android notification settings") }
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
private fun NotificationCard(summary: NotificationSummary, history: Boolean, onDismiss: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        summary.appLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (summary.ongoing) {
                        Spacer(Modifier.width(6.dp))
                        StatusPill("ONGOING")
                    }
                }
                val title = summary.title
                if (!title.isNullOrBlank()) {
                    Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                }
                val text = summary.text
                if (!text.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    relativeTime(summary.postedAt) + (summary.channelName?.let { " · " + it } ?: summary.channelId?.let { " · " + it } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
            if (!history && summary.clearable && summary.key.isNotBlank()) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss notification", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun DeveloperScreen(viewModel: AppViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val clip = LocalClipboardManager.current
    val snapshot by viewModel.snapshot.collectAsState()
    val states by viewModel.settingsState.collectAsState()
    val writing by viewModel.writing.collectAsState()
    val shizuku by viewModel.shizuku.status.collectAsState()
    val accent = LocalUltimateAccents.current
    val definitions = remember { SettingCatalog.byCategory(SettingCategory.DEVELOPER) }
    var command by remember { mutableStateOf("settings get global window_animation_scale") }
    var output by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var acknowledged by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadSnapshot() }

    SecondaryPage("Developer lab", "ADB shell, on device", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Privileged, deliberately",
                    title = "The shell is the API.",
                    description = "Shizuku runs commands with the ADB shell identity. No root escalation is attempted, and every command is attributed to you."
                )
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Shizuku shell", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.weight(1f))
                            StatusPill(if (shizuku.ready) "READY" else "NOT CONNECTED", leadingDot = shizuku.ready)
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = command,
                            onValueChange = { command = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Command") },
                            minLines = 2,
                            maxLines = 5,
                            shape = RoundedCornerShape(18.dp),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = acknowledged, onCheckedChange = { acknowledged = it })
                            Text(
                                "I understand this runs with shell privileges and can change system state.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PrimaryButton(
                                text = if (running) "Running…" else "Run",
                                enabled = shizuku.ready && acknowledged && !running && command.isNotBlank(),
                                onClick = {
                                    running = true
                                    output = null
                                    viewModel.executeCommand(command) { success, result ->
                                        output = (if (success) "" else "Command exited non-zero\n") + result
                                        running = false
                                    }
                                }
                            )
                            SecondaryButton(
                                text = "Clear",
                                enabled = !running,
                                onClick = { output = null }
                            )
                            Spacer(Modifier.weight(1f))
                            if (!output.isNullOrBlank()) {
                                IconButton(onClick = { clip.setText(AnnotatedString(output.orEmpty())) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy output")
                                }
                            }
                        }
                        if (!shizuku.ready) {
                            Spacer(Modifier.height(8.dp))
                            InfoBanner("Connect Shizuku before sending commands.", tone = BannerTone.WARNING)
                        }
                    }
                }
            }
            val result = output
            if (result != null) {
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        Column(Modifier.padding(14.dp)) {
                            Text("OUTPUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (result.isBlank()) "(no output)" else result,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            )
                        }
                    }
                }
            }
            item { SectionHeader("Build fingerprint", subtitle = "Read-only") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        DetailRow("Manufacturer", android.os.Build.MANUFACTURER)
                        DetailRow("Model", android.os.Build.MODEL)
                        DetailRow("Device", android.os.Build.DEVICE)
                        DetailRow("Android", android.os.Build.VERSION.RELEASE + " · API " + android.os.Build.VERSION.SDK_INT)
                        DetailRow("Build ID", android.os.Build.ID)
                        DetailRow("ABI", android.os.Build.SUPPORTED_ABIS.joinToString(", "))
                        DetailRow("Kernel", System.getProperty("os.version") ?: "Not readable")
                        if (snapshot != null) DetailRow("Uptime", com.ultimate.designsystem.formatUptime(snapshot!!.uptimeMs))
                    }
                }
            }
            item { SectionHeader("Developer settings", subtitle = "Only keys that exist on this device are enabled") }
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
                OutlinedButton(
                    onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open Developer options") }
            }
            item {
                InfoBanner(
                    "Commands run through Shizuku's binder with UID 2000 (shell), not root. Operations requiring root will fail; that failure is shown rather than bypassed.",
                    tone = BannerTone.INFO
                )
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