package com.utilitytrail.app.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.ThemeMode
import com.utilitytrail.app.core.model.UpdateMode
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

        override suspend fun setUpdateMode(mode: UpdateMode) {
            dataStore.edit { it[Keys.UpdateMode] = mode.key }
        }

        override suspend fun dismissVersion(version: String) {
            dataStore.edit { it[Keys.DismissedVersion] = version }
        }

        override suspend fun setUpdateChecked(
            atMillis: Long,
            latestVersion: String,
        ) {
            dataStore.edit {
                it[Keys.LastUpdateCheck] = atMillis
                it[Keys.LatestVersion] = latestVersion
            }
        }

        private fun Preferences.toAppSettings(): AppSettings {
            val defaults = AppSettings()
            return AppSettings(
                themeMode =
                    ThemeMode.entries.find { it.storedValue == this[Keys.ThemeMode] } ?: defaults.themeMode,
                dynamicColor = this[Keys.DynamicColor] ?: defaults.dynamicColor,
                introSeen = this[Keys.IntroSeen] ?: defaults.introSeen,
                updateMode =
                    UpdateMode.entries.find { it.key == this[Keys.UpdateMode] }
                        // Version 0.4 only had a switch for daily checks.
                        ?: UpdateMode.Daily.takeIf { this[Keys.AutoUpdateCheck] == true },
                lastUpdateCheck = this[Keys.LastUpdateCheck] ?: defaults.lastUpdateCheck,
                latestVersion = this[Keys.LatestVersion],
                dismissedVersion = this[Keys.DismissedVersion],
            )
        }

        private object Keys {
            val ThemeMode = stringPreferencesKey("theme_mode")
            val DynamicColor = booleanPreferencesKey("dynamic_color")
            val IntroSeen = booleanPreferencesKey("intro_seen")
            val AutoUpdateCheck = booleanPreferencesKey("auto_update_check")
            val UpdateMode = stringPreferencesKey("update_mode")
            val DismissedVersion = stringPreferencesKey("dismissed_version")
            val LastUpdateCheck = longPreferencesKey("last_update_check")
            val LatestVersion = stringPreferencesKey("latest_version")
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
