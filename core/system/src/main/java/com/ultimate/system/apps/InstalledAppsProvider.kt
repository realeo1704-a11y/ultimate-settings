package com.ultimate.system.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.ultimate.model.InstalledApp
import com.ultimate.system.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class AppOperationResult(
    val success: Boolean,
    val message: String,
    val commandOutput: String = ""
)

class InstalledAppsProvider(
    private val context: Context,
    private val shizuku: ShizukuManager
) {
    @Volatile private var cache: List<InstalledApp> = emptyList()
    @Volatile private var cacheAt: Long = 0L

    suspend fun load(force: Boolean = false): List<InstalledApp> = withContext(Dispatchers.IO) {
        if (!force && cache.isNotEmpty() && System.currentTimeMillis() - cacheAt < 60_000L) {
            return@withContext cache
        }
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val packages = pm.getInstalledPackages(
            PackageManager.GET_PERMISSIONS or PackageManager.MATCH_DISABLED_COMPONENTS
        )
        val apps = packages.mapNotNull { packageInfo -> packageInfo.toInstalledApp(pm) }
            .sortedWith(compareByDescending<InstalledApp> { it.isSystem }.thenBy { it.label.lowercase(Locale.getDefault()) })
        cache = apps
        cacheAt = System.currentTimeMillis()
        apps
    }

    fun cached(): List<InstalledApp> = cache

    fun find(packageName: String): InstalledApp? = cache.firstOrNull { it.packageName == packageName }

    suspend fun setEnabled(packageName: String, enabled: Boolean): AppOperationResult {
        if (!packageName.matches(Regex("[A-Za-z0-9_.]+"))) {
            return AppOperationResult(false, "Invalid package name")
        }
        if (packageName == context.packageName) {
            return AppOperationResult(false, "The control center cannot disable itself")
        }
        if (packageName in PROTECTED_PACKAGES) {
            return AppOperationResult(false, "This package is a protected core Android component")
        }
        if (!shizuku.status.value.ready) {
            return AppOperationResult(false, "Shizuku is required to change package enabled state")
        }
        val command = if (enabled) {
            "pm enable --user 0 '$packageName'"
        } else {
            "pm disable-user --user 0 '$packageName'"
        }
        val result = shizuku.execute(command)
        if (!result.success) {
            return AppOperationResult(false, result.output.ifBlank { "Package manager rejected the operation" }, result.output)
        }
        val verified = verifyEnabledState(packageName) == enabled
        return AppOperationResult(
            success = verified,
            message = if (verified) {
                if (enabled) "Application enabled and verified" else "Application disabled and verified"
            } else {
                "The command completed but the package state could not be verified"
            },
            commandOutput = result.output
        )
    }

    suspend fun forceStop(packageName: String): AppOperationResult {
        if (!packageName.matches(Regex("[A-Za-z0-9_.]+"))) {
            return AppOperationResult(false, "Invalid package name")
        }
        if (!shizuku.status.value.ready) {
            return AppOperationResult(false, "Shizuku is required to stop another application")
        }
        val result = shizuku.execute("am force-stop '$packageName'")
        return AppOperationResult(result.success, if (result.success) "Force-stop command completed" else result.output, result.output)
    }

    fun isProtected(packageName: String): Boolean =
        packageName == context.packageName || packageName in PROTECTED_PACKAGES

    fun launchIntent(packageName: String) = try {
        context.packageManager.getLaunchIntentForPackage(packageName)
    } catch (_: Throwable) {
        null
    }

    private fun verifyEnabledState(packageName: String): Boolean? = try {
        val info = context.packageManager.getApplicationInfo(packageName, 0)
        info.enabled
    } catch (_: Throwable) {
        false
    }

    @Suppress("DEPRECATION")
    private fun PackageInfo.toInstalledApp(pm: PackageManager): InstalledApp? {
        val info = applicationInfo ?: return null
        val requested = requestedPermissions?.toList().orEmpty()
        val flags = requestedPermissionsFlags
        val granted = if (flags != null && flags.size == requested.size) {
            requested.filterIndexed { index, _ ->
                flags[index] and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
            }
        } else {
            requested.filter { pm.checkPermission(it, packageName) == PackageManager.PERMISSION_GRANTED }
        }
        val apks = buildList {
            add(File(info.sourceDir))
            if (Build.VERSION.SDK_INT >= 21) {
                info.splitSourceDirs?.forEach { add(File(it)) }
            }
        }
        val apkSize = apks.sumOf { file -> file.length() }
        val launchIntent = pm.getLaunchIntentForPackage(packageName)
        val installer = try {
            if (Build.VERSION.SDK_INT >= 30) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                pm.getInstallerPackageName(packageName)
            }
        } catch (_: Throwable) {
            null
        }
        return InstalledApp(
            packageName = packageName,
            label = info.loadLabel(pm)?.toString()?.ifBlank { packageName } ?: packageName,
            versionName = versionName,
            versionCode = if (Build.VERSION.SDK_INT >= 28) longVersionCode else versionCode.toLong(),
            isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            isEnabled = info.enabled,
            isSuspended = false,
            uid = info.uid,
            targetSdk = info.targetSdkVersion,
            minSdk = info.minSdkVersion,
            installedAt = firstInstallTime,
            updatedAt = lastUpdateTime,
            apkSizeBytes = apkSize,
            grantedPermissions = granted,
            requestedPermissions = requested,
            installer = installer,
            hasLaunchIntent = launchIntent != null
        )
    }

    companion object {
        private val PROTECTED_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.android.providers.settings",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller"
        )
    }
}
