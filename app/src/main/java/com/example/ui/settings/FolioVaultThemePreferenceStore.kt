package com.example.ui.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.designsystem.FolioVaultThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.folioVaultSettings by preferencesDataStore(name = "foliovault_settings")
private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")

class FolioVaultThemePreferenceStore(private val context: Context) {
    val themeMode: Flow<FolioVaultThemeMode> = context.folioVaultSettings.data.map { preferences ->
        preferences[THEME_MODE_KEY]
            ?.let { stored -> runCatching { FolioVaultThemeMode.valueOf(stored) }.getOrNull() }
            ?: FolioVaultThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: FolioVaultThemeMode) {
        context.folioVaultSettings.edit { preferences ->
            preferences[THEME_MODE_KEY] = mode.name
        }
    }
}
