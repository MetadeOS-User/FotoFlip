package com.fotoflip.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "fotoflip_settings",
)

enum class ThemeMode { DARK, LIGHT, SYSTEM }

data class AppSettings(
    /** true = fotos mais recentes primeiro. */
    val newestFirst: Boolean = true,
    val haptics: Boolean = true,
    val theme: ThemeMode = ThemeMode.DARK,
)

/** Preferências do app guardadas com DataStore. */
class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AppSettings(
                newestFirst = prefs[NEWEST_FIRST] ?: true,
                haptics = prefs[HAPTICS] ?: true,
                theme = ThemeMode.entries.firstOrNull { it.name == prefs[THEME] } ?: ThemeMode.DARK,
            )
        }

    suspend fun setNewestFirst(value: Boolean) {
        dataStore.edit { it[NEWEST_FIRST] = value }
    }

    suspend fun setHaptics(value: Boolean) {
        dataStore.edit { it[HAPTICS] = value }
    }

    suspend fun setTheme(value: ThemeMode) {
        dataStore.edit { it[THEME] = value.name }
    }

    private companion object {
        val NEWEST_FIRST = booleanPreferencesKey("newest_first")
        val HAPTICS = booleanPreferencesKey("haptics")
        val THEME = stringPreferencesKey("theme")
    }
}
