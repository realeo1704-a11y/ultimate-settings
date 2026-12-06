package com.ultimate.model

import kotlinx.serialization.Serializable

@Serializable
enum class SettingNamespace(val folder: String) {
    SYSTEM("system"),
    GLOBAL("global"),
    SECURE("secure");

    val label: String
        get() = when (this) {
            SYSTEM -> "Settings.System"
            GLOBAL -> "Settings.Global"
            SECURE -> "Settings.Secure"
        }
}

@Serializable
enum class SettingValueType {
    BOOLEAN,
    INTEGER,
    FLOAT,
    TEXT,
    CHOICE,
    READ_ONLY
}

@Serializable
enum class AccessMethod(val label: String, val shortLabel: String) {
    STANDARD("Android SDK", "SDK"),
    WRITE_SETTINGS("Write Settings permission", "WRITE_SETTINGS"),
    SHIZUKU("Shizuku / ADB", "SHIZUKU"),
    SYSTEM_UI("System UI command", "SYSTEM"),
    ROOT("Root shell", "ROOT"),
    READ_ONLY("Read only", "READ")
}

@Serializable
enum class AccessTier {
    STANDARD,
    SPECIAL_PERMISSION,
    SHIZUKU,
    ROOT,
    UNAVAILABLE
}

@Serializable
enum class RiskLevel(val label: String) {
    NONE("Safe"),
    LOW("Low"),
    MEDIUM("Moderate"),
    HIGH("High"),
    CRITICAL("Critical")
}

@Serializable
enum class SettingCategory(
    val label: String,
    val description: String,
    val symbol: String
) {
    DISPLAY("Display", "Brightness, resolution, refresh rate and panels", "smartphone"),
    ANIMATION("Animation", "Window, transition and animator time scales", "animation"),
    PERFORMANCE("Performance", "CPU, memory, thermal state and rendering", "speed"),
    BATTERY("Battery", "Power state, charging and energy controls", "battery_5_bar"),
    NETWORK("Network", "Connectivity, DNS, radio and tethering", "wifi"),
    AUDIO("Audio", "Volumes, routing, haptics and effects", "graphic_eq"),
    NOTIFICATIONS("Notifications", "Channels, interruptions and indicator policies", "notifications"),
    PRIVACY("Privacy", "Sensors, permissions and protected surfaces", "shield"),
    DEVELOPER("Developer", "Developer options and debugging controls", "code"),
    SYSTEM("System", "Core Android behaviour and hidden framework settings", "settings_suggest"),
    UI("Interface", "Touches, rotation, immersive mode and system bars", "palette"),
    OEM("Manufacturer", "Controls exposed by your device maker", "devices_other")
}

@Serializable
enum class ThemePreset(
    val label: String,
    val subtitle: String
) {
    DYNAMIC("Dynamic", "Wallpaper colours"),
    LIGHT("Light", "Clean and bright"),
    DARK("Dark", "Balanced dark surfaces"),
    AMOLED("Pure Black", "True black AMOLED"),
    MIDNIGHT("Midnight", "Deep navy, cool accents"),
    GRAPHITE("Graphite", "Neutral, editorial"),
    OCEAN("Ocean Blue", "Calm aquatic blue"),
    VIOLET("Violet", "Energetic purple"),
    EMERALD("Emerald", "Natural green"),
    CUSTOM("Custom", "Your accent colour")
}

@Serializable
enum class MonitorProfile(val label: String, val intervalMs: Long) {
    LIGHT("Light", 5_000L),
    STANDARD("Standard", 2_000L),
    DETAILED("Detailed", 1_000L)
}

@Serializable
enum class OemSkin(val label: String) {
    PIXEL("Google Pixel UI"),
    SAMSUNG("Samsung One UI"),
    XIAOMI("Xiaomi HyperOS / MIUI"),
    ONEPLUS("OnePlus OxygenOS"),
    OPPO("OPPO ColorOS"),
    REALME("Realme UI"),
    MOTOROLA("Motorola My UX"),
    NOTHING("Nothing OS"),
    ASUS("ASUS ZenUI"),
    STOCK("AOSP"),
    UNKNOWN("Android")
}

@Serializable
enum class AutomationConditionType(
    val label: String,
    val description: String
) {
    BATTERY_BELOW("Battery below", "Triggers when the battery drops below a percentage"),
    BATTERY_ABOVE("Battery above", "Triggers when the battery reaches a percentage"),
    CHARGING("While charging", "Triggers while the device is plugged in"),
    NOT_CHARGING("While not charging", "Triggers when the device is on battery"),
    TIME_WINDOW("Time window", "Triggers between two local times")
}

@Serializable
enum class AutomationActionType(
    val label: String,
    val description: String
) {
    SET_SETTING("Change a setting", "Applies a supported catalog setting with Shizuku"),
    WIFI_ON("Wi-Fi on", "Enables Wi-Fi through the privileged shell"),
    WIFI_OFF("Wi-Fi off", "Disables Wi-Fi through the privileged shell"),
    OPEN_APP("Open this app", "Brings the control center to the foreground")
}
