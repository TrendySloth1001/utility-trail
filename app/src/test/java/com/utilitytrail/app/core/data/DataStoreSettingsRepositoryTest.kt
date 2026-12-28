package com.utilitytrail.app.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.ThemeMode
import com.utilitytrail.app.core.model.UpdateMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreSettingsRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun TestScope.createDataStore() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(temporaryFolder.root, "settings.preferences_pb")
        }

    @Test
    fun `returns defaults when nothing is stored`() =
        runTest {
            val repository = DataStoreSettingsRepository(createDataStore())

            assertThat(repository.settings.first()).isEqualTo(AppSettings())
        }

    @Test
    fun `stores every theme mode`() =
        runTest {
            val repository = DataStoreSettingsRepository(createDataStore())

            ThemeMode.entries.forEach { themeMode ->
                repository.setThemeMode(themeMode)
                assertThat(repository.settings.first().themeMode).isEqualTo(themeMode)
            }
        }

    @Test
    fun `changing one setting keeps the other`() =
        runTest {
            val repository = DataStoreSettingsRepository(createDataStore())

            repository.setThemeMode(ThemeMode.Dark)
            repository.setDynamicColor(true)

            assertThat(repository.settings.first())
                .isEqualTo(AppSettings(themeMode = ThemeMode.Dark, dynamicColor = true))
        }

    @Test
    fun `falls back to the default for an unknown stored theme`() =
        runTest {
            val dataStore = createDataStore()
            dataStore.edit { it[stringPreferencesKey("theme_mode")] = "sepia" }

            val settings = DataStoreSettingsRepository(dataStore).settings.first()

            assertThat(settings.themeMode).isEqualTo(ThemeMode.System)
        }

    @Test
    fun `remembers that the introduction was seen`() =
        runTest {
            val repository = DataStoreSettingsRepository(createDataStore())

            repository.setIntroSeen()

            assertThat(repository.settings.first().introSeen).isTrue()
        }

    @Test
    fun `keeps daily checks turned on in an earlier version`() =
        runTest {
            val dataStore = createDataStore()
            dataStore.edit { it[booleanPreferencesKey("auto_update_check")] = true }
            val repository = DataStoreSettingsRepository(dataStore)
            assertThat(repository.settings.first().updateMode).isEqualTo(UpdateMode.Daily)

            repository.setUpdateMode(UpdateMode.Offline)
            assertThat(repository.settings.first().updateMode).isEqualTo(UpdateMode.Offline)
        }
}
