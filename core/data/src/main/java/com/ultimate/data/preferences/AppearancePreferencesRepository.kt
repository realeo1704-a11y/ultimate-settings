package com.ultimate.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ultimate.model.AppearancePreferences
import com.ultimate.model.MonitorProfile
import com.ultimate.model.ThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val Context.appearanceDataStore by preferencesDataStore(name = "ultimate_appearance")

class AppearancePreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val historySerializer = ListSerializer(String.serializer())

    val preferences: Flow<AppearancePreferences> = context.appearanceDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map(::mapPreferences)

    suspend fun setTheme(theme: ThemePreset) {
        context.appearanceDataStore.edit { it[THEME] = theme.name }
    }

    suspend fun setAccent(argb: Long) {
        context.appearanceDataStore.edit { it[ACCENT] = argb }
    }

    suspend fun setForceDarkCustom(enabled: Boolean) {
        context.appearanceDataStore.edit { it[FORCE_DARK_CUSTOM] = enabled }
    }

    suspend fun setGreetingName(name: String) {
        context.appearanceDataStore.edit { it[GREETING] = name.trim().take(40) }
    }

    suspend fun setMonitorProfile(profile: MonitorProfile) {
        context.appearanceDataStore.edit { it[MONITOR_PROFILE] = profile.name }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.appearanceDataStore.edit { it[REDUCE_MOTION] = enabled }
    }

    suspend fun addSearchQuery(query: String) {
        val normalized = query.trim()
        if (normalized.length < 2) return
        context.appearanceDataStore.edit { prefs ->
            val current = decodeHistory(prefs[SEARCH_HISTORY])
            val updated = (listOf(normalized) + current.filterNot { it.equals(normalized, ignoreCase = true) }).take(12)
            prefs[SEARCH_HISTORY] = json.encodeToString(historySerializer, updated)
        }
    }

    suspend fun clearSearchHistory() {
        context.appearanceDataStore.edit { it.remove(SEARCH_HISTORY) }
    }

    suspend fun toggleFavorite(id: String) {
        context.appearanceDataStore.edit { prefs ->
            val favorites = prefs[FAVORITES].orEmpty().toMutableSet()
            if (!favorites.add(id)) favorites.remove(id)
            prefs[FAVORITES] = favorites
        }
    }

    private fun mapPreferences(prefs: Preferences): AppearancePreferences {
        val theme = prefs[THEME]?.let { stored -> ThemePreset.entries.firstOrNull { it.name == stored } }
            ?: ThemePreset.DYNAMIC
        val monitor = prefs[MONITOR_PROFILE]?.let { stored -> MonitorProfile.entries.firstOrNull { it.name == stored } }
            ?: MonitorProfile.STANDARD
        return AppearancePreferences(
            theme = theme,
            customAccent = prefs[ACCENT] ?: 0xFF6D5DF6,
            forceDarkCustom = prefs[FORCE_DARK_CUSTOM] ?: false,
            greetingName = prefs[GREETING].orEmpty(),
            monitorProfile = monitor,
            searchHistory = decodeHistory(prefs[SEARCH_HISTORY]),
            favoriteIds = prefs[FAVORITES].orEmpty(),
            reduceMotion = prefs[REDUCE_MOTION] ?: false
        )
    }

    private fun decodeHistory(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(historySerializer, value)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    companion object {
        private val THEME = stringPreferencesKey("theme_preset")
        private val ACCENT = longPreferencesKey("custom_accent")
        private val FORCE_DARK_CUSTOM = booleanPreferencesKey("force_dark_custom")
        private val GREETING = stringPreferencesKey("greeting_name")
        private val MONITOR_PROFILE = stringPreferencesKey("monitor_profile")
        private val SEARCH_HISTORY = stringPreferencesKey("search_history")
        private val FAVORITES = stringSetPreferencesKey("favorite_ids")
        private val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
    }
}
