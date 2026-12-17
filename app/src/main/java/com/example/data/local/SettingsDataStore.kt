package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.skyDashDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sky_dash_settings"
)

data class GameSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val showOnScreenControls: Boolean = false,
    val languageCode: String = "en"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val ON_SCREEN_CONTROLS = booleanPreferencesKey("on_screen_controls")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
    }

    val settingsFlow: Flow<GameSettings> = context.skyDashDataStore.data.map { prefs ->
        GameSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            showOnScreenControls = prefs[Keys.ON_SCREEN_CONTROLS] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en"
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.skyDashDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.skyDashDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.skyDashDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setOnScreenControls(enabled: Boolean) {
        context.skyDashDataStore.edit { it[Keys.ON_SCREEN_CONTROLS] = enabled }
    }

    suspend fun setLanguageCode(code: String) {
        context.skyDashDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }
}
