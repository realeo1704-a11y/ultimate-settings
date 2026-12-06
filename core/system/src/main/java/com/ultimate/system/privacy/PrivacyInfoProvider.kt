package com.ultimate.system.privacy

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import com.ultimate.model.InstalledApp
import com.ultimate.model.PermissionKind
import com.ultimate.model.PermissionSummary
import com.ultimate.system.permissions.SpecialAccess

data class PrivacySnapshot(
    val summaries: List<PermissionSummary>,
    val cameraApps: List<InstalledApp>,
    val microphoneApps: List<InstalledApp>,
    val locationApps: List<InstalledApp>,
    val contactsApps: List<InstalledApp>,
    val administrators: List<String>,
    val accessibilityServices: List<String>,
    val notificationAccessGranted: Boolean,
    val vpnActive: Boolean,
    val privateDnsHost: String?,
    val developmentSettings: Boolean,
    val adbEnabled: Boolean
)

class PrivacyInfoProvider(private val context: Context) {

    suspend fun snapshot(apps: List<InstalledApp>, permissions: List<PermissionSummary>): PrivacySnapshot {
        val pm = context.packageManager
        fun appsWith(permission: String): List<InstalledApp> =
            apps.filter { it.grantedPermissions.contains(permission) }

        val accessibilityManager =
            context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val services = accessibilityManager
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .mapNotNull { info ->
                info.resolveInfo?.serviceInfo?.let { serviceInfo ->
                    val label = serviceInfo.loadLabel(pm)?.toString()?.ifBlank { null }
                    label ?: serviceInfo.packageName
                }
            }
            .distinct()

        val administrators = try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            dpm.activeAdmins.orEmpty().map { it.packageName }.distinct()
        } catch (_: Throwable) {
            emptyList()
        }

        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = connectivity.activeNetwork?.let { connectivity.getNetworkCapabilities(it) }
        val link = connectivity.activeNetwork?.let { connectivity.getLinkProperties(it) }
        val adb = Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        val development =
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1

        return PrivacySnapshot(
            summaries = permissions,
            cameraApps = appsWith(android.Manifest.permission.CAMERA),
            microphoneApps = appsWith(android.Manifest.permission.RECORD_AUDIO),
            locationApps = appsWith(android.Manifest.permission.ACCESS_FINE_LOCATION),
            contactsApps = appsWith(android.Manifest.permission.READ_CONTACTS),
            administrators = administrators,
            accessibilityServices = services,
            notificationAccessGranted = SpecialAccess.notificationListenerGranted(context),
            vpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true,
            privateDnsHost = try { link?.privateDnsServerName } catch (_: Throwable) { null },
            developmentSettings = development,
            adbEnabled = adb
        )
    }
}
