package com.utilitytrail.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.utilitytrail.app.core.data.SettingsRepository
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.ThemeMode
import com.utilitytrail.app.core.update.newerVersion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
    ) : ViewModel() {
        val newerVersion = settingsRepository.newerVersion

        /** Null while loading. */
        val settings: StateFlow<AppSettings?> =
            settingsRepository.settings.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                initialValue = null,
            )

        fun setThemeMode(themeMode: ThemeMode) {
            viewModelScope.launch { settingsRepository.setThemeMode(themeMode) }
        }

        fun setDynamicColor(enabled: Boolean) {
            viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
        }
    }
