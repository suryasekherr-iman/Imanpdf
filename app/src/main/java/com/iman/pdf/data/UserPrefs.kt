package com.iman.pdf.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "iman_prefs")

class UserPrefs(private val context: Context) {

    private val nameKey = stringPreferencesKey("user_name")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val languageKey = stringPreferencesKey("language")
    private val photoKey = stringPreferencesKey("photo_path")
    private val readingModeKey = stringPreferencesKey("reading_mode")
    private val transitionKey = stringPreferencesKey("page_transition")
    private val ttsSpeedIndexKey = intPreferencesKey("tts_speed_index")
    private val ttsVoiceIndexKey = intPreferencesKey("tts_voice_index")
    private val hideRecentKey = booleanPreferencesKey("hide_recent")

    val userName: Flow<String> =
        context.dataStore.data.map { it[nameKey] ?: "Indrajit" }

    val themeMode: Flow<String> =
        context.dataStore.data.map { it[themeKey] ?: "SYSTEM" }

    val language: Flow<String> =
        context.dataStore.data.map { it[languageKey] ?: "system" }

    val photoPath: Flow<String> =
        context.dataStore.data.map { it[photoKey] ?: "" }

    /** "normal", "night" or "sepia". */
    val readingMode: Flow<String> =
        context.dataStore.data.map { prefs ->
            when (prefs[readingModeKey]?.lowercase()) {
                "night" -> "night"
                "sepia" -> "sepia"
                else -> "normal"
            }
        }

    /** "continuous" or "snap" (page by page). */
    val pageTransition: Flow<String> =
        context.dataStore.data.map { prefs ->
            when (prefs[transitionKey]) {
                "PAGE", "snap" -> "snap"
                else -> "continuous"
            }
        }

    /** Index into the Read aloud speed list: 0.75x, 1x, 1.25x, 1.5x, 2x. */
    val ttsSpeedIndex: Flow<Int> =
        context.dataStore.data.map { it[ttsSpeedIndexKey] ?: 1 }

    /** Index into the Read aloud voice list: system, English, Hindi, Bengali. */
    val ttsVoiceIndex: Flow<Int> =
        context.dataStore.data.map { it[ttsVoiceIndexKey] ?: 0 }

    val hideRecentDocuments: Flow<Boolean> =
        context.dataStore.data.map { it[hideRecentKey] ?: false }

    suspend fun setUserName(value: String) {
        context.dataStore.edit { it[nameKey] = value }
    }

    suspend fun setThemeMode(value: String) {
        context.dataStore.edit { it[themeKey] = value }
    }

    suspend fun setLanguage(value: String) {
        context.dataStore.edit { it[languageKey] = value }
    }

    suspend fun setPhotoPath(value: String) {
        context.dataStore.edit { it[photoKey] = value }
    }

    suspend fun setReadingMode(value: String) {
        context.dataStore.edit { it[readingModeKey] = value }
    }

    suspend fun setPageTransition(value: String) {
        context.dataStore.edit { it[transitionKey] = value }
    }

    suspend fun setTtsSpeedIndex(value: Int) {
        context.dataStore.edit { it[ttsSpeedIndexKey] = value }
    }

    suspend fun setTtsVoiceIndex(value: Int) {
        context.dataStore.edit { it[ttsVoiceIndexKey] = value }
    }

    suspend fun setHideRecentDocuments(value: Boolean) {
        context.dataStore.edit { it[hideRecentKey] = value }
    }
}
