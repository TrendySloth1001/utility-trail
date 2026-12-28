package com.utilitytrail.app.feature.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.utilitytrail.app.core.data.SettingsRepository
import com.utilitytrail.app.core.model.UpdateMode
import com.utilitytrail.app.core.update.AppUpdater
import com.utilitytrail.app.core.update.Release
import com.utilitytrail.app.core.update.UpdateState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UpdateViewModel
    @Inject
    constructor(
        private val updater: AppUpdater,
        private val settingsRepository: SettingsRepository,
    ) : ViewModel() {
        val state: StateFlow<UpdateState> = updater.state

        /** Null while loading. */
        val mode: StateFlow<UpdateMode?> =
            settingsRepository.settings
                .map { it.updateMode ?: UpdateMode.OnRequest }
                .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

        private val mutableCanInstall = MutableStateFlow(updater.canInstall)
        val canInstall: StateFlow<Boolean> = mutableCanInstall.asStateFlow()
        private var isAsking = false

        init {
            // Opening this screen is asking for it, unless the user wants to stay offline.
            if (state.value is UpdateState.Idle || state.value is UpdateState.UpToDate) check()
        }

        fun check() = updater.check()

        fun download(release: Release) = updater.download(release)

        fun cancel() = updater.cancelDownload()

        fun install() = updater.install()

        fun onAskForAccess() {
            isAsking = true
        }

        /** Back from the system's settings it goes on by itself, so allowing it is the last step. */
        fun onResume() {
            mutableCanInstall.value = updater.canInstall
            if (isAsking && updater.canInstall) updater.install()
            isAsking = false
        }

        fun setMode(mode: UpdateMode) {
            viewModelScope.launch {
                settingsRepository.setUpdateMode(mode)
                if (mode == UpdateMode.Offline) {
                    updater.goOffline()
                } else if (state.value is UpdateState.Idle) {
                    check()
                }
            }
        }
    }
