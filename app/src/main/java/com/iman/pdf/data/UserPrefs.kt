package com.iman.pdf.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
    private val ttsSpeedKey = floatPreferencesKey("tts_speed")
    private val ttsVoiceKey = stringPreferencesKey("tts_voice")
    private val hideRecentKey = booleanPreferencesKey("hide_recent")

    val userName: Flow<String> =
        context.dataStore.data.map { it[nameKey] ?: "Indrajit" }

    val themeMode: Flow<String> =
        context.dataStore.data.map { it[themeKey] ?: "SYSTEM" }

    val language: Flow<String> =
        context.dataStore.data.map { it[languageKey] ?: "system" }

    val photoPath: Flow<String> =
        context.dataStore.data.map { it[photoKey] ?: "" }

    val readingMode: Flow<String> =
        context.dataStore.data.map { it[readingModeKey] ?: "NORMAL" }

    val pageTransition: Flow<String> =
        context.dataStore.data.map { it[transitionKey] ?: "CONTINUOUS" }

    val ttsSpeed: Flow<Float> =
        context.dataStore.data.map { it[ttsSpeedKey] ?: 1f }

    val ttsVoice: Flow<String> =
        context.dataStore.data.map { it[ttsVoiceKey] ?: "system" }

    val hideRecent: Flow<Boolean> =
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

    suspend fun setTtsSpeed(value: Float) {
        context.dataStore.edit { it[ttsSpeedKey] = value }
    }

    suspend fun setTtsVoice(value: String) {
        context.dataStore.edit { it[ttsVoiceKey] = value }
    }

    suspend fun setHideRecent(value: Boolean) {
        context.dataStore.edit { it[hideRecentKey] = value }
    }
}
