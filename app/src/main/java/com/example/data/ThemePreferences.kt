package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "roozkar_settings",
)

class ThemePreferences(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val guestModeKey = booleanPreferencesKey("guest_mode")

    val themeMode: Flow<AppThemeMode> = dataStore.data.map { prefs ->
        AppThemeMode.fromKey(prefs[themeModeKey])
    }

    val isGuestMode: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[guestModeKey] ?: false
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[themeModeKey] = mode.key
        }
    }

    suspend fun setGuestMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[guestModeKey] = enabled
        }
    }
}
