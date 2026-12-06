package com.ultimate.settings.ui

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ultimate.designsystem.AccessPill
import com.ultimate.designsystem.DetailRow
import com.ultimate.designsystem.EmptyState
import com.ultimate.designsystem.InfoBanner
import com.ultimate.designsystem.LocalUltimateAccents
import com.ultimate.designsystem.PrimaryButton
import com.ultimate.designsystem.RiskPill
import com.ultimate.designsystem.ScreenIntro
import com.ultimate.designsystem.SecondaryButton
import com.ultimate.designsystem.SectionHeader
import com.ultimate.designsystem.StatusPill
import com.ultimate.designsystem.UltimateCard
import com.ultimate.designsystem.UltimateSheet
import com.ultimate.designsystem.categoryIcon
import com.ultimate.designsystem.formatDate
import com.ultimate.designsystem.SegmentedTabs
import com.ultimate.model.AccessMethod
import com.ultimate.model.AccessTier
import com.ultimate.model.PresetDefinition
import com.ultimate.model.PresetDiffEntry
import com.ultimate.model.PresetRunResult
import com.ultimate.model.RiskLevel
import com.ultimate.model.SettingCategory
import com.ultimate.model.TweakWithState
import com.ultimate.settings.AppViewModel
import kotlinx.coroutines.launch

@Composable
fun TweaksScreen(viewModel: AppViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit, topLevel: Boolean = false) {
    val states by viewModel.settingsState.collectAsState()
    val writing by viewModel.writing.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    var filter by rememberSaveable { mutableStateOf("recommended") }
    var categoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<TweakWithState?>(null) }
    val shizuku by viewModel.shizuku.status.collectAsState()

    val tweaks = remember(states) { viewModel.tweaks }
    val visible = remember(tweaks, filter, categoryFilter) {
        tweaks
            .filter {
                when (filter) {
                    "recommended" -> it.tweak.isRecommended && it.available
                    "available" -> it.available
                    "applied" -> it.applied
                    else -> true
                }
            }
            .filter { categoryFilter == null || it.tweak.category.name == categoryFilter }
    }
    val grouped = visible.groupBy { it.tweak.category }

    SecondaryPage("Tweak studio", "Curated adjustments", onBack, showBack = !topLevel) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Purpose-built actions",
                    title = "Small changes. Clear consequences.",
                    description = "Tweaks are reviewed target values, not blind switches. Each one opens with the current framework value and a reversible audit trail."
                )
            }
            item {
                SegmentedTabs(
                    options = listOf("For you", "Available", "Applied"),
                    selected = when (filter) { "recommended" -> 0; "available" -> 1; else -> 2 },
                    onSelect = { filter = when (it) { 0 -> "recommended"; 1 -> "available"; else -> "applied" } }
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(SettingCategory.entries) { category ->
                        FilterChip(
                            selected = categoryFilter == category.name,
                            onClick = { categoryFilter = if (categoryFilter == category.name) null else category.name },
                            label = { Text(category.label) }
                        )
                    }
                }
            }
            item {
                Text(
                    visible.size.toString() + " adjustments in this view",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (visible.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Tune,
                        title = if (filter == "applied") "Nothing applied yet" else "No tweaks in this view",
                        message = "Change the filter or explore the full settings catalog for more granular control."
                    )
                }
            }
            grouped.forEach { (category, list) ->
                item(key = "tweak-header-" + category.name) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(categoryIcon(category), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(category.label, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.weight(1f))
                        Text(list.size.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(list, key = { it.tweak.id }) { tweak ->
                    TweakCard(
                        tweak = tweak,
                        writing = writing == tweak.tweak.settingId,
                        onClick = { selected = tweak }
                    )
                }
            }
            item {
                InfoBanner(
                    "A tweak writes a specific value. Some entries are aggressive and require Shizuku; the risk label is shown before you continue.",
                )
            }
        }
    }

    val target = selected
    if (target != null) {
        TweakApplyDialog(
            tweak = target,
            writing = writing == target.setting.id,
            onDismiss = { selected = null },
            onApply = {
                viewModel.writeSetting(target.setting, target.tweak.targetValue) { result ->
                    if (result.success) selected = null
                }
            },
            shizukuReady = shizuku.ready,
            onOpenEditor = {
                val id = target.setting.id
                selected = null
                onNavigate("explore?focus=" + id)
            },
            onSetUpAccess = {
                selected = null
                onNavigate("shizuku")
            }
        )
    }
}

