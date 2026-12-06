package com.ultimate.system.settings

import android.content.Context
import android.provider.Settings
import android.os.Build
import com.ultimate.model.ScanCategoryResult
import com.ultimate.model.ScanReport
import com.ultimate.model.SettingCatalog
import com.ultimate.model.SettingNamespace
import com.ultimate.system.device.DeviceProfileProvider
import com.ultimate.system.permissions.SpecialAccess
import com.ultimate.system.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.SystemClock

class SettingsScanner(
    private val context: Context,
    private val settings: SettingsController,
    private val shizuku: ShizukuManager,
    private val profiles: DeviceProfileProvider
) {

    suspend fun scan(onProgress: (Float, String) -> Unit): ScanReport = withContext(Dispatchers.IO) {
        val started = SystemClock.elapsedRealtime()
        onProgress(0.04f, "Reading device profile")
        val device = profiles.load()

        val namespaceResults = mutableListOf<ScanCategoryResult>()
        SettingNamespace.entries.forEachIndexed { index, namespace ->
            val base = 0.12f + index * 0.17f
            onProgress(base, "Reading ${namespace.label}")
            val values = settings.readNamespace(namespace)
            val curated = SettingCatalog.byNamespace(namespace)
            val writable = curated.count { it.writable && values.containsKey(it.key) }
            val readOnly = curated.count { !it.writable && values.containsKey(it.key) }
            namespaceResults += ScanCategoryResult(
                namespace = namespace,
                discovered = values.size,
                readable = values.size,
                curatedWritable = writable,
                curatedReadOnly = readOnly,
                sampleKeys = values.keys.sorted().take(12)
            )
        }

        onProgress(0.68f, "Checking privileged access")
        shizuku.refresh()
        val shizukuStatus = shizuku.status.value
        val specialAccess = buildList {
            add("WRITE_SETTINGS: ${if (Settings.System.canWrite(context)) "granted" else "not granted"}")
            add(
                "WRITE_SECURE_SETTINGS: " + if (
                    context.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                ) "granted" else "not granted"
            )
            add("Notification listener: ${if (SpecialAccess.notificationListenerGranted(context)) "granted" else "not granted"}")
            add("Do Not Disturb access: ${if (SpecialAccess.dndAccess(context)) "granted" else "not granted"}")
            add("Shizuku: ${shizukuStatus.headline}")
            add("Root binary: ${if (device.isRootAvailable) "detected (not used)" else "not detected"}")
        }

        onProgress(0.86f, "Classifying catalog")
        val namespaces = SettingNamespace.entries.associateWith { settings.readNamespace(it) }
        var available = 0
        var writable = 0
        var readOnly = 0
        var unsupported = 0
        SettingCatalog.entries.forEach { def ->
            val present = namespaces[def.namespace].orEmpty().containsKey(def.key)
            val feature = def.requiresFeature?.let { context.packageManager.hasSystemFeature(it) } ?: true
            if (present && feature && def.supportsApi(Build.VERSION.SDK_INT)) {
                available++
                if (def.writable) writable++ else readOnly++
            } else {
                unsupported++
            }
        }

        onProgress(1f, "Report ready")
        ScanReport(
            device = device,
            timestamp = System.currentTimeMillis(),
            namespaces = namespaceResults,
            curatedTotal = SettingCatalog.entries.size,
            curatedAvailable = available,
            curatedWritable = writable,
            curatedReadOnly = readOnly,
            curatedUnsupported = unsupported,
            shizukuAvailable = shizukuStatus.binderAvailable,
            shizukuPermission = shizukuStatus.permissionGranted,
            rootAvailable = device.isRootAvailable,
            specialAccessSummary = specialAccess,
            durationMs = SystemClock.elapsedRealtime() - started
        )
    }

    fun oemPackages(): List<String> {
        val pm = context.packageManager
        return pm.getInstalledPackages(0).mapNotNull { it.packageName }.filter { pkg ->
            val lower = pkg.lowercase()
            lower.contains("samsung") || lower.contains("sec.android") ||
                lower.contains("miui") || lower.contains("xiaomi") ||
                lower.contains("oneplus") || lower.contains("oplus") ||
                lower.contains("realme") || lower.contains("motorola") ||
                lower.contains("nothing") || lower.contains("asus")
        }.take(20)
    }
}
