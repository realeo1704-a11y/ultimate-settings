package com.ultimate.model

/**
 * Curated catalog of Android framework settings that are commonly exposed through
 * Settings.System, Settings.Global and Settings.Secure.
 *
 * A definition never guarantees that a key exists on every OEM firmware. Availability is
 * decided at runtime by reading the actual provider and by checking SDK level and features.
 */
object SettingCatalog {

    private fun s(
        id: String,
        key: String,
        namespace: SettingNamespace,
        title: String,
        description: String,
        category: SettingCategory,
        type: SettingValueType,
        access: AccessMethod = AccessMethod.SHIZUKU,
        risk: RiskLevel = RiskLevel.LOW,
        writable: Boolean = true,
        minSdk: Int = 26,
        maxSdk: Int? = null,
        minValue: Float? = null,
        maxValue: Float? = null,
        step: Float? = null,
        choices: List<SettingChoice> = emptyList(),
        unit: String = "",
        keywords: List<String> = emptyList(),
        manufacturer: String? = null,
        requiresFeature: String? = null,
        readOnlyReason: String? = null,
        warning: String? = null,
        isDeveloperOption: Boolean = false,
        isHiddenGem: Boolean = false,
        defaultForReset: String? = null
    ) = SettingDefinition(
        id = id,
        key = key,
        namespace = namespace,
        title = title,
        description = description,
        category = category,
        type = type,
        access = access,
        risk = risk,
        writable = writable,
        minSdk = minSdk,
        maxSdk = maxSdk,
        minValue = minValue,
        maxValue = maxValue,
        step = step,
        choices = choices,
        unit = unit,
        keywords = keywords,
        manufacturer = manufacturer,
        requiresFeature = requiresFeature,
        readOnlyReason = readOnlyReason,
        warning = warning,
        isDeveloperOption = isDeveloperOption,
        isHiddenGem = isHiddenGem,
        defaultForReset = defaultForReset
    )

    private val yesNo = listOf(
        SettingChoice("1", "On"),
        SettingChoice("0", "Off")
    )

