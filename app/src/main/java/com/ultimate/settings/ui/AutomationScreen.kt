package com.ultimate.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ultimate.designsystem.BannerTone
import com.ultimate.designsystem.EmptyState
import com.ultimate.designsystem.InfoBanner
import com.ultimate.designsystem.LocalUltimateAccents
import com.ultimate.designsystem.PrimaryButton
import com.ultimate.designsystem.ScreenIntro
import com.ultimate.designsystem.SecondaryButton
import com.ultimate.designsystem.SectionHeader
import com.ultimate.designsystem.StatusPill
import com.ultimate.designsystem.UltimateSheet
import com.ultimate.designsystem.relativeTime
import com.ultimate.model.AutomationActionType
import com.ultimate.model.AutomationConditionType
import com.ultimate.model.AutomationRule
import com.ultimate.model.SettingCatalog
import com.ultimate.model.SettingValueState
import com.ultimate.model.SettingValueType
import com.ultimate.settings.AppViewModel
import java.util.Locale

@Composable
fun AutomationScreen(viewModel: AppViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val rules by viewModel.automationRules.collectAsState()
    val states by viewModel.settingsState.collectAsState()
    val shizuku by viewModel.shizuku.status.collectAsState()
    val accent = LocalUltimateAccents.current
    var editing by remember { mutableStateOf<AutomationRule?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AutomationRule?>(null) }
    var running by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var feedbackError by remember { mutableStateOf(false) }

    SecondaryPage("Automation", "Conditions with receipts", onBack, actions = {
        IconButton(onClick = { creating = true }) {
            Icon(Icons.Rounded.Add, contentDescription = "New automation")
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Evaluated by WorkManager",
                    title = "If this, then that.",
                    description = "Rules are checked about every 15 minutes, the minimum periodic interval Android allows. They do not react instantly to a battery drop."
                )
            }
            if (!shizuku.ready) {
                item { InfoBanner("Setting actions use the same verified write path as manual edits: direct with WRITE_SECURE_SETTINGS, otherwise Shizuku. Wi-Fi switching always needs Shizuku. Actions without access fail honestly.", tone = BannerTone.WARNING) }
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Periodic check", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            StatusPill("SCHEDULED")
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "WorkManager · ~15 minute minimum · opportunistic",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = if (running) "Checking…" else "Run checks now",
                                enabled = !running,
                                onClick = {
                                    running = true
                                    viewModel.runAutomation(manual = true) { message ->
                                        running = false
                                        feedback = message
                                        feedbackError = Regex("(\\d+)\\s+failed")
                                            .find(message)
                                            ?.groupValues
                                            ?.getOrNull(1)
                                            ?.toIntOrNull()
                                            ?.let { it > 0 } == true
                                    }
                                }
                            )
                            SecondaryButton(text = "New rule", onClick = { creating = true })
                        }
                    }
                }
            }
            if (feedback != null) {
                item { InfoBanner(feedback ?: "", tone = if (feedbackError) BannerTone.ERROR else BannerTone.INFO) }
            }
            item { SectionHeader("Your rules", subtitle = rules.size.toString() + " configured") }
            if (rules.isEmpty()) {
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            Text("No automations yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "A rule combines a battery, charging or time condition with a verified action.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(14.dp))
                            PrimaryButton(text = "Create a rule", onClick = { creating = true })
                        }
                    }
                }
            }
            items(rules, key = { it.id }) { rule ->
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(rule.name, style = MaterialTheme.typography.titleMedium)
                                Text(rule.conditionLabel() + " → " + rule.actionLabel(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { enabled -> viewModel.saveAutomation(rule.copy(enabled = enabled)) { _, _ -> } }
                            )
                        }
                        val lastRun = rule.lastRunAt
                        if (lastRun != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Last run " + relativeTime(lastRun) + (rule.lastResult?.let { " · " + it } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { editing = rule }) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Edit")
                            }
                            TextButton(onClick = { deleting = rule }) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Delete")
                            }
                        }
                    }
                }
            }
            item {
                InfoBanner(
                    "Automations can only use catalog settings that are writable on this device. Every action goes through the same verification path as a manual change and appears in history.",
                    tone = BannerTone.INFO
                )
            }
        }
    }

    if (creating || editing != null) {
        AutomationEditor(
            existing = editing,
            states = states,
            onDismiss = { creating = false; editing = null },
            onSave = { rule ->
                viewModel.saveAutomation(rule) { success, message ->
                    feedback = message
                    feedbackError = !success
                    if (success) {
                        creating = false
                        editing = null
                    }
                }
            }
        )
    }

    val toDelete = deleting
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete automation?") },
            text = {
                Text("“" + toDelete.name + "” and its history of last-run results will be removed. This cannot be undone.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAutomation(toDelete)
                    deleting = null
                    feedback = "Automation deleted"
                    feedbackError = false
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AutomationEditor(
    existing: AutomationRule?,
    states: Map<String, SettingValueState>,
    onDismiss: () -> Unit,
    onSave: (AutomationRule) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var condition by remember { mutableStateOf(existing?.conditionType ?: AutomationConditionType.BATTERY_BELOW) }
    var threshold by remember { mutableStateOf((existing?.threshold ?: 20).toString()) }
    var start by remember { mutableStateOf(formatMinute(existing?.startMinute ?: 22 * 60)) }
    var end by remember { mutableStateOf(formatMinute(existing?.endMinute ?: 7 * 60)) }
    var action by remember { mutableStateOf(existing?.actionType ?: AutomationActionType.WIFI_OFF) }
    var settingId by remember { mutableStateOf(existing?.settingId) }
    var actionValue by remember { mutableStateOf(existing?.actionValue.orEmpty()) }
    var validation by remember { mutableStateOf<String?>(null) }
    var settingMenu by remember { mutableStateOf(false) }
    var valueMenu by remember { mutableStateOf(false) }

    val writable = remember(states) {
        SettingCatalog.writableEntries().filter { states[it.id]?.isAvailable == true }
    }
    val selectedDefinition = settingId?.let { SettingCatalog.find(it) }
    val selectedState = selectedDefinition?.let { states[it.id] }
    val canSave = name.isNotBlank() && (! (action == AutomationActionType.SET_SETTING) || (settingId != null && actionValue.isNotBlank()))
    val conditionNeedsThreshold = condition == AutomationConditionType.BATTERY_BELOW || condition == AutomationConditionType.BATTERY_ABOVE
    val conditionNeedsTime = condition == AutomationConditionType.TIME_WINDOW

    fun parsedMinutes(text: String): Int? {
        val parts = text.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    UltimateSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(if (existing == null) "New automation" else "Edit automation", style = MaterialTheme.typography.headlineSmall)
            Text("Runs about every 15 minutes through WorkManager.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Rule name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Text("Condition", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AutomationConditionType.entries.forEach { type ->
                    FilterChip(
                        selected = condition == type,
                        onClick = { condition = type },
                        label = { Text(type.label) }
                    )
                }
            }
            if (conditionNeedsThreshold) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = threshold,
                    onValueChange = { threshold = it.filter(Char::isDigit) },
                    label = { Text("Threshold (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (conditionNeedsTime) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = start,
                        onValueChange = { start = it },
                        label = { Text("From (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = end,
                        onValueChange = { end = it },
                        label = { Text("To (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Action", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AutomationActionType.entries.forEach { type ->
                    FilterChip(
                        selected = action == type,
                        onClick = { action = type },
                        label = { Text(type.label) }
                    )
                }
            }
            if (action == AutomationActionType.SET_SETTING) {
                Spacer(Modifier.height(10.dp))
                Box {
                    OutlinedTextField(
                        value = selectedDefinition?.title ?: "Choose a setting",
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Setting") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        modifier = Modifier.matchParentSize(),
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        onClick = { settingMenu = true }
                    ) {}
                }
                DropdownMenu(
                    expanded = settingMenu,
                    onDismissRequest = { settingMenu = false },
                    modifier = Modifier.heightIn(max = 340.dp)
                ) {
                    writable.forEach { definition ->
                        DropdownMenuItem(
                            text = { Text(definition.title) },
                            onClick = {
                                settingId = definition.id
                                actionValue = states[definition.id]?.rawValue.orEmpty()
                                settingMenu = false
                            }
                        )
                    }
                }
                if (writable.isEmpty()) {
                    Text("No writable settings are available with the current access level.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(10.dp))
                val definition = selectedDefinition
                if (definition != null) {
                    when (definition.type) {
                        SettingValueType.BOOLEAN -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = actionValue == "0", onClick = { actionValue = "0" }, label = { Text("Off") })
                                FilterChip(selected = actionValue == "1", onClick = { actionValue = "1" }, label = { Text("On") })
                            }
                        }
                        SettingValueType.CHOICE -> {
                            Box {
                                OutlinedTextField(
                                    value = definition.choices.firstOrNull { it.value == actionValue }?.label ?: actionValue,
                                    onValueChange = { },
                                    readOnly = true,
                                    label = { Text("Target value") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Surface(
                                    modifier = Modifier.matchParentSize(),
                                    color = androidx.compose.ui.graphics.Color.Transparent,
                                    onClick = { valueMenu = true }
                                ) {}
                            }
                            DropdownMenu(expanded = valueMenu, onDismissRequest = { valueMenu = false }) {
                                definition.choices.forEach { choice ->
                                    DropdownMenuItem(
                                        text = { Text(choice.label) },
                                        onClick = { actionValue = choice.value; valueMenu = false }
                                    )
                                }
                            }
                        }
                        else -> {
                            OutlinedTextField(
                                value = actionValue,
                                onValueChange = { actionValue = it },
                                label = { Text("Target value") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Text(
                        "Current: " + (selectedState?.displayValue ?: "not read") + " · " + definition.namespace.name.lowercase(Locale.US) + "/" + definition.key,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (validation != null) {
                Spacer(Modifier.height(10.dp))
                InfoBanner(validation ?: "", tone = BannerTone.ERROR)
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(text = "Cancel", onClick = onDismiss)
                PrimaryButton(
                    text = if (existing == null) "Create rule" else "Save changes",
                    enabled = canSave,
                    onClick = {
                        val thresholdValue = threshold.toIntOrNull()
                        if (conditionNeedsThreshold && (thresholdValue == null || thresholdValue !in 1..99)) {
                            validation = "Enter a battery threshold between 1 and 99."
                            return@PrimaryButton
                        }
                        val startMinute = parsedMinutes(start)
                        val endMinute = parsedMinutes(end)
                        if (conditionNeedsTime && (startMinute == null || endMinute == null)) {
                            validation = "Use 24-hour HH:MM times, for example 22:30."
                            return@PrimaryButton
                        }
                        if (action == AutomationActionType.SET_SETTING && (settingId == null || actionValue.isBlank())) {
                            validation = "Choose a writable setting and a target value."
                            return@PrimaryButton
                        }
                        validation = null
                        onSave(
                            AutomationRule(
                                id = existing?.id ?: 0L,
                                name = name.trim(),
                                enabled = existing?.enabled ?: true,
                                conditionType = condition,
                                threshold = thresholdValue ?: 20,
                                startMinute = startMinute ?: 22 * 60,
                                endMinute = endMinute ?: 7 * 60,
                                actionType = action,
                                settingId = if (action == AutomationActionType.SET_SETTING) settingId else null,
                                actionValue = if (action == AutomationActionType.SET_SETTING) actionValue else null,
                                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                                lastRunAt = existing?.lastRunAt,
                                lastResult = existing?.lastResult
                            )
                        )
                    }
                )
            }
        }
    }
}

private fun formatMinute(minuteOfDay: Int): String {
    val normalized = ((minuteOfDay % 1440) + 1440) % 1440
    return String.format(Locale.US, "%02d:%02d", normalized / 60, normalized % 60)
}