package com.ultimate.settings.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ultimate.data.db.ChangeRecordEntity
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
import com.ultimate.designsystem.StatusPill
import com.ultimate.designsystem.UltimateSheet
import com.ultimate.designsystem.relativeTime
import com.ultimate.model.ImportPreview
import com.ultimate.model.SettingCatalog
import com.ultimate.settings.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HistoryBackupScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val history by viewModel.allHistory.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var pendingRestore by remember { mutableStateOf<ChangeRecordEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<ChangeRecordEntity?>(null) }
    var clearing by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var feedbackError by remember { mutableStateOf(false) }
    var backupJson by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<ImportPreview?>(null) }
    var restoreIncluded by remember { mutableStateOf(true) }
    var importing by remember { mutableStateOf(false) }
    val clip = LocalClipboardManager.current

    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val json = backupJson
        if (uri != null && json != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                    }
                    feedback = "Backup saved to the selected document"
                    feedbackError = false
                } catch (t: Throwable) {
                    feedback = t.message ?: "Unable to write the backup file"
                    feedbackError = true
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }
                    if (text == null) {
                        feedback = "The selected file could not be read"
                        feedbackError = true
                    } else {
                        viewModel.parseBackup(text) { parsed, message ->
                            if (parsed == null) {
                                feedback = message
                                feedbackError = true
                            } else {
                                preview = parsed
                                feedback = message
                                feedbackError = false
                            }
                        }
                    }
                } catch (t: Throwable) {
                    feedback = t.message ?: "Unable to read the backup"
                    feedbackError = true
                }
            }
        }
    }

    SecondaryPage("History & backup", "A paper trail", onBack, actions = {
        if (tab == 0 && history.isNotEmpty()) {
            IconButton(onClick = { clearing = true }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Clear history")
            }
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Durable, local records",
                    title = "Every change leaves a trace.",
                    description = "The Room database keeps each attempted write with its verified outcome. Backups are plain JSON documents you choose where to store."
                )
            }
            item {
                SegmentedTabs(
                    options = listOf("History (" + history.size + ")", "Backup"),
                    selected = tab,
                    onSelect = { tab = it }
                )
            }
            if (feedback != null) {
                item { InfoBanner(feedback ?: "", tone = if (feedbackError) BannerTone.ERROR else BannerTone.INFO) }
            }
            if (tab == 0) {
                if (history.isEmpty()) {
                    item {
                        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(8.dp))
                                Text("No changes recorded", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Writes through the explorer, tweaks, presets or automation will be listed here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                items(history, key = { it.id }) { record ->
                    HistoryCard(
                        record = record,
                        canRestore = record.settingId?.let { SettingCatalog.find(it) } != null,
                        onRestore = { pendingRestore = record },
                        onDelete = { pendingDelete = record }
                    )
                }
                if (history.isNotEmpty()) {
                    item {
                        TextButton(onClick = { clearing = true }, modifier = Modifier.fillMaxWidth()) { Text("Clear all history") }
                    }
                }
            } else {
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Create a backup", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Captures every readable curated setting plus your custom presets. Unsupported keys are recorded as skipped.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            PrimaryButton(
                                text = if (creating) "Preparing…" else "Create backup",
                                enabled = !creating,
                                onClick = {
                                    creating = true
                                    viewModel.createBackup { json, message ->
                                        creating = false
                                        backupJson = json
                                        feedback = if (json == null) message else "Backup ready · " + json.length + " characters"
                                        feedbackError = json == null
                                    }
                                }
                            )
                        }
                    }
                }
                val json = backupJson
                if (json != null) {
                    item {
                        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Backup document ready", style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.weight(1f))
                                    StatusPill("JSON")
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    json.take(420) + if (json.length > 420) "…" else "",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    maxLines = 8,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PrimaryButton(text = "Save file", onClick = {
                                        createLauncher.launch("ultimate-settings-" + System.currentTimeMillis() / 1000 + ".json")
                                    })
                                    SecondaryButton(text = "Share", onClick = {
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_TEXT, json)
                                            putExtra(Intent.EXTRA_SUBJECT, "Ultimate Settings backup")
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(send, "Share backup")) }
                                    })
                                    IconButton(onClick = { clip.setText(AnnotatedString(json)) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy JSON")
                                    }
                                }
                            }
                        }
                    }
                }
                item { SectionHeader("Restore", subtitle = "Import a JSON backup created by this app") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "Importing merges custom presets and, optionally, restores compatible settings. Every restore write is verified and recorded in history.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            PrimaryButton(
                                text = "Choose backup file",
                                enabled = !importing,
                                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                            )
                        }
                    }
                }
                item {
                    InfoBanner(
                        "Backups contain readable system-setting values and preset definitions. They do not contain app data, passwords or notification contents. Store the file carefully.",
                        tone = BannerTone.INFO
                    )
                }
            }
        }
    }

    val restore = pendingRestore
    if (restore != null) {
        val definition = restore.settingId?.let { SettingCatalog.find(it) }
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restore previous value?") },
            text = {
                Column {
                    Text(restore.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    DetailRow("Stored value", restore.previousValue ?: "(empty)")
                    DetailRow("Current-recorded value", restore.newValue)
                    val warning = definition?.warning
                    if (warning != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(warning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.restoreHistory(restore) { success, message ->
                        feedback = message
                        feedbackError = !success
                    }
                    pendingRestore = null
                }) { Text("Restore & verify") }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } }
        )
    }

    val delete = pendingDelete
    if (delete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this record?") },
            text = { Text("Only the history entry is removed; the device's current setting is untouched.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteHistory(delete); pendingDelete = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }

    if (clearing) {
        AlertDialog(
            onDismissRequest = { clearing = false },
            title = { Text("Clear all history?") },
            text = { Text("All " + history.size + " change records will be deleted. Current system values are not changed.") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearHistory(); clearing = false; feedback = "History cleared"; feedbackError = false }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { clearing = false }) { Text("Cancel") } }
        )
    }

    val importPreview = preview
    if (importPreview != null) {
        AlertDialog(
            onDismissRequest = { if (!importing) preview = null },
            title = { Text("Review backup") },
            text = {
                Column {
                    Text(importPreview.source.deviceLabel + " · Android " + importPreview.source.androidRelease, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    DetailRow("Compatible settings", importPreview.compatibleSettings.size.toString())
                    DetailRow("Skipped / unsupported", importPreview.skippedSettings.size.toString())
                    DetailRow("Custom presets", importPreview.importedPresets.size.toString())
                    DetailRow("History entries in file", importPreview.source.historyEntries.toString())
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = restoreIncluded, onCheckedChange = { restoreIncluded = it })
                        Text("Restore compatible settings now", style = MaterialTheme.typography.bodySmall)
                    }
                    if (restoreIncluded) {
                        Text(
                            "Values will be written through the same verified path as manual edits. Items unsupported by this device are skipped.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !importing,
                    onClick = {
                        importing = true
                        viewModel.importBackup(importPreview, restoreIncluded) { message ->
                            importing = false
                            preview = null
                            feedback = message
                            feedbackError = false
                        }
                    }
                ) { Text(if (importing) "Importing…" else "Import") }
            },
            dismissButton = { TextButton(onClick = { preview = null }, enabled = !importing) { Text("Cancel") } }
        )
    }
}

@Composable
private fun HistoryCard(
    record: ChangeRecordEntity,
    canRestore: Boolean,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = LocalUltimateAccents.current
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (record.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (record.success) accent.success else accent.danger
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(record.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                    Text(record.namespace.lowercase() + "/" + record.key, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                StatusPill(if (record.success) "VERIFIED" else "FAILED")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                (record.previousValue ?: "(empty)") + "  →  " + record.newValue,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                relativeTime(record.timestamp) + " · " + record.method + (if (record.success) "" else " · " + record.message),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Row {
                if (canRestore) {
                    TextButton(onClick = onRestore) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Restore")
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete history record", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}