package com.ultimate.settings.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.ultimate.designsystem.BannerTone
import com.ultimate.designsystem.InfoBanner
import com.ultimate.designsystem.LocalUltimateAccents
import com.ultimate.designsystem.PrimaryButton
import com.ultimate.designsystem.ScreenIntro
import com.ultimate.designsystem.SectionHeader
import com.ultimate.designsystem.SegmentedTabs
import com.ultimate.designsystem.SettingRow
import com.ultimate.designsystem.StatTile
import com.ultimate.model.MonitorProfile
import com.ultimate.model.ThemePreset
import com.ultimate.settings.AppViewModel
import kotlin.math.roundToInt

private val accentSwatches = listOf(
    0xFF6D5DF6, 0xFF3B82F6, 0xFF0EA5E9, 0xFF14B8A6,
    0xFF22C55E, 0xFFEAB308, 0xFFF97316, 0xFFEF4444,
    0xFFEC4899, 0xFF8B5CF6, 0xFF64748B, 0xFFB45309
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val prefs by viewModel.preferences.collectAsState()
    var greeting by remember(prefs.greetingName) { mutableStateOf(prefs.greetingName) }
    val currentHsv = remember(prefs.customAccent) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(prefs.customAccent.toInt(), hsv)
        hsv
    }
    var hue by remember(prefs.customAccent) { mutableFloatStateOf(currentHsv[0]) }
    var previewAccent by remember(prefs.customAccent) { mutableStateOf(Color(prefs.customAccent)) }
    val accent = LocalUltimateAccents.current

    fun hueColor(value: Float): Color =
        Color(AndroidColor.HSVToColor(floatArrayOf(value, currentHsv[1].coerceAtLeast(0.55f), currentHsv[2].coerceAtLeast(0.85f))))

    SecondaryPage("Appearance", "Your control room", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ScreenIntro(
                    eyebrow = "Ten themes · Material 3 Expressive",
                    title = "Make it feel like yours.",
                    description = "Dynamic colour follows the wallpaper. Custom accent is applied to every Material surface without changing system data."
                )
            }
            item {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.padding(22.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(54.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Aa",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (prefs.greetingName.isBlank()) "Ultimate Settings" else "Hello, " + prefs.greetingName,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    prefs.theme.label + " · " + prefs.theme.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                                )
                            }
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Typography, corner radii and tonal surfaces all come from the same Material 3 token set used by Android system apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                        )
                    }
                }
            }
            item { SectionHeader("Theme", subtitle = "Applied live, no restart") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemePreset.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { preset ->
                                ThemeCard(
                                    preset = preset,
                                    selected = prefs.theme == preset,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.setTheme(preset) }
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            item { SectionHeader("Custom accent", subtitle = "Only used by the Custom theme") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).background(previewAccent, CircleShape))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Accent preview", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "#" + Integer.toHexString(previewAccent.toArgb()).takeLast(6).uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (prefs.theme == ThemePreset.CUSTOM) {
                                Icon(Icons.Rounded.Check, contentDescription = "Active custom accent", tint = accent.success)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            accentSwatches.forEach { argb ->
                                val color = Color(argb)
                                Surface(
                                    modifier = Modifier.size(40.dp).border(
                                        width = if (previewAccent == color) 3.dp else 1.dp,
                                        color = if (previewAccent == color) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    ),
                                    shape = CircleShape,
                                    color = color,
                                    onClick = { previewAccent = color }
                                ) {}
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Hue", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = hue,
                            onValueChange = {
                                hue = it
                                previewAccent = hueColor(it)
                            },
                            valueRange = 0f..360f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = "Use custom accent",
                                onClick = {
                                    viewModel.setAccent(previewAccent.toArgb().toLong() and 0xFFFFFFFFL)
                                    viewModel.setTheme(ThemePreset.CUSTOM)
                                }
                            )
                            TextButton(onClick = {
                                hue = currentHsv[0]
                                previewAccent = Color(prefs.customAccent)
                            }) { Text("Revert") }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Dark surfaces for Custom", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "When off, the custom theme follows the system light/dark preference.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.forceDarkCustom,
                                onCheckedChange = { viewModel.setForceDarkCustom(it) }
                            )
                        }
                    }
                }
            }
            item { SectionHeader("Motion & monitoring") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Reduce motion", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Shortens in-app navigation transitions. It does not change Android's system animation scales.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = prefs.reduceMotion, onCheckedChange = { viewModel.setReduceMotion(it) })
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("Monitor sampling interval", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        SegmentedTabs(
                            options = MonitorProfile.entries.map { it.label + " · " + it.intervalMs / 1000 + "s" },
                            selected = MonitorProfile.entries.indexOf(prefs.monitorProfile),
                            onSelect = { viewModel.setMonitorProfile(MonitorProfile.entries[it]) }
                        )
                        Text(
                            "Faster sampling updates CPU and network deltas more frequently, at a higher battery cost.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { SectionHeader("Greeting") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = greeting,
                            onValueChange = { greeting = it.take(24) },
                            label = { Text("Display name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = "Save greeting",
                                enabled = greeting != prefs.greetingName,
                                onClick = { viewModel.setGreeting(greeting.trim()) }
                            )
                            if (greeting.isNotEmpty()) {
                                TextButton(onClick = { greeting = ""; viewModel.setGreeting("") }) { Text("Clear") }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Stored only in this app's private DataStore. Never leaves the device.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                InfoBanner(
                    "Dynamic colour depends on the wallpaper palette supplied by Android 12+. On unsupported or monochrome wallpapers it falls back to a neutral scheme.",
                    tone = BannerTone.INFO
                )
            }
        }
    }
}

@Composable
private fun ThemeCard(preset: ThemePreset, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (preset == ThemePreset.DYNAMIC) Icons.Rounded.ColorLens else if (preset == ThemePreset.AMOLED) Icons.Rounded.DarkMode else Icons.Rounded.Palette,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(preset.label, style = MaterialTheme.typography.titleSmall)
            Text(
                preset.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
