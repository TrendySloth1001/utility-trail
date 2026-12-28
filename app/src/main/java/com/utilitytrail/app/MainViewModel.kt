package com.utilitytrail.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.utilitytrail.app.core.data.SettingsRepository
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.update.AppUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel
    @Inject
    constructor(
        settingsRepository: SettingsRepository,
        updater: AppUpdater,
    ) : ViewModel() {
        init {
            if (BuildConfig.SELF_UPDATE) updater.checkIfDue()
        }

        /** Null until the stored settings are read; the splash screen stays up until then. */
        val settings: StateFlow<AppSettings?> =
            settingsRepository.settings.stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null,
            )
    }
