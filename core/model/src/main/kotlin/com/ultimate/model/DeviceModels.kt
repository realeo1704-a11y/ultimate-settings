package com.ultimate.model

data class DeviceProfile(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val product: String,
    val androidRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val supportedAbis: List<String>,
    val oemSkin: OemSkin,
    val isRootAvailable: Boolean,
    val hasTelephony: Boolean,
    val hasWifi: Boolean,
    val hasBluetooth: Boolean,
    val hasNfc: Boolean,
    val hasUwb: Boolean,
    val hasFingerprint: Boolean,
    val displayWidthPx: Int,
    val displayHeightPx: Int,
    val displayDensityDpi: Int
) {
    val displayName: String
        get() = "${manufacturer.ifBlank { brand }.replaceFirstChar { it.uppercase() }} ${model}"
}

data class ScanCategoryResult(
    val namespace: SettingNamespace,
    val discovered: Int,
    val readable: Int,
    val curatedWritable: Int,
    val curatedReadOnly: Int,
    val sampleKeys: List<String>
)

data class ScanReport(
    val device: DeviceProfile,
    val timestamp: Long,
    val namespaces: List<ScanCategoryResult>,
    val curatedTotal: Int,
    val curatedAvailable: Int,
    val curatedWritable: Int,
    val curatedReadOnly: Int,
    val curatedUnsupported: Int,
    val shizukuAvailable: Boolean,
    val shizukuPermission: Boolean,
    val rootAvailable: Boolean,
    val specialAccessSummary: List<String>,
    val durationMs: Long
) {
    val discoveredTotal: Int get() = namespaces.sumOf { it.discovered }
    val readableTotal: Int get() = namespaces.sumOf { it.readable }
}

data class PermissionSummary(
    val name: String,
    val granted: Boolean,
    val apps: Int,
    val kind: PermissionKind
)

enum class PermissionKind {
    CAMERA,
    MICROPHONE,
    LOCATION,
    CONTACTS,
    FILES,
    NOTIFICATIONS,
    ACCESSIBILITY,
    DEVICE_ADMIN,
    VPN,
    SPECIAL
}

data class InstalledApp(
    val packageName: String,
    val label: String,
    val versionName: String?,
    val versionCode: Long,
    val isSystem: Boolean,
    val isEnabled: Boolean,
    val isSuspended: Boolean,
    val uid: Int,
    val targetSdk: Int,
    val minSdk: Int,
    val installedAt: Long,
    val updatedAt: Long,
    val apkSizeBytes: Long,
    val grantedPermissions: List<String>,
    val requestedPermissions: List<String>,
    val installer: String?,
    val hasLaunchIntent: Boolean
)

data class NotificationSummary(
    val packageName: String,
    val appLabel: String,
    val channelId: String?,
    val channelName: String?,
    val title: String?,
    val text: String?,
    val ongoing: Boolean,
    val clearable: Boolean,
    val postedAt: Long,
    val priority: Int,
    val key: String = ""
)

data class AudioStreamState(
    val streamType: Int,
    val label: String,
    val current: Int,
    val min: Int,
    val max: Int,
    val muted: Boolean
)

data class NetworkSummary(
    val connected: Boolean,
    val transport: String,
    val wifiEnabled: Boolean,
    val wifiSsid: String?,
    val wifiFrequencyMhz: Int?,
    val wifiLinkSpeedMbps: Int?,
    val mobileDataType: String?,
    val mobileNetworkOperator: String?,
    val privateDnsActive: Boolean,
    val privateDnsHost: String?,
    val vpnActive: Boolean,
    val airplaneMode: Boolean,
    val nfcEnabled: Boolean,
    val uwbSupported: Boolean,
    val hotspotActive: Boolean?,
    val gpsEnabled: Boolean,
    val bluetoothEnabled: Boolean,
    val bluetoothName: String?,
    val rxBytes: Long,
    val txBytes: Long
)

data class SystemCapability(
    val id: String,
    val title: String,
    val detail: String,
    val access: AccessMethod,
    val available: Boolean
)

data class RiskAssessment(
    val title: String,
    val currentValue: String,
    val targetValue: String,
    val consequences: List<String>,
    val recovery: String,
    val risk: RiskLevel
)