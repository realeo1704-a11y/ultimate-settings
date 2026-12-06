package com.ultimate.model

object TweakDatabase {

    private fun t(
        id: String,
        settingId: String,
        title: String,
        description: String,
        category: SettingCategory,
        targetValue: String,
        risk: RiskLevel = RiskLevel.LOW,
        tags: List<String> = emptyList(),
        isRecommended: Boolean = false,
        requiresShizuku: Boolean = true
    ) = TweakDefinition(
        id = id,
        settingId = settingId,
        title = title,
        description = description,
        category = category,
        targetValue = targetValue,
        risk = risk,
        tags = tags,
        isRecommended = isRecommended,
        requiresShizuku = requiresShizuku
    )

    val entries: List<TweakDefinition> = listOf(
        t(
            "smooth_display", "peak_refresh_rate", "Unlock a higher refresh rate",
            "Requests the panel's high-refresh profile. If the hardware supports 120 Hz, scrolling and gestures feel dramatically smoother.",
            SettingCategory.DISPLAY, "120", RiskLevel.MEDIUM,
            tags = listOf("120hz", "smooth", "display", "refresh"), isRecommended = true
        ),
        t(
            "balanced_display", "peak_refresh_rate", "Lock a balanced 90 Hz",
            "A middle ground between fluidity and power use on adaptive panels.",
            SettingCategory.DISPLAY, "90", RiskLevel.MEDIUM, tags = listOf("90hz", "balance")
        ),
        t(
            "battery_display", "peak_refresh_rate", "Cap refresh at 60 Hz",
            "Reduces display power on high-refresh panels. Motion becomes less fluid.",
            SettingCategory.DISPLAY, "60", RiskLevel.MEDIUM, tags = listOf("battery", "60hz")
        ),
        t(
            "max_display", "peak_refresh_rate", "Maximum refresh rate",
            "Requests the highest peak rate exposed by this catalog. Clamped by the panel.",
            SettingCategory.DISPLAY, "165", RiskLevel.MEDIUM, tags = listOf("max", "refresh"),
            isRecommended = true
        ),
        t(
            "adaptive_brightness", "screen_brightness_mode", "Adaptive brightness",
            "Let Android balance the panel against ambient light.",
            SettingCategory.DISPLAY, "1", tags = listOf("auto", "brightness"), isRecommended = true,
            requiresShizuku = false
        ),
        t(
            "short_screen_timeout", "screen_off_timeout", "30 second screen timeout",
            "Turns the display off sooner to save power and protect privacy.",
            SettingCategory.DISPLAY, "30000", tags = listOf("timeout", "battery", "privacy")
        ),
        t(
            "long_screen_timeout", "screen_off_timeout", "5 minute screen timeout",
            "Useful for reading, dashboards and development.",
            SettingCategory.DISPLAY, "300000", tags = listOf("timeout", "reading")
        ),
        t(
            "aod_on", "doze_always_on", "Enable always-on display",
            "Keeps ambient information visible on supported OLED hardware.",
            SettingCategory.DISPLAY, "1", RiskLevel.MEDIUM, tags = listOf("aod", "ambient")
        ),
        t(
            "aod_off", "doze_always_on", "Disable always-on display",
            "Turns off ambient information to reduce idle power consumption.",
            SettingCategory.DISPLAY, "0", tags = listOf("aod", "battery")
        ),
        t(
            "bigger_text", "font_scale", "Larger system text",
            "Increases text size across the interface for easier reading.",
            SettingCategory.DISPLAY, "1.15", tags = listOf("font", "accessibility", "text")
        ),
        t(
            "compact_text", "font_scale", "Compact system text",
            "Fits more content on screen with slightly tighter typography.",
            SettingCategory.DISPLAY, "0.9", tags = listOf("font", "compact", "text")
        ),
        t(
            "high_contrast", "high_text_contrast_enabled", "High contrast text",
            "Adds stronger text outlines and contrast in supported apps.",
            SettingCategory.DISPLAY, "1", tags = listOf("accessibility", "contrast")
        ),
        t(
            "fast_window_animations", "window_animation_scale", "Snappy window animations",
            "Speeds up app opening and window changes without disabling animation.",
            SettingCategory.ANIMATION, "0.5", tags = listOf("fast", "window", "speed"),
            isRecommended = true, requiresShizuku = true
        ),
        t(
            "fast_transition_animations", "transition_animation_scale", "Snappy transition animations",
            "Shortens activity transitions for a quicker feel.",
            SettingCategory.ANIMATION, "0.5", tags = listOf("fast", "transition", "speed"),
            isRecommended = true, requiresShizuku = true
        ),
        t(
            "fast_animator", "animator_duration_scale", "Fast animator duration",
            "Decreases the duration multiplier for Android animators.",
            SettingCategory.ANIMATION, "0.5", tags = listOf("fast", "animator", "speed"),
            isRecommended = true, requiresShizuku = true
        ),
        t(
            "stock_animations", "window_animation_scale", "Original window animation speed",
            "Returns window animation timing to stock Android.",
            SettingCategory.ANIMATION, "1.0", tags = listOf("stock", "reset"), requiresShizuku = true
        ),
        t(
            "reduce_animations", "animator_duration_scale", "Reduce motion",
            "Sets the animator scalar to zero. Some apps still run their own animations.",
            SettingCategory.ANIMATION, "0", tags = listOf("motion", "accessibility", "battery"),
            requiresShizuku = true
        ),
        t(
            "mono_audio", "master_mono", "Mono audio",
            "Routes both stereo channels to both ears. Great for a single earbud.",
            SettingCategory.AUDIO, "1", tags = listOf("mono", "accessibility", "headphones")
        ),
        t(
            "stereo_audio", "master_mono", "Stereo audio",
            "Restores normal stereo separation.",
            SettingCategory.AUDIO, "0", tags = listOf("stereo", "reset")
        ),
        t(
            "no_touch_sounds", "sound_effects_enabled", "Silence touch sounds",
            "Removes UI click sounds while keeping media audio.",
            SettingCategory.AUDIO, "0", tags = listOf("silent", "sounds", "keyboard")
        ),
        t(
            "haptic_off", "haptic_feedback_enabled", "Disable touch haptics",
            "Turns off vibration for supported UI interactions.",
            SettingCategory.AUDIO, "0", tags = listOf("haptic", "vibration", "battery")
        ),
        t(
            "no_charging_sound", "charging_sounds_enabled", "Silence charging sound",
            "Prevents the system chime when a charger connects.",
            SettingCategory.AUDIO, "0", tags = listOf("charging", "sound", "quiet")
        ),
        t(
            "no_charging_vibration", "charging_vibration_enabled", "Disable charging vibration",
            "Stops the short vibration when a charger connects.",
            SettingCategory.AUDIO, "0", tags = listOf("charging", "vibration", "quiet")
        ),
        t(
            "strict_private_dns", "private_dns_mode", "Strict Private DNS",
            "Forces DNS-over-TLS with hostname validation. Requires a working hostname policy.",
            SettingCategory.NETWORK, "hostname", RiskLevel.MEDIUM,
            tags = listOf("dns", "privacy", "cloudflare", "security")
        ),
        t(
            "auto_private_dns", "private_dns_mode", "Automatic Private DNS",
            "Uses DNS-over-TLS opportunistically when the network supports it.",
            SettingCategory.NETWORK, "opportunistic", tags = listOf("dns", "privacy"),
            isRecommended = true
        ),
        t(
            "wifi_scan_off", "wifi_scan_always_enabled", "Disable always-on Wi-Fi scans",
            "Reduces passive scanning used for location and suggestions.",
            SettingCategory.PRIVACY, "0", RiskLevel.MEDIUM,
            tags = listOf("wifi", "scan", "privacy", "location")
        ),
        t(
            "private_lock_screen", "lock_screen_allow_private_notifications", "Hide lock screen notification content",
            "Only notification sources are shown until the device is unlocked.",
            SettingCategory.PRIVACY, "0", tags = listOf("privacy", "lock screen", "notifications"),
            isRecommended = true
        ),
        t(
            "lock_screen_notifications_off", "lock_screen_show_notifications", "Hide notifications at the lock screen",
            "Removes notification cards from the secure lock screen.",
            SettingCategory.PRIVACY, "0", tags = listOf("privacy", "lock screen")
        ),
        t(
            "disable_adaptive_sleep", "adaptive_sleep", "Disable screen attention",
            "Stops supported devices from using the front camera to watch for attention.",
            SettingCategory.PRIVACY, "0", tags = listOf("camera", "privacy", "screen")
        ),
        t(
            "notification_led_off", "notification_light_pulse", "Disable notification LED",
            "Stops LED pulses on devices that still expose one.",
            SettingCategory.NOTIFICATIONS, "0", tags = listOf("led", "quiet", "battery")
        ),
        t(
            "auto_time_on", "auto_time", "Automatic date and time",
            "Uses the network clock so timestamps stay accurate.",
            SettingCategory.SYSTEM, "1", tags = listOf("clock", "network", "time"),
            isRecommended = true, requiresShizuku = false
        ),
        t(
            "auto_timezone_on", "auto_time_zone", "Automatic time zone",
            "Keeps the device time zone aligned with the network.",
            SettingCategory.SYSTEM, "1", tags = listOf("timezone", "network", "time"),
            isRecommended = true, requiresShizuku = false
        ),
        t(
            "hour24", "time_12_24", "24-hour clock",
            "Uses unambiguous 24-hour time in supported system surfaces.",
            SettingCategory.SYSTEM, "24", tags = listOf("clock", "24 hour"), requiresShizuku = false
        ),
        t(
            "hour12", "time_12_24", "12-hour clock",
            "Restores the 12-hour clock format.",
            SettingCategory.SYSTEM, "12", tags = listOf("clock", "am pm"), requiresShizuku = false
        ),
        t(
            "stay_awake", "stay_on_while_plugged_in", "Stay awake while charging",
            "Keeps the display awake on any charger. Use only on a desk setup.",
            SettingCategory.DEVELOPER, "7", RiskLevel.MEDIUM,
            tags = listOf("developer", "charging", "screen")
        ),
        t(
            "developer_tools_on", "development_settings_enabled", "Enable Developer options",
            "Unlocks the official Developer options panel.",
            SettingCategory.DEVELOPER, "1", RiskLevel.MEDIUM,
            tags = listOf("developer", "debug", "usb")
        ),
        t(
            "show_taps", "show_touches", "Show screen taps",
            "Displays a circle wherever the screen is touched.",
            SettingCategory.DEVELOPER, "1", tags = listOf("developer", "touch", "pointer"),
            requiresShizuku = false
        ),
        t(
            "full_immersive", "policy_control", "Full immersive UI",
            "Hides both system bars globally. This is an aggressive, high-risk tweak.",
            SettingCategory.UI, "immersive.full=*", RiskLevel.HIGH,
            tags = listOf("immersive", "fullscreen", "system bars")
        ),
        t(
            "immersive_off", "policy_control", "Restore system bars",
            "Removes the global immersive policy and shows status and navigation bars again.",
            SettingCategory.UI, "", RiskLevel.MEDIUM, tags = listOf("restore", "system bars")
        ),
        t(
            "adaptive_sleep_on", "adaptive_sleep", "Keep screen on with attention",
            "Allows supported devices to use the front camera while you read.",
            SettingCategory.PRIVACY, "1", RiskLevel.MEDIUM, tags = listOf("camera", "screen")
        )
    ).distinctBy { it.id }

    private val byId = entries.associateBy { it.id }
    private val byCategory = entries.groupBy { it.category }

    fun all(): List<TweakDefinition> = entries

    fun find(id: String): TweakDefinition? = byId[id]

    fun category(category: SettingCategory): List<TweakDefinition> = byCategory[category].orEmpty()

    fun recommendedIds(): List<String> = entries.filter { it.isRecommended }.map { it.id }
}
