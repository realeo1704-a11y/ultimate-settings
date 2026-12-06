package com.ultimate.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ultimate.data.db.ChangeRecordEntity
import com.ultimate.designsystem.formatDate
import com.ultimate.model.AppearancePreferences
import com.ultimate.model.AudioStreamState
import com.ultimate.model.AutomationActionType
import com.ultimate.model.AutomationConditionType
import com.ultimate.model.AutomationRule
import com.ultimate.model.BackupFile
import com.ultimate.model.BackupSetting
import com.ultimate.model.DeviceProfile
import com.ultimate.system.device.DeviceSnapshot
import com.ultimate.model.ImportPreview
import com.ultimate.model.InstalledApp
import com.ultimate.model.NetworkSummary
import com.ultimate.model.PresetCatalog
import com.ultimate.model.PresetDefinition
import com.ultimate.model.PresetDiffEntry
import com.ultimate.model.PresetRunResult
import com.ultimate.model.SettingCatalog
import com.ultimate.model.SettingDefinition
import com.ultimate.model.SettingNamespace
import com.ultimate.model.SettingValueState
import com.ultimate.model.ScanReport
import com.ultimate.model.TweakDatabase
import com.ultimate.model.TweakWithState
import com.ultimate.system.notification.NotificationFeed
import com.ultimate.system.permissions.SpecialAccess
import com.ultimate.system.settings.SettingWriteResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppMessage(val text: String, val isError: Boolean = false)

data class AppsState(
    val loading: Boolean = false,
    val apps: List<InstalledApp> = emptyList(),
    val error: String? = null
)

