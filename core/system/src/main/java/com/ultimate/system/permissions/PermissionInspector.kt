package com.ultimate.system.permissions

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.view.accessibility.AccessibilityManager
import com.ultimate.model.PermissionKind
import com.ultimate.model.PermissionSummary

class PermissionInspector(private val context: Context) {

    suspend fun summary(installedApps: List<com.ultimate.model.InstalledApp>): List<PermissionSummary> {
        fun count(permission: String): Int = installedApps.count { app ->
            app.grantedPermissions.contains(permission)
        }

        val accessibilityManager =
            context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val accessibilityCount = accessibilityManager
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .size
        val adminCount = try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            dpm.activeAdmins?.size ?: 0
        } catch (_: Throwable) {
            0
        }
        val notificationsEnabled =
            androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()

        return listOf(
            PermissionSummary("Camera", count(android.Manifest.permission.CAMERA) > 0, count(android.Manifest.permission.CAMERA), PermissionKind.CAMERA),
            PermissionSummary("Microphone", count(android.Manifest.permission.RECORD_AUDIO) > 0, count(android.Manifest.permission.RECORD_AUDIO), PermissionKind.MICROPHONE),
            PermissionSummary("Location", count(android.Manifest.permission.ACCESS_FINE_LOCATION) > 0, count(android.Manifest.permission.ACCESS_FINE_LOCATION), PermissionKind.LOCATION),
            PermissionSummary("Contacts", count(android.Manifest.permission.READ_CONTACTS) > 0, count(android.Manifest.permission.READ_CONTACTS), PermissionKind.CONTACTS),
            PermissionSummary("Files & media", count(android.Manifest.permission.READ_EXTERNAL_STORAGE) > 0, count(android.Manifest.permission.READ_EXTERNAL_STORAGE), PermissionKind.FILES),
            PermissionSummary("Notifications", notificationsEnabled, installedApps.size, PermissionKind.NOTIFICATIONS),
            PermissionSummary("Accessibility services", accessibilityCount > 0, accessibilityCount, PermissionKind.ACCESSIBILITY),
            PermissionSummary("Device administrators", adminCount > 0, adminCount, PermissionKind.DEVICE_ADMIN),
            PermissionSummary("Notification access", SpecialAccess.notificationListenerGranted(context), 1, PermissionKind.SPECIAL)
        )
    }
}
