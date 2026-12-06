package com.ultimate.model

object PresetCatalog {

    private fun action(settingId: String, value: String) = PresetAction(settingId, value)

    val builtIn: List<PresetDefinition> = listOf(
        PresetDefinition(
            id = "ultimate_smooth",
            name = "Ultimate Smooth",
            description = "High refresh motion, responsive UI transitions and a comfortable reading timeout.",
            symbol = "auto_awesome",
            accent = 0xFF5E7BFF,
            actions = listOf(
                action("peak_refresh_rate", "120"),
                action("window_animation_scale", "0.5"),
                action("transition_animation_scale", "0.5"),
                action("animator_duration_scale", "0.5"),
                action("screen_off_timeout", "60000")
            )
        ),
        PresetDefinition(
            id = "performance_mode",
            name = "Performance Mode",
            description = "Pushes refresh and animation responsiveness while keeping system behaviour predictable.",
            symbol = "speed",
            accent = 0xFFFF7043,
            actions = listOf(
                action("peak_refresh_rate", "165"),
                action("min_refresh_rate", "60"),
                action("window_animation_scale", "0.5"),
                action("transition_animation_scale", "0.5"),
                action("animator_duration_scale", "0.5")
            )
        ),
        PresetDefinition(
            id = "battery_saver",
            name = "Battery Saver",
            description = "A conservative display profile that can trim idle and panel energy without system hacks.",
            symbol = "battery_saver",
            accent = 0xFF2BB673,
            actions = listOf(
                action("peak_refresh_rate", "60"),
                action("min_refresh_rate", "60"),
                action("screen_brightness_mode", "1"),
                action("screen_off_timeout", "30000"),
                action("doze_always_on", "0")
            )
        ),
        PresetDefinition(
            id = "gaming_mode",
            name = "Gaming Mode",
            description = "Minimal transition overhead with high refresh and haptics left intact for feedback.",
            symbol = "sports_esports",
            accent = 0xFF7C4DFF,
            actions = listOf(
                action("peak_refresh_rate", "120"),
                action("window_animation_scale", "0.5"),
                action("transition_animation_scale", "0.5"),
                action("animator_duration_scale", "0.5"),
                action("notification_light_pulse", "0")
            )
        ),
        PresetDefinition(
            id = "privacy_mode",
            name = "Privacy Mode",
            description = "Locks down notification previews and background scanning without breaking sensors.",
            symbol = "shield",
            accent = 0xFF00897B,
            actions = listOf(
                action("lock_screen_allow_private_notifications", "0"),
                action("lock_screen_show_notifications", "0"),
                action("wifi_scan_always_enabled", "0"),
                action("adaptive_sleep", "0")
            )
        ),
        PresetDefinition(
            id = "minimal_ui",
            name = "Minimal UI",
            description = "Quieter surfaces: fewer indicator lights, quick transitions and restrained haptics.",
            symbol = "crop_square",
            accent = 0xFF6D6D75,
            actions = listOf(
                action("window_animation_scale", "0.5"),
                action("transition_animation_scale", "0.5"),
                action("animator_duration_scale", "0.5"),
                action("notification_light_pulse", "0"),
                action("sound_effects_enabled", "0")
            )
        ),
        PresetDefinition(
            id = "developer_setup",
            name = "Developer Setup",
            description = "Enables the official developer panel and sets fast, well-known debugging scales.",
            symbol = "code",
            accent = 0xFF3F51B5,
            actions = listOf(
                action("development_settings_enabled", "1"),
                action("window_animation_scale", "0.5"),
                action("transition_animation_scale", "0.5"),
                action("animator_duration_scale", "0.5"),
                action("show_touches", "0"),
                action("pointer_location", "0")
            )
        ),
        PresetDefinition(
            id = "original_android",
            name = "Original Android",
            description = "Restores common AOSP defaults for the settings touched by this app.",
            symbol = "restart_alt",
            accent = 0xFF26A69A,
            actions = listOf(
                action("window_animation_scale", "1.0"),
                action("transition_animation_scale", "1.0"),
                action("animator_duration_scale", "1.0"),
                action("font_scale", "1.0"),
                action("screen_brightness_mode", "1"),
                action("screen_off_timeout", "30000"),
                action("high_text_contrast_enabled", "0"),
                action("accessibility_display_daltonizer_enabled", "0"),
                action("accessibility_display_inversion_enabled", "0"),
                action("master_mono", "0"),
                action("master_balance", "0"),
                action("lock_screen_allow_private_notifications", "1"),
                action("lock_screen_show_notifications", "1"),
                action("private_dns_mode", "opportunistic"),
                action("policy_control", "")
            )
        )
    )

    val customStarter = PresetDefinition(
        id = "custom",
        name = "Custom Profile",
        description = "Your own collection of reviewed, compatible changes.",
        symbol = "tune",
        actions = emptyList(),
        builtIn = false
    )

    fun find(id: String): PresetDefinition? = builtIn.firstOrNull { it.id == id }
}
