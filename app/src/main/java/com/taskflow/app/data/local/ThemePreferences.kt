package com.taskflow.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.taskflow.app.data.model.AppTheme
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_prefs")

class ThemePreferences(private val context: Context) {
    private val legacyDarkMode = booleanPreferencesKey("dark_mode")
    private val themeKey = stringPreferencesKey("theme_id")

    val theme: Flow<AppTheme> = context.dataStore.data.map { prefs ->
        AppTheme.fromPreferences(prefs[themeKey], prefs[legacyDarkMode])
    }

    suspend fun setTheme(theme: AppTheme) {
        context.dataStore.edit { prefs ->
            prefs.remove(legacyDarkMode)
            prefs[themeKey] = theme.id
        }
    }
}
