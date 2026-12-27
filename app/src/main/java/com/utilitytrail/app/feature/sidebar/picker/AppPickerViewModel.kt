package com.utilitytrail.app.feature.sidebar.picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.utilitytrail.app.core.data.AppsRepository
import com.utilitytrail.app.core.data.SidebarRepository
import com.utilitytrail.app.core.model.InstalledApp
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PickableApp(
    val app: InstalledApp,
    val isShortcut: Boolean,
    val isGame: Boolean,
)

@HiltViewModel
class AppPickerViewModel
    @Inject
    constructor(
        private val sidebarRepository: SidebarRepository,
        appsRepository: AppsRepository,
    ) : ViewModel() {
        /** Null while loading. */
        val apps: StateFlow<List<PickableApp>?> =
            combine(flow { emit(appsRepository.installedApps()) }, sidebarRepository.settings) { apps, settings ->
                apps.map { app ->
                    PickableApp(
                        app = app,
                        isShortcut = app.packageName in settings.shortcuts,
                        isGame = settings.isGame(app.packageName, app.isGameByDefault),
                    )
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                initialValue = null,
            )

        fun setShortcut(
            packageName: String,
            included: Boolean,
        ) {
            viewModelScope.launch { sidebarRepository.update { it.withShortcut(packageName, included) } }
        }

        fun setGame(
            packageName: String,
            isGame: Boolean,
        ) {
            viewModelScope.launch { sidebarRepository.update { it.withGame(packageName, isGame) } }
        }
    }
