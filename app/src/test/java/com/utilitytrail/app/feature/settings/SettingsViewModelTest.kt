package com.utilitytrail.app.feature.settings

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.ThemeMode
import com.utilitytrail.app.testing.FakeSettingsRepository
import com.utilitytrail.app.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModel = SettingsViewModel(FakeSettingsRepository())

    @Test
    fun `emits settings as they change`() =
        runTest {
            viewModel.settings.test {
                assertThat(awaitItem()).isNull()
                assertThat(awaitItem()).isEqualTo(AppSettings())

                viewModel.setThemeMode(ThemeMode.Dark)
                assertThat(awaitItem()).isEqualTo(AppSettings(themeMode = ThemeMode.Dark))

                viewModel.setDynamicColor(true)
                assertThat(awaitItem()).isEqualTo(AppSettings(ThemeMode.Dark, dynamicColor = true))
            }
        }
}
