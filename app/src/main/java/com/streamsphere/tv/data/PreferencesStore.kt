package com.streamsphere.tv.data

import android.content.Context
import com.streamsphere.tv.model.AppSettings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class PreferencesStore(context: Context) {

    private val prefs = context.getSharedPreferences("streamsphere_tv_prefs", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getFavorites(): Set<Int> {
        val raw = prefs.getString(KEY_FAVORITES, null) ?: return emptySet()
        return runCatching { json.decodeFromString<List<Int>>(raw).toSet() }.getOrDefault(emptySet())
    }

    fun saveFavorites(ids: Set<Int>) {
        prefs.edit().putString(KEY_FAVORITES, json.encodeToString(ids.toList())).apply()
    }

    fun getRecentIds(): List<Int> {
        val raw = prefs.getString(KEY_RECENT, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<Int>>(raw) }.getOrDefault(emptyList())
    }

    fun saveRecentIds(ids: List<Int>) {
        prefs.edit().putString(KEY_RECENT, json.encodeToString(ids.take(MAX_RECENT))).apply()
    }

    fun getSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().putString(KEY_SETTINGS, json.encodeToString(settings)).apply()
    }

    companion object {
        private const val KEY_FAVORITES = "favorites_v1"
        private const val KEY_RECENT = "recent_v1"
        private const val KEY_SETTINGS = "settings_v1"
        private const val MAX_RECENT = 40
    }
}
