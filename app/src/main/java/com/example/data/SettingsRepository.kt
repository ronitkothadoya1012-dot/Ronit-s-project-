package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.SaveFilenameMode
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.voxSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vox_settings"
)

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.voxSettingsDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_VOICE_ID = stringPreferencesKey("default_voice_id")
        val DEFAULT_STYLE_ID = stringPreferencesKey("default_style_id")
        val DEFAULT_SPEED = floatPreferencesKey("default_playback_speed")
        val SAVE_FILENAME_MODE = stringPreferencesKey("save_filename_mode")
    }

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            defaultVoiceId = prefs[Keys.DEFAULT_VOICE_ID] ?: "Kore",
            defaultStylePresetId = prefs[Keys.DEFAULT_STYLE_ID] ?: "natural",
            defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            saveFilenameMode = prefs[Keys.SAVE_FILENAME_MODE]
                ?.let { runCatching { SaveFilenameMode.valueOf(it) }.getOrNull() }
                ?: SaveFilenameMode.DATE_ONLY
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultVoice(voiceId: String) {
        dataStore.edit { it[Keys.DEFAULT_VOICE_ID] = voiceId }
    }

    suspend fun setDefaultStylePreset(styleId: String) {
        dataStore.edit { it[Keys.DEFAULT_STYLE_ID] = styleId }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Float) {
        dataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    }

    suspend fun setSaveFilenameMode(mode: SaveFilenameMode) {
        dataStore.edit { it[Keys.SAVE_FILENAME_MODE] = mode.name }
    }
}
