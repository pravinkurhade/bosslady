package com.example.bosslady.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.bosslady.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

class AppSettingsStore(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val legacySeedRemovedKey = booleanPreferencesKey("legacy_seed_products_removed")

    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { prefs ->
        ThemeMode.entries.firstOrNull { it.name == prefs[themeKey] } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun legacySeedProductsRemoved(): Boolean {
        return context.settingsDataStore.data.first()[legacySeedRemovedKey] == true
    }

    suspend fun markLegacySeedProductsRemoved() {
        context.settingsDataStore.edit { prefs ->
            prefs[legacySeedRemovedKey] = true
        }
    }
}
