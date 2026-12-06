package com.ultimate.settings.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultimate.designsystem.EmptyState
import com.ultimate.designsystem.InfoBanner
import com.ultimate.designsystem.LocalUltimateAccents
import com.ultimate.designsystem.PrimaryButton
import com.ultimate.designsystem.RiskPill
import com.ultimate.designsystem.ScreenIntro
import com.ultimate.designsystem.SecondaryButton
import com.ultimate.designsystem.SectionHeader
import com.ultimate.designsystem.SegmentedTabs
import com.ultimate.designsystem.SettingRow
import com.ultimate.designsystem.StatTile
import com.ultimate.designsystem.StatusPill
import com.ultimate.designsystem.UltimateCard
import com.ultimate.designsystem.categoryIcon
import com.ultimate.designsystem.formatBytes
import com.ultimate.designsystem.formatDate
import com.ultimate.designsystem.formatRate
import com.ultimate.designsystem.relativeTime
import com.ultimate.model.RiskLevel
import com.ultimate.model.SettingCatalog
import com.ultimate.model.SettingCategory
import com.ultimate.model.SettingDefinition
import com.ultimate.model.SettingValueState
import com.ultimate.model.TweakWithState
import com.ultimate.settings.AppViewModel
import com.ultimate.settings.SearchHit
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(viewModel: AppViewModel, onNavigate: (String) -> Unit) {
    val preferences by viewModel.preferences.collectAsState()
    val snapshot by viewModel.snapshot.collectAsState()
    val device by viewModel.device.collectAsState()
    val states by viewModel.settingsState.collectAsState()
    val history by viewModel.recentHistory.collectAsState()
    val shizuku by viewModel.shizuku.status.collectAsState()
    val accents = LocalUltimateAccents.current
    val context = LocalContext.current
    val directWrites = context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    val battery = snapshot?.battery
    val ramFraction = if (snapshot == null || snapshot!!.ramTotalBytes == 0L) 0f
        else snapshot!!.ramUsedBytes.toFloat() / snapshot!!.ramTotalBytes.toFloat()
    val storageFraction = if (snapshot == null || snapshot!!.storageTotalBytes == 0L) 0f
        else snapshot!!.storageUsedBytes.toFloat() / snapshot!!.storageTotalBytes.toFloat()

    fun valueOf(id: String): SettingValueState? = states[id]
    fun displayOf(id: String): String = valueOf(id)?.displayValue ?: "Reading…"

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = TopLevelLazyPadding(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            HomeHeader(
                name = preferences.greetingName,
                onSearch = { onNavigate("search") },
                onAppearance = { onNavigate("appearance") }
            )
        }
        item {
            Box {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(22.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadgeBox(
                                icon = Icons.Rounded.Tune,
                                container = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "ULTIMATE CONTROL",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.4.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                                )
                                Text(
                                    device?.displayName ?: "Reading your device…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f)
                            ) {
                                Icon(
                                    Icons.Rounded.Smartphone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(10.dp).size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            "Your Android,\nprecisely tuned.",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            lineHeight = 40.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Real framework values. Verified writes. Nothing simulated.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f)
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f)
                            ) {
                                Text(
                                    "Android " + (device?.androidRelease ?: "…"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f)
                            ) {
                                Text(
                                    device?.oemSkin?.label ?: "Detecting firmware",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        PrimaryButton(
                            text = "Browse verified settings",
                            onClick = { onNavigate("explore") },
                            icon = Icons.Rounded.ArrowForward
                        )
                    }
                }
            }
        }
        item {
            SectionHeader("Live state", subtitle = "Read from the running system · " + (snapshot?.dataTransport ?: "refreshing"))
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "BATTERY",
                        value = battery?.percent?.let { it.toString() + "%" } ?: "—",
                        caption = battery?.statusLabel ?: "Unavailable",
                        progress = battery?.percent?.let { it / 100f },
                        tint = accents.success,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "MEMORY",
                        value = if (snapshot != null) formatBytes(snapshot!!.ramUsedBytes) else "—",
                        caption = if (snapshot != null) "of " + formatBytes(snapshot!!.ramTotalBytes) else "Reading",
                        progress = ramFraction,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "STORAGE",
                        value = if (snapshot != null) formatBytes(snapshot!!.storageUsedBytes) else "—",
                        caption = if (snapshot != null) formatBytes(snapshot!!.storageFreeBytes) + " free" else "Reading",
                        progress = storageFraction,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "DISPLAY",
                        value = snapshot?.refreshRateHz?.let { String.format(Locale.US, "%.0f Hz", it) } ?: "—",
                        caption = snapshot?.maxSupportedRefreshRateHz?.let { "Panel max " + String.format(Locale.US, "%.0f Hz", it) } ?: "Reading",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            ShizukuAccessBanner(
                ready = shizuku.ready,
                directWrites = directWrites,
                installed = shizuku.managerInstalled,
                onOpen = { onNavigate("shizuku") }
            )
        }
        item {
            SectionHeader(
                "Control rooms",
                subtitle = "Live labs and deep controls",
                actionLabel = "All settings",
                onAction = { onNavigate("explore") }
            )
        }
        items(homeCategories.chunked(2)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { category ->
                    val caption = when (category) {
                        SettingCategory.DISPLAY -> snapshot?.refreshRateHz?.let { String.format(Locale.US, "%.0f Hz", it) } ?: displayOf("screen_brightness")
                        SettingCategory.ANIMATION -> displayOf("window_animation_scale")
                        SettingCategory.PERFORMANCE -> snapshot?.thermalStatus ?: "Live metrics"
                        SettingCategory.BATTERY -> battery?.statusLabel ?: "Power state"
                        SettingCategory.NETWORK -> snapshot?.dataTransport ?: displayOf("private_dns_mode")
                        SettingCategory.AUDIO -> "Routing & haptics"
                        SettingCategory.PRIVACY -> "Sensors & access"
                        SettingCategory.DEVELOPER -> "Debug controls"
                        else -> category.description
                    }
                    CategoryCard(
                        category = category,
                        value = caption,
                        onClick = {
                            val destination = when (category) {
                                SettingCategory.DISPLAY -> "display"
                                SettingCategory.ANIMATION -> "animation"
                                SettingCategory.PERFORMANCE -> "performance"
                                SettingCategory.BATTERY -> "battery"
                                SettingCategory.NETWORK -> "network"
                                SettingCategory.AUDIO -> "audio"
                                SettingCategory.PRIVACY -> "privacy"
                                SettingCategory.DEVELOPER -> "developer"
                                else -> "explore?category=" + category.name
                            }
                            onNavigate(destination)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            SectionHeader(
                "Recommended adjustments",
                subtitle = "Safe, reversible, verified",
                actionLabel = "All tweaks",
                onAction = { onNavigate("tweaks") }
            )
        }
        item {
            val recommended = viewModel.tweaks.filter { it.tweak.isRecommended && it.available }.take(5)
            if (recommended.isEmpty()) {
                InfoBanner("No recommended tweak is available on this device yet.")
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recommended, key = { it.tweak.id }) { tweak ->
                        TweakPreviewCard(tweak, onClick = { onNavigate("explore?focus=" + tweak.tweak.settingId) })
                    }
                }
            }
        }
        if (preferences.favoriteIds.isNotEmpty()) {
            item {
                SectionHeader("Your pinned controls", subtitle = "One tap away")
            }
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column {
                        preferences.favoriteIds.take(4).mapNotNull { SettingCatalog.find(it) }.forEachIndexed { index, def ->
                            val state = states[def.id]
                            SettingRow(
                                title = def.title,
                                description = def.category.label + " · " + def.technicalName,
                                value = state?.displayValue ?: "Not loaded",
                                icon = categoryIcon(def.category),
                                onClick = { onNavigate("explore?focus=" + def.id) },
                                showDivider = index != 3,
                                badge = {
                                    if (state != null && state.isAvailable && def.writable && !state.canWrite) {
                                        StatusPill(
                                            "LOCKED",
                                            container = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
        item {
            SectionHeader(
                "Recent activity",
                subtitle = if (history.isEmpty()) "Your writes will be audited here" else "Verified operations",
                actionLabel = if (history.isEmpty()) null else "History",
                onAction = if (history.isEmpty()) null else ({ onNavigate("history") })
            )
        }
        item {
            if (history.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "No changes yet. Every applied tweak is recorded with its previous value.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column {
                        history.take(3).forEachIndexed { index, record ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(8.dp).clip(CircleShape).background(
                                        if (record.success) accents.success else accents.danger
                                    )
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(record.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        relativeTime(record.timestamp) + " · " + record.method,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    record.newValue.ifBlank { "(empty)" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                            if (index < history.take(3).size - 1) {
                                HorizontalDivider(Modifier.padding(start = 36.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }
        item {
            QuickLinksCard(
                onMonitor = { onNavigate("monitor") },
                onScan = { onNavigate("scanner") },
                onPresets = { onNavigate("presets") },
                onBackup = { onNavigate("history") }
            )
        }
        item {
            Text(
                "Values shown are read live from Android. Privileged writes are verified by reading the provider again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun HomeHeader(name: String, onSearch: () -> Unit, onAppearance: () -> Unit) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                greeting.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.3.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (name.isBlank()) "Control center" else name,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onSearch) {
            Icon(Icons.Rounded.Search, contentDescription = "Search settings")
        }
        IconButton(onClick = onAppearance) {
            Icon(Icons.Rounded.Palette, contentDescription = "Appearance")
        }
    }
}

@Composable
private fun ShizukuAccessBanner(ready: Boolean, directWrites: Boolean, installed: Boolean, onOpen: () -> Unit) {
    val accents = LocalUltimateAccents.current
    val unlocked = ready || directWrites
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (unlocked) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpen
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadgeBox(
                    icon = Icons.Rounded.Security,
                    container = if (unlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    tint = if (unlocked) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(13.dp))
                Text(
                    if (ready) "Privileged access active" else if (directWrites) "Writes unlocked" else "Unlock protected settings",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                if (unlocked) {
                    StatusPill(if (ready) "ACTIVE" else "WRITES ON", container = accents.success.copy(alpha = 0.14f), contentColor = accents.success, leadingDot = true)
                } else {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (ready) "Shizuku shell is active and verified."
                else if (directWrites) "WRITE_SECURE_SETTINGS is granted. Shizuku adds app and shell control."
                else if (installed) "Finish Shizuku setup, or use a one-time ADB grant."
                else "Use a one-time ADB grant or Shizuku. No root required.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun IconBadgeBox(icon: ImageVector, container: Color, tint: Color) {
    Box(
        Modifier.size(44.dp).clip(MaterialTheme.shapes.medium).background(container),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

private val homeCategories = listOf(
    SettingCategory.DISPLAY,
    SettingCategory.ANIMATION,
    SettingCategory.PERFORMANCE,
    SettingCategory.BATTERY,
    SettingCategory.NETWORK,
    SettingCategory.AUDIO,
    SettingCategory.PRIVACY,
    SettingCategory.DEVELOPER
)

@Composable
private fun CategoryCard(
    category: SettingCategory,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick
    ) {
        Column(Modifier.padding(14.dp)) {
            IconBadgeBox(
                icon = categoryIcon(category),
                container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(12.dp))
            Text(category.label, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TweakPreviewCard(tweak: TweakWithState, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.width(256.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadgeBox(
                    icon = categoryIcon(tweak.tweak.category),
                    container = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(Modifier.weight(1f))
                RiskPill(tweak.tweak.risk)
            }
            Spacer(Modifier.height(12.dp))
            Text(tweak.tweak.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(
                tweak.tweak.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Text(
                if (tweak.applied) "Applied" else "Review instead",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun QuickLinksCard(
    onMonitor: () -> Unit,
    onScan: () -> Unit,
    onPresets: () -> Unit,
    onBackup: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier.padding(vertical = 6.dp)) {
            QuickLink(Icons.Rounded.MonitorHeart, "Live monitor", "CPU, memory, thermal and traffic", onMonitor)
            QuickLink(Icons.Rounded.Insights, "Firmware scanner", "Discover the keys this device exposes", onScan)
            QuickLink(Icons.Rounded.AutoAwesome, "Presets", "One review, several verified writes", onPresets)
            QuickLink(Icons.Rounded.Backup, "History & backup", "Restore values or export your setup", onBackup)
        }
    }
}

@Composable
private fun QuickLink(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onClick) { Text("Open") }
    }
}

@Composable
fun ExploreScreen(
    viewModel: AppViewModel,
    initialCategory: String?,
    focusId: String?,
    onNavigate: (String) -> Unit
) {
    val states by viewModel.settingsState.collectAsState()
    val loading by viewModel.settingsLoading.collectAsState()
    val favorites by viewModel.preferences.collectAsState()
    val writing by viewModel.writing.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(initialCategory ?: "") }
    var availableOnly by rememberSaveable { mutableStateOf(false) }
    var gemsOnly by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf(focusId) }

    LaunchedEffect(focusId) {
        if (!focusId.isNullOrBlank()) selectedId = focusId
    }

    val categories = SettingCategory.entries
    val results = remember(states, query, selectedCategory, availableOnly, gemsOnly) {
        val q = query.trim()
        val filtered = SettingCatalog.entries.filter { def ->
            val state = states[def.id]
            val categoryOk = selectedCategory.isBlank() || def.category.name == selectedCategory
            val queryOk = q.isBlank() || def.searchableText().contains(q, true)
            val availableOk = !availableOnly || state?.isPresent == true
            val gemsOk = !gemsOnly || def.isHiddenGem
            categoryOk && queryOk && availableOk && gemsOk
        }
        if (q.isBlank()) filtered else filtered.sortedBy { def ->
            when {
                def.title.equals(q, true) -> 0
                def.title.startsWith(q, true) -> 1
                def.title.contains(q, true) -> 2
                def.key.contains(q, true) -> 3
                else -> 4
            }
        }
    }
    val grouped = remember(results, query) {
        val groups = results.groupBy { it.category }.toList()
        if (query.isBlank()) groups.sortedBy { it.first.ordinal } else groups
    }
    val accent = LocalUltimateAccents.current

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = TopLevelLazyPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenIntro(
                eyebrow = "The curated explorer",
                title = "Every switch, explained.",
                description = "Android's Settings app surfaces a subset. This is a curated catalog of high-value framework keys with live readback, access tier and honest availability. The firmware scanner reports how many keys your build exposes."
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search brightness, animation, DNS…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory.isBlank(),
                        onClick = { selectedCategory = "" },
                        label = { Text("All") }
                    )
                }
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category.name,
                        onClick = { selectedCategory = category.name },
                        label = { Text(category.label) },
                        leadingIcon = {
                            Icon(categoryIcon(category), contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                item {
                    FilterChip(
                        selected = availableOnly,
                        onClick = { availableOnly = !availableOnly },
                        label = { Text("On this device") }
                    )
                }
                item {
                    FilterChip(
                        selected = gemsOnly,
                        onClick = { gemsOnly = !gemsOnly },
                        label = { Text("Hidden gems") }
                    )
                }
                item {
                    AssistChip(
                        onClick = { selectedCategory = ""; availableOnly = false; gemsOnly = false; query = "" },
                        label = { Text("Reset") }
                    )
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    results.size.toString() + " settings",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                val available = results.count { states[it.id]?.isPresent == true }
                Text(
                    available.toString() + " on device",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (loading && states.isEmpty()) {
            item {
                InfoBanner("Reading Settings.System, Settings.Global and Settings.Secure from your device…")
            }
        }
        if (results.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No matching keys",
                    message = "Try a broader query or remove the availability filter. Unsupported OEM keys are never fabricated."
                )
            }
        }
        grouped.forEach { (category, defs) ->
            item(key = "header-" + category.name) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Icon(categoryIcon(category), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(category.label, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.weight(1f))
                    Text(defs.size.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item(key = "group-" + category.name) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column {
                        defs.forEachIndexed { index, definition ->
                            val state = states[definition.id]
                            SettingRow(
                                title = definition.title,
                                description = definition.description,
                                value = state?.displayValue ?: "Not loaded",
                                icon = categoryIcon(definition.category),
                                onClick = { selectedId = definition.id },
                                showDivider = index != defs.size - 1,
                                badge = {
                                    if (definition.isHiddenGem) {
                                        StatusPill("GEM", container = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer)
                                    } else if (state != null && state.isAvailable && definition.writable && !state.canWrite) {
                                        StatusPill(
                                            "LOCKED",
                                            container = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                },
                                trailing = {
                                    IconButton(onClick = {
                                        viewModel.toggleFavorite(definition.id)
                                    }) {
                                        Icon(
                                            if (definition.id in favorites.favoriteIds) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = "Pin setting",
                                            tint = if (definition.id in favorites.favoriteIds) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    val selectedState = selectedId?.let { states[it] }
    if (selectedState != null) {
        SettingEditorSheet(
            state = selectedState,
            writing = writing == selectedState.definition.id,
            onDismiss = { selectedId = null },
            onApply = { value ->
                viewModel.writeSetting(selectedState.definition, value) { result ->
                    if (result.success) selectedId = null
                }
            },
            onNavigateShizuku = { onNavigate("shizuku") },
            onNavigateHistory = {
                selectedId = null
                onNavigate("history")
            }
        )
    } else if (selectedId != null && states.isNotEmpty()) {
        LaunchedEffect(selectedId, states) {
            selectedId = null
        }
    }
}

@Composable
fun MoreScreen(viewModel: AppViewModel, onNavigate: (String) -> Unit) {
    val device by viewModel.device.collectAsState()
    val shizuku by viewModel.shizuku.status.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val apps by viewModel.appsState.collectAsState()
    val accent = LocalUltimateAccents.current
    val context = LocalContext.current
    val secureWrites = context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = TopLevelLazyPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenIntro(
                eyebrow = "Control room",
                title = "Built for the power user.",
                description = "Access, laboratories and durable records — organized without hiding the trade-offs."
            )
        }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadgeBox(
                        icon = Icons.Rounded.Devices,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            device?.displayName ?: "Detecting device",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Android " + (device?.androidRelease ?: "—") + " · SDK " + (device?.sdkInt?.toString() ?: "—") + " · " + (device?.oemSkin?.label ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        if (shizuku.ready) "SHIZUKU ACTIVE" else if (secureWrites) "ADB WRITES" else "LIMITED ACCESS",
                        container = if (shizuku.ready || secureWrites) accent.success.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (shizuku.ready || secureWrites) accent.success else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { SectionHeader("System access", subtitle = "Privilege, inventory and privacy") }
        item {
            FeatureRows(
                listOf(
                    FeatureItem(Icons.Rounded.Security, "Privileged access", "One-time ADB grant, Shizuku binder and shell audit", "shizuku"),
                    FeatureItem(Icons.Rounded.Insights, "Firmware scanner", "What your OEM actually exposes", "scanner"),
                    FeatureItem(Icons.Rounded.Apps, "App manager", "Disable, freeze or force-stop packages", "apps"),
                    FeatureItem(Icons.Rounded.PrivacyTip, "Privacy center", "Sensors, admins and accessibility", "privacy")
                ),
                onNavigate
            )
        }
        item { SectionHeader("Laboratories", subtitle = "Purpose-built deep controls") }
        item {
            FeatureRows(
                listOf(
                    FeatureItem(Icons.Rounded.Smartphone, "Display lab", "Size, density, night mode and refresh", "display"),
                    FeatureItem(Icons.Rounded.Animation, "Motion studio", "Animation scales and reduce motion", "animation"),
                    FeatureItem(Icons.Rounded.Speed, "Performance lab", "Thermals, CPU and rendering hints", "performance"),
                    FeatureItem(Icons.Rounded.BatteryFull, "Battery lab", "Power state and saver controls", "battery"),
                    FeatureItem(Icons.Rounded.Wifi, "Network lab", "Transport, DNS and radio commands", "network"),
                    FeatureItem(Icons.Rounded.GraphicEq, "Sound lab", "Streams, routing and DND filter", "audio"),
                    FeatureItem(Icons.Rounded.Notifications, "Notification center", "Listener health and channel activity", "notifications"),
                    FeatureItem(Icons.Rounded.Code, "Developer lab", "Debugging controls and shell tools", "developer")
                ),
                onNavigate
            )
        }
        item { SectionHeader("Automation & memory", subtitle = "Make it repeatable") }
        item {
            FeatureRows(
                listOf(
                    FeatureItem(Icons.Rounded.Bolt, "Automation", "Rules that run with a visible audit trail", "automation"),
                    FeatureItem(Icons.Rounded.AutoAwesome, "Presets", "Reviewed bundles of verified tweaks", "presets"),
                    FeatureItem(Icons.Rounded.MonitorHeart, "Live monitor", "Continuous CPU, RAM and network stream", "monitor"),
                    FeatureItem(Icons.Rounded.Backup, "History & backup", "Restore values and export your setup", "history")
                ),
                onNavigate
            )
        }
        item { SectionHeader("Your experience", subtitle = "Look, search and context") }
        item {
            FeatureRows(
                listOf(
                    FeatureItem(Icons.Rounded.Palette, "Appearance", "Ten themes, AMOLED and custom accent", "appearance"),
                    FeatureItem(Icons.Rounded.Search, "Global search", "Settings, tweaks and presets in one query", "search"),
                    FeatureItem(Icons.Rounded.Settings, "About & safety", "Architecture, limitations and credits", "about")
                ),
                onNavigate
            )
        }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent.success, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(9.dp))
                        Text("No simulated functionality", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Every displayed value is read from Android. Every write is verified. Unsupported keys show as unavailable instead of falling back to invented values.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private data class FeatureItem(val icon: ImageVector, val title: String, val subtitle: String, val route: String)

@Composable
private fun FeatureRows(items: List<FeatureItem>, onNavigate: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        onClick = { onNavigate(item.route) }
                    ) {
                        Column(Modifier.padding(15.dp).height(132.dp)) {
                            IconBadgeBox(
                                icon = item.icon,
                                container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.weight(1f))
                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun SearchScreen(viewModel: AppViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val prefs by viewModel.preferences.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val results = remember(query, submitted) { if (submitted) viewModel.buildSearchResults(query) else emptyList() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(250)
        focusRequester.requestFocus()
        keyboard?.show()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = TopLevelLazyPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    SecondaryTitleInline("Search everything", "One query across settings, tweaks and presets")
                }
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.Clear, contentDescription = "Close search")
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    submitted = it.isNotBlank()
                },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                placeholder = { Text("Try “refresh rate” or “private DNS”") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = ""; submitted = false }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        submitted = true
                        viewModel.addSearch(query)
                        keyboard?.hide()
                    }
                )
            )
        }
        if (!submitted) {
            if (prefs.searchHistory.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Recent searches", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.clearSearchHistory() }) { Text("Clear") }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        prefs.searchHistory.take(6).chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                row.forEach { term ->
                                    AssistChip(
                                        onClick = {
                                            query = term
                                            submitted = true
                                            viewModel.addSearch(term)
                                        },
                                        label = { Text(term, maxLines = 1) },
                                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            item {
                SearchHints()
            }
        } else if (results.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "Nothing matched",
                    message = "No curated key, tweak or preset contains “" + query + "”. Try a framework term such as animation, DNS or thermal."
                )
            }
        } else {
            item {
                Text(
                    results.size.toString() + " results",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            val settings = results.filterIsInstance<SearchHit.Setting>()
            val tweaks = results.filterIsInstance<SearchHit.Tweak>()
            val presets = results.filterIsInstance<SearchHit.Preset>()
            if (settings.isNotEmpty()) {
                item { SectionHeader("Settings", subtitle = settings.size.toString() + " matching framework keys") }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column {
                            settings.forEachIndexed { index, hit ->
                                SettingRow(
                                    title = hit.definition.title,
                                    description = hit.definition.category.label + " · " + hit.definition.technicalName,
                                    value = hit.state?.displayValue ?: "Not loaded",
                                    icon = categoryIcon(hit.definition.category),
                                    onClick = { onNavigate("explore?focus=" + hit.definition.id) },
                                    showDivider = index != settings.size - 1
                                )
                            }
                        }
                    }
                }
            }
            if (tweaks.isNotEmpty()) {
                item { SectionHeader("Tweaks", subtitle = "Purpose-built adjustments") }
                items(tweaks, key = { it.tweak.id }) { hit ->
                    TappableSettingCard(
                        title = hit.tweak.title,
                        description = hit.tweak.description,
                        value = "Open in Tweak studio",
                        onClick = { onNavigate("tweaks") }
                    )
                }
            }
            if (presets.isNotEmpty()) {
                item { SectionHeader("Presets", subtitle = "Curated bundles") }
                items(presets, key = { it.preset.id }) { hit ->
                    TappableSettingCard(
                        title = hit.preset.name,
                        description = hit.preset.description,
                        value = hit.preset.actions.size.toString() + " verified actions",
                        onClick = { onNavigate("presets") }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchHints() {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(18.dp)) {
            Text("Search the framework, not a mockup", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(5.dp))
            Text(
                "Queries match titles, descriptions, keywords and exact Settings.System / Global / Secure keys.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HintLabel("refresh", Icons.Rounded.Speed)
                HintLabel("animation", Icons.Rounded.Animation)
                HintLabel("privacy", Icons.Rounded.Shield)
            }
        }
    }
}

@Composable
private fun HintLabel(text: String, icon: ImageVector) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(5.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SecondaryTitleInline(title: String, subtitle: String) {
    Column {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