    val entries: List<SettingDefinition> = listOf(
        // ---------------------------------------------------------------- display
        s(
            "screen_brightness", "screen_brightness", SettingNamespace.SYSTEM,
            "Display brightness", "Manual panel brightness level. Some panels use a different range.",
            SettingCategory.DISPLAY, SettingValueType.INTEGER,
            access = AccessMethod.WRITE_SETTINGS, risk = RiskLevel.LOW,
            minValue = 0f, maxValue = 255f, step = 1f, unit = "/255",
            keywords = listOf("backlight", "luminosity", "brightness"),
            isHiddenGem = false, defaultForReset = "128"
        ),
        s(
            "screen_brightness_mode", "screen_brightness_mode", SettingNamespace.SYSTEM,
            "Adaptive brightness", "Lets Android tune brightness from the ambient light sensor.",
            SettingCategory.DISPLAY, SettingValueType.CHOICE,
            access = AccessMethod.WRITE_SETTINGS,
            choices = listOf(SettingChoice("1", "Adaptive"), SettingChoice("0", "Manual")),
            keywords = listOf("auto brightness", "ambient", "light sensor"),
            defaultForReset = "1"
        ),
        s(
            "screen_off_timeout", "screen_off_timeout", SettingNamespace.SYSTEM,
            "Screen timeout", "How long the screen stays awake without interaction.",
            SettingCategory.DISPLAY, SettingValueType.CHOICE,
            access = AccessMethod.WRITE_SETTINGS, risk = RiskLevel.LOW, unit = "ms",
            choices = listOf(
                SettingChoice("15000", "15 seconds"),
                SettingChoice("30000", "30 seconds"),
                SettingChoice("60000", "1 minute"),
                SettingChoice("120000", "2 minutes"),
                SettingChoice("300000", "5 minutes"),
                SettingChoice("600000", "10 minutes")
            ),
            keywords = listOf("sleep", "timeout", "screen off"), defaultForReset = "30000"
        ),
        s(
            "font_scale", "font_scale", SettingNamespace.SYSTEM,
            "Font scale", "System-wide text scaling. Large values may clip layouts in older apps.",
            SettingCategory.DISPLAY, SettingValueType.FLOAT,
            access = AccessMethod.SHIZUKU, risk = RiskLevel.LOW,
            minValue = 0.85f, maxValue = 1.3f, step = 0.05f,
            keywords = listOf("text size", "density", "accessibility"), defaultForReset = "1.0"
        ),
        s(
            "accelerometer_rotation", "accelerometer_rotation", SettingNamespace.SYSTEM,
            "Auto-rotate screen", "Enables rotation based on the accelerometer.",
            SettingCategory.DISPLAY, SettingValueType.BOOLEAN,
            access = AccessMethod.WRITE_SETTINGS,
            choices = yesNo, keywords = listOf("rotation", "orientation", "accelerometer"),
            defaultForReset = "1"
        ),
        s(
            "user_rotation", "user_rotation", SettingNamespace.SYSTEM,
            "Locked rotation", "Forces a rotation when auto-rotate is off.",
            SettingCategory.DISPLAY, SettingValueType.CHOICE,
            access = AccessMethod.WRITE_SETTINGS,
            choices = listOf(
                SettingChoice("0", "0° portrait"),
                SettingChoice("1", "90° landscape"),
                SettingChoice("2", "180° portrait"),
                SettingChoice("3", "270° landscape")
            ),
            keywords = listOf("orientation", "landscape", "portrait"), defaultForReset = "0"
        ),
        s(
            "peak_refresh_rate", "peak_refresh_rate", SettingNamespace.SYSTEM,
            "Peak refresh rate", "Upper display refresh bound requested from the framework. Support and ranges vary by panel.",
            SettingCategory.DISPLAY, SettingValueType.FLOAT,
            access = AccessMethod.SHIZUKU, risk = RiskLevel.MEDIUM,
            minValue = 60f, maxValue = 240f, step = 1f, unit = "Hz",
            keywords = listOf("refresh", "hz", "smooth", "120hz", "ltpo"),
            warning = "A value above the panel's supported mode is ignored or clamped. Some panels control refresh in Developer options instead.",
            isHiddenGem = true
        ),
        s(
            "min_refresh_rate", "min_refresh_rate", SettingNamespace.SYSTEM,
            "Minimum refresh rate", "Lower refresh bound requested from the framework. Higher minimums can increase battery drain.",
            SettingCategory.DISPLAY, SettingValueType.FLOAT,
            access = AccessMethod.SHIZUKU, risk = RiskLevel.MEDIUM,
            minValue = 24f, maxValue = 120f, step = 1f, unit = "Hz",
            keywords = listOf("refresh", "hz", "battery", "smooth"),
            warning = "Raising the minimum keeps the panel at a high refresh rate and may reduce battery life.",
            isHiddenGem = true
        ),
        s(
            "high_text_contrast_enabled", "high_text_contrast_enabled", SettingNamespace.SECURE,
            "High contrast text", "Increases contrast for text rendered by supported apps.",
            SettingCategory.DISPLAY, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("contrast", "accessibility", "vision"),
            defaultForReset = "0"
        ),
        s(
            "accessibility_display_daltonizer_enabled", "accessibility_display_daltonizer_enabled", SettingNamespace.SECURE,
            "Colour correction", "Applies a colour transform for colour-vision deficiencies.",
            SettingCategory.DISPLAY, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("colour", "colorblind", "daltonizer"),
            defaultForReset = "0"
        ),
        s(
            "accessibility_display_daltonizer", "accessibility_display_daltonizer", SettingNamespace.SECURE,
            "Correction type", "Select the active colour correction transform.",
            SettingCategory.DISPLAY, SettingValueType.CHOICE,
            choices = listOf(
                SettingChoice("0", "Monochromacy"),
                SettingChoice("11", "Protanomaly"),
                SettingChoice("12", "Deuteranomaly"),
                SettingChoice("13", "Tritanomaly")
            ),
            keywords = listOf("colour correction", "colorblind", "daltonizer"),
            defaultForReset = "12"
        ),
        s(
            "accessibility_display_inversion_enabled", "accessibility_display_inversion_enabled", SettingNamespace.SECURE,
            "Colour inversion", "Inverts display colours using the accessibility pipeline.",
            SettingCategory.DISPLAY, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("invert", "dark", "accessibility"),
            defaultForReset = "0"
        ),
        s(
            "doze_enabled", "doze_enabled", SettingNamespace.SECURE,
            "Ambient display", "Allows the device to show ambient notifications while asleep, where supported.",
            SettingCategory.DISPLAY, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("ambient", "aod", "always on", "doze"),
            isHiddenGem = true
        ),
        s(
            "doze_always_on", "doze_always_on", SettingNamespace.SECURE,
            "Always-on display", "Requests the ambient display to stay on. Only available on supported OLED devices.",
            SettingCategory.DISPLAY, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("aod", "always on", "ambient", "doze"),
            isHiddenGem = true
        ),
        s(
            "doze_pick_up_gesture", "doze_pick_up_gesture", SettingNamespace.SECURE,
            "Lift to wake", "Wakes the ambient display when the phone is picked up, on supported hardware.",
            SettingCategory.DISPLAY, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("lift", "wake", "gesture", "doze")
        ),
        s(
            "double_tap_to_wake", "double_tap_to_wake", SettingNamespace.SECURE,
            "Double-tap to wake", "Toggles double-tap wake on firmware that exposes it.",
            SettingCategory.DISPLAY, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("tap", "wake", "gesture"),
            manufacturer = "google"
        ),
        s(
            "screensaver_enabled", "screensaver_enabled", SettingNamespace.SECURE,
            "Screen saver", "Enables the system screen saver (daydream) when docked or sleeping.",
            SettingCategory.DISPLAY, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("daydream", "screensaver", "dock")
        ),
        s(
            "screensaver_activate_on_dock", "screensaver_activate_on_dock", SettingNamespace.SECURE,
            "Screen saver while docked", "Starts the selected screen saver when the device is docked.",
            SettingCategory.DISPLAY, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("daydream", "dock", "screensaver")
        ),

        // ---------------------------------------------------------------- animation
        s(
            "window_animation_scale", "window_animation_scale", SettingNamespace.GLOBAL,
            "Window animation scale", "Speed of window open and close animations.",
            SettingCategory.ANIMATION, SettingValueType.FLOAT,
            access = AccessMethod.SHIZUKU, risk = RiskLevel.LOW,
            minValue = 0f, maxValue = 2f, step = 0.1f, unit = "×",
            keywords = listOf("animation", "window", "speed", "developer"),
            isDeveloperOption = true, defaultForReset = "1.0"
        ),
        s(
            "transition_animation_scale", "transition_animation_scale", SettingNamespace.GLOBAL,
            "Transition animation scale", "Speed of activity and task transition animations.",
            SettingCategory.ANIMATION, SettingValueType.FLOAT,
            access = AccessMethod.SHIZUKU, risk = RiskLevel.LOW,
            minValue = 0f, maxValue = 2f, step = 0.1f, unit = "×",
            keywords = listOf("animation", "transition", "speed", "developer"),
            isDeveloperOption = true, defaultForReset = "1.0"
        ),
        s(
            "animator_duration_scale", "animator_duration_scale", SettingNamespace.GLOBAL,
            "Animator duration scale", "Default duration multiplier used by Android animators.",
            SettingCategory.ANIMATION, SettingValueType.FLOAT,
            access = AccessMethod.SHIZUKU, risk = RiskLevel.LOW,
            minValue = 0f, maxValue = 2f, step = 0.1f, unit = "×",
            keywords = listOf("animation", "animator", "duration", "speed", "developer"),
            isDeveloperOption = true, defaultForReset = "1.0"
        ),

        // ---------------------------------------------------------------- audio
        s(
            "master_mono", "master_mono", SettingNamespace.SECURE,
            "Mono audio", "Mixes stereo output into both ears. Useful with a single earbud.",
            SettingCategory.AUDIO, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("mono", "stereo", "accessibility", "audio"),
            defaultForReset = "0"
        ),
        s(
            "master_balance", "master_balance", SettingNamespace.SECURE,
            "Audio balance", "Adjusts left/right balance for supported audio paths.",
            SettingCategory.AUDIO, SettingValueType.INTEGER,
            minValue = -100f, maxValue = 100f, step = 1f,
            unit = "balance", keywords = listOf("balance", "left", "right", "audio"),
            defaultForReset = "0"
        ),
        s(
            "vibrate_when_ringing", "vibrate_when_ringing", SettingNamespace.SYSTEM,
            "Vibrate for calls", "Vibrates the device when the ringer is active.",
            SettingCategory.AUDIO, SettingValueType.BOOLEAN,
            access = AccessMethod.WRITE_SETTINGS,
            choices = yesNo, keywords = listOf("vibration", "ring", "call", "haptics"),
            defaultForReset = "1"
        ),
        s(
            "haptic_feedback_enabled", "haptic_feedback_enabled", SettingNamespace.SYSTEM,
            "Touch haptics", "Enables haptic responses for UI interactions.",
            SettingCategory.AUDIO, SettingValueType.BOOLEAN,
            access = AccessMethod.WRITE_SETTINGS,
            choices = yesNo, keywords = listOf("vibration", "haptic", "touch"),
            defaultForReset = "1"
        ),
        s(
            "sound_effects_enabled", "sound_effects_enabled", SettingNamespace.SYSTEM,
            "Touch sounds", "Plays a short sound when interacting with supported UI controls.",
            SettingCategory.AUDIO, SettingValueType.BOOLEAN,
            access = AccessMethod.WRITE_SETTINGS,
            choices = yesNo, keywords = listOf("sound", "click", "touch"),
            defaultForReset = "1"
        ),
        s(
            "charging_sounds_enabled", "charging_sounds_enabled", SettingNamespace.SECURE,
            "Charging sounds", "Plays the system sound when charging starts.",
            SettingCategory.AUDIO, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("charging", "sound", "battery"),
            isHiddenGem = true, defaultForReset = "1"
        ),
        s(
            "charging_vibration_enabled", "charging_vibration_enabled", SettingNamespace.SECURE,
            "Charging vibration", "Vibrates when a charger is connected.",
            SettingCategory.AUDIO, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("charging", "vibration", "battery"),
            isHiddenGem = true, defaultForReset = "1"
        ),

        // ---------------------------------------------------------------- network
        s(
            "wifi_on", "wifi_on", SettingNamespace.GLOBAL,
            "Wi-Fi radio state", "Current Wi-Fi radio state reported by the framework.",
            SettingCategory.NETWORK, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Toggle Wi-Fi through the Network Lab command with Shizuku; Android does not allow direct writes here.",
            keywords = listOf("wifi", "wireless", "state")
        ),
        s(
            "bluetooth_on", "bluetooth_on", SettingNamespace.GLOBAL,
            "Bluetooth radio state", "Current Bluetooth radio state reported by the framework.",
            SettingCategory.NETWORK, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Bluetooth policy is owned by the Bluetooth stack. Use Android Settings for official control.",
            keywords = listOf("bluetooth", "wireless", "state"),
            requiresFeature = "android.hardware.bluetooth"
        ),
        s(
            "mobile_data", "mobile_data", SettingNamespace.GLOBAL,
            "Mobile data state", "Current default-data policy state.",
            SettingCategory.NETWORK, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Mobile data changes require privileged telephony policy and SIM readiness.",
            keywords = listOf("mobile", "cellular", "lte", "5g"),
            requiresFeature = "android.hardware.telephony"
        ),
        s(
            "airplane_mode_on", "airplane_mode_on", SettingNamespace.GLOBAL,
            "Airplane mode state", "Current airplane-mode policy state.",
            SettingCategory.NETWORK, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Use the official radio panel. Android applies airplane mode through a protected broadcast.",
            keywords = listOf("airplane", "flight", "radio")
        ),
        s(
            "data_roaming", "data_roaming", SettingNamespace.GLOBAL,
            "Data roaming", "Allows mobile data while roaming.",
            SettingCategory.NETWORK, SettingValueType.BOOLEAN,
            risk = RiskLevel.HIGH,
            choices = yesNo, keywords = listOf("roaming", "mobile data", "carrier"),
            requiresFeature = "android.hardware.telephony",
            warning = "Roaming data can generate significant carrier charges. Verify your plan first.",
            defaultForReset = "0"
        ),
        s(
            "private_dns_mode", "private_dns_mode", SettingNamespace.GLOBAL,
            "Private DNS mode", "Controls DNS-over-TLS policy for the network stack.",
            SettingCategory.NETWORK, SettingValueType.CHOICE,
            choices = listOf(
                SettingChoice("off", "Off"),
                SettingChoice("opportunistic", "Automatic"),
                SettingChoice("hostname", "Strict / hostname")
            ),
            keywords = listOf("dns", "dot", "privacy", "tls", "resolver"),
            isHiddenGem = true, defaultForReset = "opportunistic"
        ),
        s(
            "private_dns_specifier", "private_dns_specifier", SettingNamespace.GLOBAL,
            "Private DNS hostname", "Hostname of the strict DNS-over-TLS resolver.",
            SettingCategory.NETWORK, SettingValueType.TEXT,
            risk = RiskLevel.MEDIUM, unit = "",
            keywords = listOf("dns", "hostname", "tls", "resolver"),
            warning = "An invalid hostname blocks name resolution while Strict private DNS is active.",
            isHiddenGem = true
        ),
        s(
            "captive_portal_detection_enabled", "captive_portal_detection_enabled", SettingNamespace.GLOBAL,
            "Captive portal detection", "Lets Android detect sign-in pages on public networks.",
            SettingCategory.NETWORK, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("captive", "portal", "wifi", "login"),
            defaultForReset = "1"
        ),
        s(
            "wifi_scan_always_enabled", "wifi_scan_always_enabled", SettingNamespace.GLOBAL,
            "Wi-Fi scanning", "Allows scan-only Wi-Fi usage for location and network suggestions.",
            SettingCategory.NETWORK, SettingValueType.BOOLEAN,
            risk = RiskLevel.MEDIUM, choices = yesNo,
            keywords = listOf("wifi", "scan", "location", "privacy"),
            warning = "Even when Wi-Fi is off, scans can be used by apps with location permissions.",
            defaultForReset = "0"
        ),
        s(
            "mobile_data_always_on", "mobile_data_always_on", SettingNamespace.GLOBAL,
            "Mobile data always active", "Keeps mobile data active for seamless network switching.",
            SettingCategory.NETWORK, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("mobile data", "switch", "download"),
            requiresFeature = "android.hardware.telephony"
        ),
        s(
            "nfc_payment_default_component", "nfc_payment_default_component", SettingNamespace.SECURE,
            "Default NFC payment service", "Component selected for contactless payments.",
            SettingCategory.NETWORK, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Payment apps register through the official Tap & Pay picker.",
            keywords = listOf("nfc", "payment", "wallet", "tap"),
            requiresFeature = "android.hardware.nfc"
        ),

        // ---------------------------------------------------------------- notifications
        s(
            "notification_light_pulse", "notification_light_pulse", SettingNamespace.SYSTEM,
            "Notification LED", "Pulse the notification LED on hardware that still has one.",
            SettingCategory.NOTIFICATIONS, SettingValueType.BOOLEAN,
            access = AccessMethod.WRITE_SETTINGS,
            choices = yesNo, keywords = listOf("led", "notification", "pulse"),
            defaultForReset = "1"
        ),
        s(
            "zen_mode", "zen_mode", SettingNamespace.GLOBAL,
            "Do Not Disturb mode", "Current interruption policy selected by the system.",
            SettingCategory.NOTIFICATIONS, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "DND changes require Notification Policy Access. Use the official system panel.",
            keywords = listOf("do not disturb", "dnd", "interruptions", "silent")
        ),
        s(
            "lock_screen_allow_private_notifications", "lock_screen_allow_private_notifications", SettingNamespace.SECURE,
            "Private notifications on lock screen", "Shows notification content on the secure lock screen.",
            SettingCategory.NOTIFICATIONS, SettingValueType.BOOLEAN,
            risk = RiskLevel.MEDIUM,
            choices = yesNo, keywords = listOf("lock screen", "privacy", "notification", "content"),
            warning = "Sensitive content becomes visible to anyone holding the locked device.",
            defaultForReset = "1"
        ),
        s(
            "lock_screen_show_notifications", "lock_screen_show_notifications", SettingNamespace.SECURE,
            "Notifications on lock screen", "Controls whether notifications appear on the lock screen.",
            SettingCategory.NOTIFICATIONS, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("lock screen", "notifications", "privacy"),
            defaultForReset = "1"
        ),
        s(
            "notification_badging", "notification_badging", SettingNamespace.SECURE,
            "Notification dots", "Allows launchers to show notification badges.",
            SettingCategory.NOTIFICATIONS, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("badge", "dots", "launcher", "notifications")
        ),

        // ---------------------------------------------------------------- privacy
        s(
            "mock_location", "mock_location", SettingNamespace.SECURE,
            "Mock location apps", "Historical mock-location flag. Modern Android manages mock apps per app-op.",
            SettingCategory.PRIVACY, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Use Developer options → Select mock location app. Per-app AppOps is authoritative on Android 6+.",
            keywords = listOf("mock", "fake gps", "location", "developer"),
            isDeveloperOption = true
        ),
        s(
            "install_non_market_apps", "install_non_market_apps", SettingNamespace.SECURE,
            "Unknown sources flag", "Legacy unknown-sources flag retained for compatibility.",
            SettingCategory.PRIVACY, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Android 8+ grants install-unknown-apps per app through the official permission screen.",
            keywords = listOf("sideload", "unknown sources", "install", "security")
        ),
        s(
            "adaptive_sleep", "adaptive_sleep", SettingNamespace.SECURE,
            "Screen attention", "Uses the front camera to keep the screen on while you are looking at it.",
            SettingCategory.PRIVACY, SettingValueType.BOOLEAN,
            risk = RiskLevel.MEDIUM, choices = yesNo,
            keywords = listOf("face", "camera", "screen", "attention", "privacy"),
            requiresFeature = "android.hardware.camera.any",
            warning = "Requires access to the front camera while using the screen. Support varies by OEM.",
            isHiddenGem = true, defaultForReset = "0"
        ),
        s(
            "skip_first_use_hints", "skip_first_use_hints", SettingNamespace.SECURE,
            "Skip first-use hints", "Suppresses onboarding hints from supported system components.",
            SettingCategory.PRIVACY, SettingValueType.BOOLEAN,
            access = AccessMethod.STANDARD, writable = false,
            choices = yesNo, keywords = listOf("hints", "setup", "onboarding"),
            readOnlyReason = "This setup flag is normally owned by the setup wizard."
        ),
        s(
            "accessibility_enabled", "accessibility_enabled", SettingNamespace.SECURE,
            "Accessibility services", "Master switch for the accessibility framework.",
            SettingCategory.PRIVACY, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Manage services through the official Accessibility settings to preserve consent and safety.",
            keywords = listOf("accessibility", "services", "safety")
        ),
        s(
            "enabled_accessibility_services", "enabled_accessibility_services", SettingNamespace.SECURE,
            "Enabled accessibility services", "Colon-separated component list of active accessibility services.",
            SettingCategory.PRIVACY, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Never modify service consent via a raw setting. Use the system Accessibility panel.",
            keywords = listOf("accessibility", "services", "permissions")
        ),
        s(
            "enabled_notification_listeners", "enabled_notification_listeners", SettingNamespace.SECURE,
            "Notification listeners", "Components currently allowed to read notifications.",
            SettingCategory.PRIVACY, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Notification listener consent must be granted in the official system screen.",
            keywords = listOf("notification", "listener", "privacy", "access")
        ),

        // ---------------------------------------------------------------- developer
        s(
            "adb_enabled", "adb_enabled", SettingNamespace.GLOBAL,
            "USB debugging", "Reports whether ADB over USB is enabled.",
            SettingCategory.DEVELOPER, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Toggled in Developer options. This app only reports and deep-links to the official panel.",
            keywords = listOf("adb", "usb", "debug", "developer"),
            isDeveloperOption = true
        ),
        s(
            "adb_wifi_enabled", "adb_wifi_enabled", SettingNamespace.GLOBAL,
            "Wireless debugging", "Reports whether ADB over Wi-Fi is enabled.",
            SettingCategory.DEVELOPER, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Requires pairing in the official Wireless debugging screen.",
            keywords = listOf("adb", "wireless", "wifi", "debug"),
            minSdk = 30, isDeveloperOption = true
        ),
        s(
            "development_settings_enabled", "development_settings_enabled", SettingNamespace.GLOBAL,
            "Developer options", "Enables the Developer options entry in system Settings.",
            SettingCategory.DEVELOPER, SettingValueType.BOOLEAN,
            risk = RiskLevel.MEDIUM, choices = yesNo,
            keywords = listOf("developer", "options", "debug"),
            warning = "Developer options expose diagnostics and debugging features. Leave off unless needed.",
            isDeveloperOption = true, defaultForReset = "0"
        ),
        s(
            "show_touches", "show_touches", SettingNamespace.SYSTEM,
            "Show taps", "Draws a visual indicator where the screen is touched.",
            SettingCategory.DEVELOPER, SettingValueType.BOOLEAN,
            access = AccessMethod.WRITE_SETTINGS,
            choices = yesNo, keywords = listOf("touches", "taps", "pointer", "developer"),
            isDeveloperOption = true, defaultForReset = "0"
        ),
        s(
            "pointer_location", "pointer_location", SettingNamespace.SYSTEM,
            "Pointer location", "Overlays pointer coordinates and touch history.",
            SettingCategory.DEVELOPER, SettingValueType.BOOLEAN,
            access = AccessMethod.WRITE_SETTINGS,
            choices = yesNo, keywords = listOf("pointer", "coordinates", "developer"),
            isDeveloperOption = true, defaultForReset = "0"
        ),
        s(
            "always_finish_activities", "always_finish_activities", SettingNamespace.GLOBAL,
            "Don't keep activities", "Destroys every activity as soon as you leave it. For debugging only.",
            SettingCategory.DEVELOPER, SettingValueType.BOOLEAN,
            risk = RiskLevel.HIGH, choices = yesNo,
            keywords = listOf("activities", "debug", "memory", "developer"),
            warning = "Apps lose state constantly and background work may break. Turn off after debugging.",
            isDeveloperOption = true, defaultForReset = "0"
        ),
        s(
            "debug_view_attributes", "debug_view_attributes", SettingNamespace.GLOBAL,
            "Show view attributes", "Adds a view-attribute inspector overlay on supported builds.",
            SettingCategory.DEVELOPER, SettingValueType.BOOLEAN,
            access = AccessMethod.STANDARD, writable = false,
            choices = yesNo, keywords = listOf("debug", "view", "layout", "developer"),
            isDeveloperOption = true
        ),
        s(
            "stay_on_while_plugged_in", "stay_on_while_plugged_in", SettingNamespace.GLOBAL,
            "Stay awake", "Keeps the screen on while charging.",
            SettingCategory.DEVELOPER, SettingValueType.CHOICE,
            risk = RiskLevel.MEDIUM, unit = "bitmask",
            choices = listOf(
                SettingChoice("0", "Never"),
                SettingChoice("1", "AC charger"),
                SettingChoice("2", "USB"),
                SettingChoice("4", "Wireless"),
                SettingChoice("3", "AC + USB"),
                SettingChoice("7", "Any charger")
            ),
            keywords = listOf("stay awake", "charging", "screen", "developer"),
            warning = "The display remains on while charging, increasing burn-in and power use.",
            isDeveloperOption = true, defaultForReset = "0"
        ),
        s(
            "usb_mass_storage_enabled", "usb_mass_storage_enabled", SettingNamespace.GLOBAL,
            "Legacy USB storage", "Legacy USB mass-storage toggle retained by some firmware.",
            SettingCategory.DEVELOPER, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Modern Android exposes USB modes through the system USB notification.",
            keywords = listOf("usb", "storage", "mass storage")
        ),

        // ---------------------------------------------------------------- system
        s(
            "auto_time", "auto_time", SettingNamespace.GLOBAL,
            "Automatic time", "Uses the network to set the current time.",
            SettingCategory.SYSTEM, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("time", "network", "clock"),
            defaultForReset = "1"
        ),
        s(
            "auto_time_zone", "auto_time_zone", SettingNamespace.GLOBAL,
            "Automatic time zone", "Uses location or network to set the time zone.",
            SettingCategory.SYSTEM, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("timezone", "time", "network"),
            defaultForReset = "1"
        ),
        s(
            "time_12_24", "time_12_24", SettingNamespace.SYSTEM,
            "Clock format", "Chooses 12-hour or 24-hour system time formatting.",
            SettingCategory.SYSTEM, SettingValueType.CHOICE,
            access = AccessMethod.WRITE_SETTINGS,
            choices = listOf(SettingChoice("12", "12-hour"), SettingChoice("24", "24-hour")),
            keywords = listOf("clock", "time", "format"), defaultForReset = "12"
        ),
        s(
            "policy_control", "policy_control", SettingNamespace.GLOBAL,
            "Immersive mode policy", "Hides status or navigation bars system-wide for selected experiences.",
            SettingCategory.UI, SettingValueType.CHOICE,
            risk = RiskLevel.HIGH, choices = listOf(
                SettingChoice("", "Disabled"),
                SettingChoice("immersive.status=*", "Hide status bar"),
                SettingChoice("immersive.navigation=*", "Hide navigation bar"),
                SettingChoice("immersive.full=*", "Hide both bars")
            ),
            keywords = listOf("immersive", "fullscreen", "status bar", "navigation bar", "gesture"),
            warning = "Hidden system bars can be difficult to restore on some apps. Set Disabled to recover.",
            isHiddenGem = true, defaultForReset = ""
        ),
        s(
            "screensaver_activate_on_sleep", "screensaver_activate_on_sleep", SettingNamespace.SECURE,
            "Screen saver at bedtime", "Starts the screen saver when the display enters sleep.",
            SettingCategory.SYSTEM, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("daydream", "screensaver", "sleep")
        ),
        s(
            "camera_double_tap_power_gesture_disabled", "camera_double_tap_power_gesture_disabled", SettingNamespace.SECURE,
            "Double-press power for camera", "Disables the quick camera launch gesture where supported.",
            SettingCategory.SYSTEM, SettingValueType.BOOLEAN,
            choices = yesNo, keywords = listOf("camera", "power", "gesture", "quick"),
            requiresFeature = "android.hardware.camera.any", manufacturer = "google"
        ),
        s(
            "user_setup_complete", "user_setup_complete", SettingNamespace.SECURE,
            "Setup completed", "Framework flag indicating that the user setup flow finished.",
            SettingCategory.SYSTEM, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Internal setup state, read-only.",
            keywords = listOf("setup", "wizard", "provisioned")
        ),
        s(
            "default_input_method", "default_input_method", SettingNamespace.SECURE,
            "Default keyboard", "Component ID of the active input method.",
            SettingCategory.SYSTEM, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Use the official keyboard picker to change input methods.",
            keywords = listOf("keyboard", "ime", "input")
        ),
        s(
            "enabled_input_methods", "enabled_input_methods", SettingNamespace.SECURE,
            "Enabled keyboards", "Component list of installed and enabled input methods.",
            SettingCategory.SYSTEM, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Input method consent is managed by the system.",
            keywords = listOf("keyboard", "input", "ime")
        ),
        s(
            "voice_interaction_service", "voice_interaction_service", SettingNamespace.SECURE,
            "Voice interaction service", "Component currently selected for voice interaction.",
            SettingCategory.SYSTEM, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Change the assistant through the official Default apps screen.",
            keywords = listOf("assistant", "voice", "google")
        ),
        s(
            "sms_default_application", "sms_default_application", SettingNamespace.SECURE,
            "Default SMS app", "Package currently selected for SMS.",
            SettingCategory.SYSTEM, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Use the official Default apps screen.",
            keywords = listOf("sms", "messages", "default"),
            requiresFeature = "android.hardware.telephony"
        ),
        // ------------------------------------------------------------- performance
        s(
            "disable_window_blur", "disable_window_blur", SettingNamespace.GLOBAL,
            "Disable window blur", "Turns off window background blur on Android versions that support it.",
            SettingCategory.PERFORMANCE, SettingValueType.BOOLEAN,
            risk = RiskLevel.LOW, choices = yesNo, minSdk = 31,
            keywords = listOf("blur", "window", "gpu", "performance"),
            isDeveloperOption = true, defaultForReset = "0"
        ),
        s(
            "cached_apps_freezer", "cached_apps_freezer", SettingNamespace.GLOBAL,
            "Cached app freezer", "Controls whether Android freezes cached processes to save memory.",
            SettingCategory.PERFORMANCE, SettingValueType.CHOICE,
            choices = listOf(
                SettingChoice("default", "System default"),
                SettingChoice("enabled", "Enabled"),
                SettingChoice("disabled", "Disabled")
            ),
            minSdk = 31, keywords = listOf("freezer", "cached", "memory", "process"),
            isDeveloperOption = true, defaultForReset = "default"
        ),
        s(
            "force_gpu_rendering", "force_gpu_rendering", SettingNamespace.GLOBAL,
            "Force GPU rendering", "Forces supported 2D drawing through the GPU. Can increase heat and battery use.",
            SettingCategory.PERFORMANCE, SettingValueType.BOOLEAN,
            risk = RiskLevel.MEDIUM, choices = yesNo,
            keywords = listOf("gpu", "rendering", "hardware", "acceleration"),
            warning = "Some legacy apps render incorrectly when GPU rendering is forced. Disable if graphics glitch.",
            isDeveloperOption = true, defaultForReset = "0"
        ),

        // ----------------------------------------------------------------- battery
        s(
            "adaptive_battery_management_enabled", "adaptive_battery_management_enabled", SettingNamespace.GLOBAL,
            "Adaptive battery", "Lets Android limit background activity for apps you do not use often.",
            SettingCategory.BATTERY, SettingValueType.BOOLEAN,
            choices = yesNo, minSdk = 28,
            keywords = listOf("adaptive", "battery", "background", "app standby"),
            defaultForReset = "1"
        ),
        s(
            "low_power", "low_power", SettingNamespace.GLOBAL,
            "Battery saver state", "Whether the system battery saver is currently active. Use the official Battery Saver control to change it.",
            SettingCategory.BATTERY, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "The power service owns battery saver; toggle it from Android Battery Saver settings.",
            keywords = listOf("saver", "low power", "battery")
        ),
        s(
            "charging_vibration_enabled", "charging_vibration_enabled", SettingNamespace.SYSTEM,
            "Vibrate when charger connects", "Haptic confirmation when a charger is connected, on firmware that supports it.",
            SettingCategory.BATTERY, SettingValueType.BOOLEAN,
            access = AccessMethod.WRITE_SETTINGS, choices = yesNo, minSdk = 29,
            keywords = listOf("charging", "vibration", "haptic", "charger"),
            defaultForReset = "1"
        ),
        s(
            "status_bar_show_battery_percent", "status_bar_show_battery_percent", SettingNamespace.SYSTEM,
            "Battery percentage in status bar", "Shows the numeric battery level beside the status bar icon on supported firmware.",
            SettingCategory.BATTERY, SettingValueType.BOOLEAN,
            access = AccessMethod.WRITE_SETTINGS, choices = yesNo,
            keywords = listOf("battery", "percentage", "status bar", "indicator"),
            manufacturer = "google", defaultForReset = "0"
        ),

        s(
            "http_proxy", "http_proxy", SettingNamespace.GLOBAL,
            "Global HTTP proxy", "Host:port proxy used by the network stack. Usually controlled by an admin.",
            SettingCategory.NETWORK, SettingValueType.READ_ONLY,
            access = AccessMethod.STANDARD, writable = false,
            readOnlyReason = "Changing proxy policy can break connectivity and is restricted to device policy.",
            keywords = listOf("proxy", "http", "network", "admin")
        )
    ).distinctBy { it.id }

    private val byId = entries.associateBy { it.id }

    fun find(id: String): SettingDefinition? = byId[id]

    fun byCategory(category: SettingCategory): List<SettingDefinition> =
        entries.filter { it.category == category }

    fun byNamespace(namespace: SettingNamespace): List<SettingDefinition> =
        entries.filter { it.namespace == namespace }

    fun writableEntries(): List<SettingDefinition> = entries.filter { it.writable }

    fun keyOf(id: String): String? = byId[id]?.key

    fun search(query: String): List<SettingDefinition> {
        val needle = query.trim()
        if (needle.isBlank()) return emptyList()
        return entries.filter { it.searchableText().contains(needle, ignoreCase = true) }
            .sortedWith(compareByDescending<SettingDefinition> { it.title.startsWith(needle, true) }.thenBy { it.title })
    }
}