package com.utilitytrail.app.core.data

import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(themeMode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)

    suspend fun setIntroSeen()

    suspend fun setAutoUpdateCheck(enabled: Boolean)

    suspend fun setUpdateChecked(
        atMillis: Long,
        latestVersion: String,
    )
}
