package com.utilitytrail.app.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DataStoreSettingsRepository
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : SettingsRepository {
        override val settings: Flow<AppSettings> =
            dataStore.data
                // An unreadable file falls back to defaults instead of crashing at launch.
                .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
                .map { preferences -> preferences.toAppSettings() }

        override suspend fun setThemeMode(themeMode: ThemeMode) {
            dataStore.edit { it[Keys.ThemeMode] = themeMode.storedValue }
        }

        override suspend fun setDynamicColor(enabled: Boolean) {
            dataStore.edit { it[Keys.DynamicColor] = enabled }
        }

        override suspend fun setIntroSeen() {
            dataStore.edit { it[Keys.IntroSeen] = true }
        }

        private fun Preferences.toAppSettings(): AppSettings {
            val defaults = AppSettings()
            return AppSettings(
                themeMode =
                    ThemeMode.entries.find { it.storedValue == this[Keys.ThemeMode] } ?: defaults.themeMode,
                dynamicColor = this[Keys.DynamicColor] ?: defaults.dynamicColor,
                introSeen = this[Keys.IntroSeen] ?: defaults.introSeen,
            )
        }

        private object Keys {
            val ThemeMode = stringPreferencesKey("theme_mode")
            val DynamicColor = booleanPreferencesKey("dynamic_color")
            val IntroSeen = booleanPreferencesKey("intro_seen")
        }
    }

/** Written to disk, so it must not depend on enum names, which R8 or a refactor can change. */
private val ThemeMode.storedValue: String
    get() =
        when (this) {
            ThemeMode.System -> "system"
            ThemeMode.Light -> "light"
            ThemeMode.Dark -> "dark"
        }