@Composable
private fun TweakCard(tweak: TweakWithState, writing: Boolean, onClick: () -> Unit) {
    val accents = LocalUltimateAccents.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadgeBox(
                    icon = categoryIcon(tweak.tweak.category),
                    container = if (tweak.applied) accents.success.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    tint = if (tweak.applied) accents.success else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tweak.tweak.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        tweak.tweak.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (tweak.applied) {
                    StatusPill("APPLIED", container = accents.success.copy(alpha = 0.13f), contentColor = accents.success, leadingDot = true)
                } else {
                    RiskPill(tweak.tweak.risk)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Current", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(tweak.currentValue ?: "Not readable", style = MaterialTheme.typography.bodyMedium)
                }
                Text("→", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(displayTarget(tweak), style = MaterialTheme.typography.bodyMedium)
                }
                if (writing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Open details", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!tweak.available) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "No stored value on this device",
                    style = MaterialTheme.typography.labelSmall,
                    color = accents.warning
                )
            }
        }
    }
}

private fun displayTarget(tweak: TweakWithState): String {
    val definition = tweak.setting
    return when (definition.type) {
        com.ultimate.model.SettingValueType.BOOLEAN -> if (tweak.tweak.targetValue == "1") "On" else "Off"
        com.ultimate.model.SettingValueType.CHOICE ->
            definition.choices.firstOrNull { it.value == tweak.tweak.targetValue }?.label ?: tweak.tweak.targetValue
        else -> tweak.tweak.targetValue + if (definition.unit.isBlank()) "" else " " + definition.unit
    }
}

@Composable
private fun TweakApplyDialog(
    tweak: TweakWithState,
    writing: Boolean,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
    onOpenEditor: () -> Unit,
    onSetUpAccess: () -> Unit,
    shizukuReady: Boolean
) {
    val context = LocalContext.current
    val directWrite = if (tweak.setting.namespace == com.ultimate.model.SettingNamespace.SYSTEM) {
        Settings.System.canWrite(context)
    } else {
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
    }
    val blocked = tweak.available && tweak.setting.writable && !directWrite && !shizukuReady &&
        tweak.setting.access != AccessMethod.STANDARD
    val alreadyApplied = com.ultimate.model.settingsValuesEquivalent(
        tweak.tweak.targetValue,
        tweak.currentValue
    )
    val accent = LocalUltimateAccents.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tweak.tweak.title) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RiskPill(tweak.tweak.risk)
                    AccessPill(
                        when {
                            tweak.setting.access == AccessMethod.ROOT -> AccessTier.ROOT
                            tweak.setting.access == AccessMethod.STANDARD -> AccessTier.STANDARD
                            directWrite -> AccessTier.SPECIAL_PERMISSION
                            shizukuReady -> AccessTier.SHIZUKU
                            else -> AccessTier.UNAVAILABLE
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(tweak.tweak.description, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(12.dp)) {
                        DetailRow("Framework key", tweak.setting.technicalName, mono = true)
                        DetailRow("Current", tweak.currentValue ?: "Not readable")
                        DetailRow("Target", displayTarget(tweak))
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (blocked) {
                    InfoBanner(
                        "Shizuku is required to write this protected value. Set up access to continue.",
                        tone = com.ultimate.designsystem.BannerTone.WARNING
                    )
                } else if (!tweak.available) {
                    InfoBanner("Android stores no value for this key right now, so this one-tap tweak is disabled. Open the Editor to create it with verified write-back.")
                } else if (alreadyApplied) {
                    InfoBanner("This tweak is already at its target value. Nothing needs to be written.")
                } else if (tweak.setting.warning != null) {
                    InfoBanner(tweak.setting.warning ?: "", tone = com.ultimate.designsystem.BannerTone.WARNING)
                } else {
                    InfoBanner("The previous value will be captured in History before the write is verified.", tone = com.ultimate.designsystem.BannerTone.INFO)
                }
                if (tweak.tweak.risk == RiskLevel.HIGH || tweak.tweak.risk == RiskLevel.CRITICAL) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "High-risk action. Confirm that you understand the consequence before continuing.",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.danger
                    )
                }
            }
        },
        confirmButton = {
            if (blocked) {
                TextButton(onClick = onSetUpAccess) { Text("Set up access") }
            } else {
                TextButton(
                    onClick = onApply,
                    enabled = tweak.available && tweak.setting.writable && !writing && !alreadyApplied
                ) {
                    if (writing) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    else if (alreadyApplied) Text("Already applied")
                    else Text(if (tweak.tweak.risk == RiskLevel.HIGH || tweak.tweak.risk == RiskLevel.CRITICAL) "Apply with risk" else "Apply & verify")
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onOpenEditor) { Text("Editor") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun PresetsScreen(viewModel: AppViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val custom by viewModel.customPresets.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    var selected by remember { mutableStateOf<PresetDefinition?>(null) }
    var showBuilder by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PresetDefinition?>(null) }
    val scope = rememberCoroutineScope()
    val builtIn = remember { viewModel.presets() }
    val all = builtIn + custom

    SecondaryPage("Presets", "Reviewed bundles", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "One intention, many writes",
                    title = "A tuned state, ready to restore.",
                    description = "Each preset previews every compatible action first. Skipped or unavailable keys are never hidden."
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(
                        text = "Create preset",
                        onClick = { showBuilder = true },
                        icon = Icons.Rounded.AutoAwesome
                    )
                    SecondaryButton(
                        text = "History",
                        onClick = { onNavigate("history") },
                        icon = Icons.Rounded.RestartAlt
                    )
                }
            }
            item { SectionHeader("Built-in profiles", subtitle = "Curated by Ultimate Settings") }
            items(builtIn, key = { it.id }) { preset ->
                PresetCard(preset, onClick = { selected = preset })
            }
            item {
                SectionHeader(
                    "Your presets",
                    subtitle = if (custom.isEmpty()) "No custom bundle yet" else custom.size.toString() + " on this device"
                )
            }
            if (custom.isEmpty()) {
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(18.dp)) {
                            Text("Build one from the tweak library", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Pick reviewed tweaks, name the bundle, then restore it anytime with an audited write path.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            TextButton(onClick = { showBuilder = true }) { Text("Open preset builder") }
                        }
                    }
                }
            } else {
                items(custom, key = { it.id }) { preset ->
                    PresetCard(preset, onClick = { selected = preset }, onDelete = { deleting = preset })
                }
            }
            item {
                InfoBanner(
                    "A preset may include settings this firmware does not expose. The preview marks them skipped; no guessed fallback is written."
                )
            }
        }
    }

    val preset = selected
    if (preset != null) {
        PresetPreviewSheet(
            preset = preset,
            viewModel = viewModel,
            onDismiss = { selected = null },
            onDelete = if (!preset.builtIn) ({ deleting = preset; selected = null }) else null
        )
    }
    if (showBuilder) {
        PresetBuilderSheet(
            viewModel = viewModel,
            onDismiss = { showBuilder = false },
            onOpenTweaks = {
                showBuilder = false
                onNavigate("tweaks")
            }
        )
    }
    val deleteTarget = deleting
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete preset?") },
            text = { Text("“" + deleteTarget.name + "” will be removed from this device. Settings already applied are not changed.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePreset(deleteTarget)
                    deleting = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Keep") } }
        )
    }
}

