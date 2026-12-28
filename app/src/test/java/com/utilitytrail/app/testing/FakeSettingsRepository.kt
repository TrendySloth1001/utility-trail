package com.utilitytrail.app.testing

import com.utilitytrail.app.core.data.SettingsRepository
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.ThemeMode
import com.utilitytrail.app.core.model.UpdateMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeSettingsRepository : SettingsRepository {
    override val settings = MutableStateFlow(AppSettings())

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        settings.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        settings.update { it.copy(dynamicColor = enabled) }
    }

    override suspend fun setIntroSeen() {
        settings.update { it.copy(introSeen = true) }
    }

    override suspend fun setUpdateMode(mode: UpdateMode) {
        settings.update { it.copy(updateMode = mode) }
    }

    override suspend fun dismissVersion(version: String) {
        settings.update { it.copy(dismissedVersion = version) }
    }

    override suspend fun setUpdateChecked(
        atMillis: Long,
        latestVersion: String,
    ) {
        settings.update { it.copy(lastUpdateCheck = atMillis, latestVersion = latestVersion) }
    }
}
