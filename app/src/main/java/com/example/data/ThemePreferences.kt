package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "roozkar_settings",
)

class ThemePreferences(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    private val colorPaletteKey = stringPreferencesKey("color_palette")
    private val amoledDarkKey = booleanPreferencesKey("amoled_dark")
    private val fontFamilyKey = stringPreferencesKey("font_family")
    private val isGridViewKey = booleanPreferencesKey("is_grid_view")
    private val hiddenSmartListsKey = stringSetPreferencesKey("hidden_smart_lists")
    private val guestModeKey = booleanPreferencesKey("guest_mode")
    private val githubRepoSlugKey = stringPreferencesKey("github_repo_slug")

    val themeMode: Flow<AppThemeMode> = dataStore.data.map { prefs ->
        AppThemeMode.fromKey(prefs[themeModeKey])
    }

    val themeSettings: Flow<ThemeSettings> = dataStore.data.map { prefs ->
        ThemeSettings(
            themeMode = AppThemeMode.fromKey(prefs[themeModeKey]),
            dynamicColor = prefs[dynamicColorKey] ?: true,
            palette = AppColorPalette.fromKey(prefs[colorPaletteKey]),
            amoledDark = prefs[amoledDarkKey] ?: false,
            fontFamily = AppFontFamily.fromKey(prefs[fontFamilyKey]),
            isGridView = prefs[isGridViewKey] ?: false,
            hiddenSmartListKeys = prefs[hiddenSmartListsKey] ?: emptySet(),
        )
    }

    val isGuestMode: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[guestModeKey] ?: false
    }

    val githubRepoSlug: Flow<String> = dataStore.data.map { prefs ->
        prefs[githubRepoSlugKey].orEmpty().ifBlank { GitHubReleaseRepository.DEFAULT_REPO_SLUG }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[themeModeKey] = mode.key
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[dynamicColorKey] = enabled
        }
    }

    suspend fun setColorPalette(palette: AppColorPalette) {
        dataStore.edit { prefs ->
            prefs[colorPaletteKey] = palette.key
        }
    }

    suspend fun setAmoledDark(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[amoledDarkKey] = enabled
        }
    }

    suspend fun setFontFamily(fontFamily: AppFontFamily) {
        dataStore.edit { prefs ->
            prefs[fontFamilyKey] = fontFamily.key
        }
    }

    suspend fun setGridView(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[isGridViewKey] = enabled
        }
    }

    suspend fun setSmartListVisible(type: SmartListType, visible: Boolean) {
        dataStore.edit { prefs ->
            val current = (prefs[hiddenSmartListsKey] ?: emptySet()).toMutableSet()
            if (visible) {
                current.remove(type.routeKey)
            } else {
                val visibleCount = SmartListType.entries.count { it.routeKey !in current }
                if (visibleCount > 1) {
                    current.add(type.routeKey)
                }
            }
            prefs[hiddenSmartListsKey] = current
        }
    }

    suspend fun resetSmartListVisibility() {
        dataStore.edit { prefs ->
            prefs[hiddenSmartListsKey] = emptySet()
        }
    }

    suspend fun setGuestMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[guestModeKey] = enabled
        }
    }

    suspend fun setGitHubRepoSlug(slug: String) {
        dataStore.edit { prefs ->
            prefs[githubRepoSlugKey] = slug
        }
    }
}