@Composable
private fun PresetCard(preset: PresetDefinition, onClick: () -> Unit, onDelete: (() -> Unit)? = null) {
    val accentColor = Color(preset.accent)
    val accents = LocalUltimateAccents.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = MaterialTheme.shapes.medium, color = accentColor.copy(alpha = 0.16f)) {
                    Icon(
                        iconForPreset(preset.symbol),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.padding(11.dp).size(21.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(preset.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        preset.actions.size.toString() + " reviewed actions" + if (preset.builtIn) " · Built in" else " · Yours",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RiskPill(preset.riskLevel)
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete preset", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                preset.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Preview & apply", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun iconForPreset(symbol: String) = when (symbol) {
    "speed" -> Icons.Rounded.Speed
    "battery_saver" -> Icons.Rounded.BatterySaver
    else -> Icons.Rounded.AutoAwesome
}

@Composable
private fun PresetPreviewSheet(
    preset: PresetDefinition,
    viewModel: AppViewModel,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?
) {
    var preview by remember { mutableStateOf<List<PresetDiffEntry>?>(null) }
    var result by remember { mutableStateOf<PresetRunResult?>(null) }
    var applying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmHighRisk by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val accents = LocalUltimateAccents.current
    val runApply: () -> Unit = {
        applying = true
        scope.launch {
            try {
                result = viewModel.applyPreset(preset)
            } catch (t: Throwable) {
                error = t.message ?: "Preset failed"
            } finally {
                applying = false
            }
        }
    }

    LaunchedEffect(preset.id) {
        preview = runCatching { viewModel.previewPreset(preset) }.onFailure { error = it.message }.getOrNull()
    }

    UltimateSheet(onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(preset.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                RiskPill(preset.riskLevel)
            }
            Spacer(Modifier.height(6.dp))
            Text(preset.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            if (preview == null && error == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Reading current values and checking compatibility…", style = MaterialTheme.typography.bodySmall)
                }
            }
            val entries = preview
            if (entries != null) {
                val compatible = entries.count { it.available && !it.alreadyAtTarget }
                val alreadyAtTarget = entries.count { it.available && it.alreadyAtTarget }
                val unavailable = entries.count { !it.available }
                Text(
                    buildString {
                        append(compatible).append(" of ").append(entries.size).append(" actions will change")
                        if (alreadyAtTarget > 0) append(" · ").append(alreadyAtTarget).append(" already at target")
                        if (unavailable > 0) append(" · ").append(unavailable).append(" unavailable")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        entries.forEachIndexed { index, entry ->
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        when {
                                            entry.alreadyAtTarget -> Icons.Rounded.CheckCircle
                                            entry.available -> Icons.Rounded.PlayArrow
                                            else -> Icons.Rounded.RestartAlt
                                        },
                                        contentDescription = null,
                                        tint = if (entry.available) accents.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(entry.definition.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    RiskPill(entry.risk)
                                }
                                Text(
                                    entry.definition.formatStoredValue(entry.currentValue) + "  →  " +
                                        (if (entry.targetValue.isBlank()) "(empty)" else entry.definition.formatStoredValue(entry.targetValue)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 22.dp, top = 2.dp)
                                )
                                if (!entry.available) {
                                    Text("Not available with current access or device state · will be skipped", style = MaterialTheme.typography.labelSmall, color = accents.warning)
                                } else if (entry.alreadyAtTarget) {
                                    Text("Already at target · no write needed", style = MaterialTheme.typography.labelSmall, color = accents.success)
                                }
                            }
                            if (index < entries.size - 1) HorizontalDivider(Modifier.padding(start = 34.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (result == null) {
                    PrimaryButton(
                        text = if (applying) "Applying…" else if (compatible == 0) "Nothing to change" else "Apply compatible actions",
                        onClick = {
                            if (preset.riskLevel.ordinal >= RiskLevel.HIGH.ordinal) {
                                confirmHighRisk = true
                            } else {
                                runApply()
                            }
                        },
                        enabled = !applying && compatible > 0,
                        icon = Icons.Rounded.PlayArrow
                    )
                }
                val outcome = result
                if (outcome != null) {
                    Spacer(Modifier.height(10.dp))
                    InfoBanner(
                        outcome.applied.toString() + " applied, " + outcome.skipped + " skipped, " + outcome.failed + " failed.",
                        tone = if (outcome.failed == 0) com.ultimate.designsystem.BannerTone.INFO else com.ultimate.designsystem.BannerTone.WARNING
                    )
                    if (outcome.details.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        outcome.details.take(12).forEach { detail ->
                            Text("• " + detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                InfoBanner(error ?: "", tone = com.ultimate.designsystem.BannerTone.ERROR)
            }
            if (onDelete != null) {
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text("Delete this preset", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Only available, writable and supported keys are attempted. Every attempt is recorded in History.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (confirmHighRisk) {
        AlertDialog(
            onDismissRequest = { confirmHighRisk = false },
            title = { Text("Apply high-risk preset?") },
            text = {
                Text(
                    "“${preset.name}” is classified as ${preset.riskLevel.label.lowercase()} risk because it includes protected framework settings. " +
                        "Review the listed changes before continuing. Every successful write stores its previous value in History."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmHighRisk = false
                        runApply()
                    }
                ) { Text("Apply anyway", color = accents.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmHighRisk = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PresetBuilderSheet(viewModel: AppViewModel, onDismiss: () -> Unit, onOpenTweaks: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val tweaks = remember { com.ultimate.model.TweakDatabase.all() }

    UltimateSheet(onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Text("Create a preset", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Select tweaks. Their exact target values become the bundle; settings are re-read when you apply it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Preset name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape
            )
            Spacer(Modifier.height(12.dp))
            Text(selectedIds.size.toString() + " selected", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    tweaks.forEach { tweak ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = tweak.id in selectedIds,
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) selectedIds + tweak.id else selectedIds - tweak.id
                                }
                            )
                            Spacer(Modifier.width(4.dp))
                            Column(Modifier.weight(1f)) {
                                Text(tweak.title, style = MaterialTheme.typography.bodyMedium)
                                Text(tweak.category.label + " · " + tweak.risk.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RiskPill(tweak.risk)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (message != null) InfoBanner(message ?: "")
            if (error != null) InfoBanner(error ?: "", tone = com.ultimate.designsystem.BannerTone.ERROR)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(text = "Tweak library", onClick = onOpenTweaks)
                Button(
                    onClick = {
                        saving = true
                        viewModel.saveCustomPreset(name.trim(), selectedIds) { success, text ->
                            saving = false
                            if (success) {
                                message = text
                                name = ""
                                selectedIds = emptySet()
                            } else {
                                error = text
                            }
                        }
                    },
                    enabled = !saving && name.isNotBlank() && selectedIds.isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    if (saving) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else Text("Save preset")
                }
            }
        }
    }
}