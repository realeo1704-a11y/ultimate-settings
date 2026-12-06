package com.ultimate.model

data class AppearancePreferences(
    val theme: ThemePreset = ThemePreset.DYNAMIC,
    val customAccent: Long = 0xFF6D5DF6,
    val forceDarkCustom: Boolean = false,
    val greetingName: String = "",
    val monitorProfile: MonitorProfile = MonitorProfile.STANDARD,
    val searchHistory: List<String> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val reduceMotion: Boolean = false
)
