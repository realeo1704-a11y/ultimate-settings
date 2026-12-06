package com.ultimate.settings

import android.content.Context
import com.ultimate.data.automation.AutomationEngine
import com.ultimate.data.backup.BackupManager
import com.ultimate.data.db.UltimateDatabase
import com.ultimate.data.preferences.AppearancePreferencesRepository
import com.ultimate.data.repository.AutomationRepository
import com.ultimate.data.repository.ChangeManager
import com.ultimate.data.repository.HistoryRepository
import com.ultimate.data.repository.PresetEngine
import com.ultimate.data.repository.PresetRepository
import com.ultimate.system.apps.InstalledAppsProvider
import com.ultimate.system.audio.AudioInfoProvider
import com.ultimate.system.device.DeviceMetricsProvider
import com.ultimate.system.device.DeviceProfileProvider
import com.ultimate.system.display.DisplaySystemController
import com.ultimate.system.network.NetworkInfoProvider
import com.ultimate.system.permissions.PermissionInspector
import com.ultimate.system.privacy.PrivacyInfoProvider
import com.ultimate.system.settings.SettingsController
import com.ultimate.system.settings.SettingsScanner
import com.ultimate.system.shizuku.ShizukuManager

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val shizuku = ShizukuManager(appContext)
    val settings = SettingsController(appContext, shizuku)
    val database = UltimateDatabase.get(appContext)

    val history = HistoryRepository(database.historyDao())
    val presets = PresetRepository(database.presetDao())
    val automationRepository = AutomationRepository(database.automationDao())
    val changes = ChangeManager(settings, history)
    val presetEngine = PresetEngine(settings, changes)

    val appearance = AppearancePreferencesRepository(appContext)
    val backups = BackupManager(settings, presets, history, changes)

    val profiles = DeviceProfileProvider(appContext)
    val metrics = DeviceMetricsProvider(appContext)
    val network = NetworkInfoProvider(appContext)
    val audio = AudioInfoProvider(appContext)
    val apps = InstalledAppsProvider(appContext, shizuku)
    val permissions = PermissionInspector(appContext)
    val privacy = PrivacyInfoProvider(appContext)
    val display = DisplaySystemController(appContext, shizuku)
    val scanner = SettingsScanner(appContext, settings, shizuku, profiles)
    val automation = AutomationEngine(
        appContext,
        automationRepository,
        changes,
        history,
        shizuku,
        network
    )

    val automationEngine: AutomationEngine get() = automation
}