data class PrivacyUiState(
    val loading: Boolean = false,
    val snapshot: com.ultimate.system.privacy.PrivacySnapshot? = null,
    val error: String? = null
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as UltimateApplication).container
    private val metrics = container.metrics
    private val settings = container.settings

    val preferences: StateFlow<AppearancePreferences> = container.appearance.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppearancePreferences())

    val shizuku = container.shizuku
    val operations = container.shizuku.operations

    private val _device = MutableStateFlow<DeviceProfile?>(null)
    val device: StateFlow<DeviceProfile?> = _device.asStateFlow()

    private val _snapshot = MutableStateFlow<DeviceSnapshot?>(null)
    val snapshot: StateFlow<DeviceSnapshot?> = _snapshot.asStateFlow()

    private val _settingsState = MutableStateFlow<Map<String, SettingValueState>>(emptyMap())
    val settingsState: StateFlow<Map<String, SettingValueState>> = _settingsState.asStateFlow()

    private val _settingsLoading = MutableStateFlow(true)
    val settingsLoading: StateFlow<Boolean> = _settingsLoading.asStateFlow()

    private val _settingsLoadError = MutableStateFlow<String?>(null)
    val settingsLoadError: StateFlow<String?> = _settingsLoadError.asStateFlow()

    private val _writing = MutableStateFlow<String?>(null)
    val writing: StateFlow<String?> = _writing.asStateFlow()

    val recentHistory: StateFlow<List<ChangeRecordEntity>> = container.history.observeRecent(10)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allHistory: StateFlow<List<ChangeRecordEntity>> = container.history.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val customPresets: StateFlow<List<PresetDefinition>> = container.presets.customPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val automationRules: StateFlow<List<AutomationRule>> = container.automationRepository.rules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _scanReport = MutableStateFlow<ScanReport?>(null)
    val scanReport: StateFlow<ScanReport?> = _scanReport.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _scanProgress = MutableStateFlow(0f to "Idle")
    val scanProgress: StateFlow<Pair<Float, String>> = _scanProgress.asStateFlow()

    private val _appsState = MutableStateFlow(AppsState())
    val appsState: StateFlow<AppsState> = _appsState.asStateFlow()

    private val _network = MutableStateFlow<NetworkSummary?>(null)
    val network: StateFlow<NetworkSummary?> = _network.asStateFlow()

    private val _privacy = MutableStateFlow(PrivacyUiState())
    val privacy: StateFlow<PrivacyUiState> = _privacy.asStateFlow()

    private val _audioStreams = MutableStateFlow<List<AudioStreamState>>(emptyList())
    val audioStreams: StateFlow<List<AudioStreamState>> = _audioStreams.asStateFlow()

    private val notifications = NotificationFeed

    private val _messages = Channel<AppMessage>(Channel.BUFFERED)
    val messages: Flow<AppMessage> = _messages.receiveAsFlow()

    private val _globalLoading = MutableStateFlow(false)
    val globalLoading: StateFlow<Boolean> = _globalLoading.asStateFlow()

    val tweaks: List<TweakWithState>
        get() = TweakDatabase.all().mapNotNull { tweak ->
            val state = _settingsState.value[SettingCatalog.find(tweak.settingId)?.id]
            val definition = SettingCatalog.find(tweak.settingId) ?: return@mapNotNull null
            TweakWithState(
                tweak = tweak,
                setting = definition,
                currentValue = state?.rawValue,
                available = state?.isAvailable == true && state?.isPresent == true,
                applied = com.ultimate.model.settingsValuesEquivalent(tweak.targetValue, state?.rawValue)
            )
        }

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            _globalLoading.value = true
            launch { loadDevice() }
            launch { loadSnapshot() }
            launch { refreshSettings() }
            _globalLoading.value = false
        }
    }

    suspend fun loadDevice() {
        try {
            val profile = withContext(Dispatchers.IO) { container.profiles.load() }
            _device.value = profile
        } catch (_: Throwable) {
        }
    }

    suspend fun loadSnapshot() {
        try {
            _snapshot.value = withContext(Dispatchers.IO) { metrics.snapshot() }
        } catch (_: Throwable) {
        }
    }

    fun refreshSettings() {
        viewModelScope.launch {
            _settingsLoading.value = true
            _settingsLoadError.value = null
            try {
                _settingsState.value = withContext(Dispatchers.IO) { settings.states() }
            } catch (t: Throwable) {
                _settingsLoadError.value = t.message ?: "Unable to read settings"
            } finally {
                _settingsLoading.value = false
            }
        }
    }

    fun writeSetting(
        definition: SettingDefinition,
        value: String,
        onResult: (SettingWriteResult) -> Unit = {}
    ) {
        if (_writing.value != null) return
        viewModelScope.launch {
            _writing.value = definition.id
            val result = withContext(Dispatchers.IO) { container.changes.apply(definition, value) }
            _writing.value = null
            onResult(result)
            if (!result.success) {
                _messages.send(AppMessage(result.message, true))
            } else {
                _messages.send(AppMessage("${definition.title}: applied and verified"))
            }
            refreshSettings()
            loadSnapshot()
        }
    }

    fun restoreHistory(record: ChangeRecordEntity, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { container.changes.restoreHistory(record) }
            refreshSettings()
            if (result == null) {
                onResult(false, "This change cannot be restored safely")
            } else {
                onResult(result.success, result.message)
                _messages.send(AppMessage(if (result.success) "Previous value restored" else result.message, !result.success))
            }
        }
    }

    fun deleteHistory(record: ChangeRecordEntity) {
        viewModelScope.launch {
            container.history.delete(record.id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch { container.history.clear() }
    }

    fun toggleFavorite(id: String) {
        viewModelScope.launch { container.appearance.toggleFavorite(id) }
    }

    fun setTheme(theme: com.ultimate.model.ThemePreset) { viewModelScope.launch { container.appearance.setTheme(theme) } }
    fun setAccent(argb: Long) { viewModelScope.launch { container.appearance.setAccent(argb) } }
    fun setGreeting(name: String) { viewModelScope.launch { container.appearance.setGreetingName(name) } }
    fun setMonitorProfile(profile: com.ultimate.model.MonitorProfile) { viewModelScope.launch { container.appearance.setMonitorProfile(profile) } }
    fun setReduceMotion(enabled: Boolean) { viewModelScope.launch { container.appearance.setReduceMotion(enabled) } }
    fun setForceDarkCustom(enabled: Boolean) { viewModelScope.launch { container.appearance.setForceDarkCustom(enabled) } }
    fun addSearch(query: String) { viewModelScope.launch { container.appearance.addSearchQuery(query) } }
    fun clearSearchHistory() { viewModelScope.launch { container.appearance.clearSearchHistory() } }

    fun runScan() {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            _scanProgress.value = 0f to "Starting"
            try {
                _scanReport.value = withContext(Dispatchers.IO) {
                    container.scanner.scan { progress, stage -> _scanProgress.value = progress to stage }
                }
            } catch (t: Throwable) {
                _messages.send(AppMessage(t.message ?: "Scan failed", true))
            } finally {
                _scanning.value = false
            }
            refreshSettings()
        }
    }

    fun loadApps(force: Boolean = false) {
        if (_appsState.value.loading) return
        viewModelScope.launch {
            _appsState.value = _appsState.value.copy(loading = true, error = null)
            try {
                val apps = withContext(Dispatchers.IO) { container.apps.load(force) }
                _appsState.value = AppsState(loading = false, apps = apps)
            } catch (t: Throwable) {
                _appsState.value = AppsState(loading = false, error = t.message ?: "Unable to list packages")
            }
        }
    }

    fun setAppEnabled(app: InstalledApp, enabled: Boolean, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { container.apps.setEnabled(app.packageName, enabled) }
            onResult(result.success, result.message)
            loadApps(force = true)
            refreshSettings()
        }
    }

    fun forceStop(app: InstalledApp, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { container.apps.forceStop(app.packageName) }
            onResult(result.success, result.message)
        }
    }

    fun loadNetwork() {
        viewModelScope.launch {
            _network.value = withContext(Dispatchers.IO) { runCatching { container.network.read() }.getOrNull() }
        }
    }

    fun loadAudio() {
        viewModelScope.launch {
            _audioStreams.value = withContext(Dispatchers.IO) { runCatching { container.audio.streams() }.getOrDefault(emptyList()) }
        }
    }

    fun setVolume(stream: Int, value: Int) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) { container.audio.setVolume(stream, value) }
            if (!success) _messages.send(AppMessage("The audio framework rejected that volume", true))
            loadAudio()
        }
    }

    fun audioDevices(): List<String> = runCatching { container.audio.outputDevices() }.getOrDefault(emptyList())
    fun dndLabel(): String = runCatching { container.audio.dndFilterLabel() }.getOrDefault("Not readable")
    fun networkDns(): String? = container.network.availableDnsInformation()

    fun loadPrivacy() {
        viewModelScope.launch {
            _privacy.value = PrivacyUiState(loading = true)
            try {
                val apps = withContext(Dispatchers.IO) { container.apps.load() }
                val perms = withContext(Dispatchers.IO) { container.permissions.summary(apps) }
                val snap = withContext(Dispatchers.IO) { container.privacy.snapshot(apps, perms) }
                _privacy.value = PrivacyUiState(loading = false, snapshot = snap)
            } catch (t: Throwable) {
                _privacy.value = PrivacyUiState(loading = false, error = t.message ?: "Unable to inspect privacy")
            }
        }
    }

    fun observeMetrics(profile: com.ultimate.model.MonitorProfile): Flow<DeviceSnapshot> =
        metrics.continuous(profile.intervalMs)

    fun refreshShizuku() { container.shizuku.refresh() }
    fun requestShizuku() { container.shizuku.requestPermission() }
    fun connectShizuku() { container.shizuku.connectUserService() }

    fun displayCapabilities() = container.display.capabilities()

    suspend fun readDisplayOverrides() = container.display.readOverrideState()
    suspend fun setDisplaySize(width: Int, height: Int) = container.display.setSize(width, height)
    suspend fun resetDisplaySize() = container.display.resetSize()
    suspend fun setDensity(dpi: Int) = container.display.setDensity(dpi)
    suspend fun resetDensity() = container.display.resetDensity()
    suspend fun readNightMode() = container.display.readNightMode()
    suspend fun setNightMode(mode: String) = container.display.setNightMode(mode)
    suspend fun toggleWifi(enable: Boolean) = container.display.toggleWifi(enable)

    fun executeCommand(command: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { settings.runCommand(command) }
            onResult(result.success, result.output)
            refreshSettings()
        }
    }

    fun presets(): List<PresetDefinition> = PresetCatalog.builtIn

    suspend fun previewPreset(preset: PresetDefinition): List<PresetDiffEntry> =
        withContext(Dispatchers.IO) { container.presetEngine.preview(preset) }

    suspend fun applyPreset(preset: PresetDefinition): PresetRunResult =
        withContext(Dispatchers.IO) { container.presetEngine.apply(preset) }.also {
            refreshSettings()
            loadSnapshot()
        }

    fun saveCustomPreset(name: String, tweakIds: Set<String>, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val actions = TweakDatabase.all().filter { it.id in tweakIds }.map {
                    com.ultimate.model.PresetAction(it.settingId, it.targetValue)
                }
                if (actions.isEmpty()) {
                    onResult(false, "Select at least one tweak")
                    return@launch
                }
                container.presets.save(
                    PresetDefinition(
                        id = "",
                        name = name,
                        description = "${actions.size} verified tweaks selected by you",
                        symbol = "tune",
                        actions = actions,
                        builtIn = false,
                        createdAt = System.currentTimeMillis()
                    )
                )
                onResult(true, "Preset saved")
            } catch (t: Throwable) {
                onResult(false, t.message ?: "Unable to save preset")
            }
        }
    }

    fun deletePreset(preset: PresetDefinition) {
        viewModelScope.launch { container.presets.delete(preset.id) }
    }

    fun saveAutomation(rule: AutomationRule, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                container.automationRepository.save(rule)
                onResult(true, "Automation saved")
            } catch (t: Throwable) {
                onResult(false, t.message ?: "Unable to save automation")
            }
        }
    }

    fun deleteAutomation(rule: AutomationRule) {
        viewModelScope.launch { container.automationRepository.delete(rule) }
    }

    fun runAutomation(manual: Boolean = true, onResult: (String) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { container.automation.runAll(manual) }
                val message = if (result.triggered == 0) {
                    "No automation conditions matched"
                } else {
                    "${result.succeeded} succeeded, ${result.failed} failed"
                }
                onResult(message)
                _messages.send(AppMessage(message, result.failed > 0))
            } catch (t: Throwable) {
                onResult(t.message ?: "Automation run failed")
            }
        }
    }

    fun createBackup(onResult: (String?, String) -> Unit) {
        viewModelScope.launch {
            try {
                val profile = _device.value ?: withContext(Dispatchers.IO) { container.profiles.load() }
                val backup = withContext(Dispatchers.IO) {
                    container.backups.createBackup(profile.displayName, profile.androidRelease)
                }
                onResult(container.backups.encode(backup), "Backup created")
            } catch (t: Throwable) {
                onResult(null, t.message ?: "Unable to create backup")
            }
        }
    }

    fun parseBackup(text: String, onResult: (ImportPreview?, String) -> Unit) {
        val decoded = container.backups.decode(text)
        decoded.fold(
            onSuccess = { backup ->
                val preview = container.backups.preview(backup)
                onResult(preview, "Backup validated")
            },
            onFailure = { onResult(null, it.message ?: "Invalid backup") }
        )
    }

    fun importBackup(preview: ImportPreview, restoreSettings: Boolean, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val presetCount = withContext(Dispatchers.IO) { container.backups.importPresets(preview) }
                val messages = if (restoreSettings) {
                    withContext(Dispatchers.IO) { container.backups.restoreSettings(preview.compatibleSettings) }
                } else emptyList()
                refreshSettings()
                onResult(
                    buildString {
                        append("Imported $presetCount preset(s)")
                        if (messages.isNotEmpty()) append(". ${messages.size} settings processed")
                    }
                )
            } catch (t: Throwable) {
                onResult(t.message ?: "Import failed")
            }
        }
    }

    fun notifications(): StateFlow<List<com.ultimate.model.NotificationSummary>> = notifications.active
    fun notificationConnection(): StateFlow<Boolean> = notifications.connected
    fun notificationHistory(): StateFlow<List<com.ultimate.model.NotificationSummary>> = notifications.history
    fun clearNotificationHistory() = notifications.clearHistory()
    fun cancelNotification(key: String) = notifications.cancel(key)

    fun openSettingsIntent(action: String): android.content.Intent? = try {
        android.content.Intent(action).apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }
    } catch (_: Throwable) {
        null
    }

    fun canWriteSettings(): Boolean = SpecialAccess.canWriteSettings(getApplication())
    fun notificationAccess(): Boolean = SpecialAccess.notificationListenerGranted(getApplication())
    fun usageAccess(): Boolean = SpecialAccess.usageAccess(getApplication())
    fun dndAccess(): Boolean = SpecialAccess.dndAccess(getApplication())
    fun batteryOptimizationIgnored(): Boolean = SpecialAccess.batteryOptimizationIgnored(getApplication())

    fun buildSearchResults(query: String): List<SearchHit> {
        if (query.isBlank()) return emptyList()
        val needle = query.trim()
        val settingMatches = SettingCatalog.search(needle).take(30).map { def ->
            SearchHit.Setting(def, _settingsState.value[def.id])
        }
        val tweakMatches = TweakDatabase.all().filter { it.searchableText().contains(needle, true) }.take(8).map {
            SearchHit.Tweak(it)
        }
        val presetMatches = (PresetCatalog.builtIn + customPresets.value)
            .filter { it.searchableText().contains(needle, true) }.take(6).map { SearchHit.Preset(it) }
        return settingMatches + tweakMatches + presetMatches
    }
}

sealed interface SearchHit {
    data class Setting(val definition: SettingDefinition, val state: SettingValueState?) : SearchHit
    data class Tweak(val tweak: com.ultimate.model.TweakDefinition) : SearchHit
    data class Preset(val preset: PresetDefinition) : SearchHit
}