package com.ultimate.system.device

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.ultimate.model.DeviceProfile
import com.ultimate.model.OemSkin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class DeviceProfileProvider(private val context: Context) {

    suspend fun load(checkRoot: Boolean = true): DeviceProfile = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val display = wm.defaultDisplay
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        display.getRealMetrics(metrics)

        DeviceProfile(
            manufacturer = sanitize(Build.MANUFACTURER),
            brand = sanitize(Build.BRAND),
            model = sanitize(Build.MODEL),
            device = sanitize(Build.DEVICE),
            product = sanitize(Build.PRODUCT),
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH ?: "Unknown",
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            oemSkin = detectSkin(),
            isRootAvailable = if (checkRoot) rootBinaryDetected() else false,
            hasTelephony = pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY),
            hasWifi = pm.hasSystemFeature(PackageManager.FEATURE_WIFI),
            hasBluetooth = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH),
            hasNfc = pm.hasSystemFeature(PackageManager.FEATURE_NFC),
            hasUwb = Build.VERSION.SDK_INT >= 31 && pm.hasSystemFeature(PackageManager.FEATURE_UWB),
            hasFingerprint = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT),
            displayWidthPx = metrics.widthPixels,
            displayHeightPx = metrics.heightPixels,
            displayDensityDpi = metrics.densityDpi
        )
    }

    fun detectSkin(): OemSkin {
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase(Locale.ROOT)
        val brand = Build.BRAND.orEmpty().lowercase(Locale.ROOT)
        val haystack = "$manufacturer $brand ${Build.DISPLAY.orEmpty()}".lowercase(Locale.ROOT)
        return when {
            manufacturer.contains("google") -> OemSkin.PIXEL
            manufacturer.contains("samsung") -> OemSkin.SAMSUNG
            manufacturer.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco") -> OemSkin.XIAOMI
            manufacturer.contains("oneplus") -> OemSkin.ONEPLUS
            manufacturer.contains("oppo") -> OemSkin.OPPO
            manufacturer.contains("realme") -> OemSkin.REALME
            manufacturer.contains("motorola") -> OemSkin.MOTOROLA
            manufacturer.contains("nothing") -> OemSkin.NOTHING
            manufacturer.contains("asus") -> OemSkin.ASUS
            haystack.contains("one ui") -> OemSkin.SAMSUNG
            haystack.contains("hyperos") || haystack.contains("miui") -> OemSkin.XIAOMI
            haystack.contains("oxygenos") -> OemSkin.ONEPLUS
            haystack.contains("coloros") -> OemSkin.OPPO
            else -> OemSkin.STOCK
        }
    }

    private fun rootBinaryDetected(): Boolean {
        val knownPaths = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
            "/system/app/Superuser.apk", "/system/app/SuperSU"
        )
        if (knownPaths.any { File(it).exists() }) return true
        return try {
            val process = ProcessBuilder("which", "su").redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor()
            output.lineSequence().any { it.trim().endsWith("/su") }
        } catch (_: Throwable) {
            false
        }
    }

    private fun sanitize(value: String?): String =
        value.orEmpty().trim().ifBlank { "Unknown" }
}
