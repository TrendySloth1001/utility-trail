package com.utilitytrail.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.utilitytrail.app.BuildConfig
import com.utilitytrail.app.core.data.AppsRepository
import com.utilitytrail.app.core.data.SidebarRepository
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.update.AppUpdater
import com.utilitytrail.app.feature.sidebar.FloatingAppLauncher
import com.utilitytrail.app.feature.sidebar.SidebarPermissions
import com.utilitytrail.app.feature.sidebar.SidebarStarter
import com.utilitytrail.app.feature.sidebar.fps.FrameRateAccess
import com.utilitytrail.app.feature.sidebar.key.EssentialKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val sidebar: SidebarSettings,
    val canDrawOverApps: Boolean,
    val canSeeUsage: Boolean,
    /** Shortcuts that are installed, in the user's order. */
    val shortcuts: List<String>,
    val gameCount: Int,
    val supportsFloatingWindows: Boolean,
    val showsFrameRate: Boolean,
) {
    val needsUsage = !sidebar.showEverywhere
    val hasPermissions = canDrawOverApps && (canSeeUsage || !needsUsage)
    val isOn = sidebar.enabled && hasPermissions
}

@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        private val sidebarRepository: SidebarRepository,
        private val appsRepository: AppsRepository,
        private val permissions: SidebarPermissions,
        private val starter: SidebarStarter,
        private val frameRateAccess: FrameRateAccess,
        launcher: FloatingAppLauncher,
        essentialKey: EssentialKey,
        updater: AppUpdater,
    ) : ViewModel() {
        val newerVersion = if (BuildConfig.SELF_UPDATE) updater.newerVersion else flowOf(null)

        /** Whether Android passes the Essential Key on to this app. */
        val hearsKey = essentialKey.isConnected

        private val device = MutableStateFlow<DeviceState?>(null)

        /** Null while loading. */
        val uiState: StateFlow<HomeUiState?> =
            combine(sidebarRepository.settings, device, frameRateAccess.setup) { settings, device, frameRate ->
                device?.let {
                    HomeUiState(
                        sidebar = settings,
                        canDrawOverApps = device.canDrawOverApps,
                        canSeeUsage = device.canSeeUsage,
                        shortcuts = settings.shortcuts.filter { it in device.packages },
                        gameCount = device.apps.count { settings.isGame(it.packageName, it.isGameByDefault) },
                        supportsFloatingWindows = launcher.isSupported,
                        showsFrameRate = frameRate.source != null,
                    )
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                initialValue = null,
            )

        /** Permissions and installed apps change outside the app, so call this whenever the screen comes back. */
        fun refresh() {
            frameRateAccess.refresh()
            viewModelScope.launch {
                device.value =
                    DeviceState(
                        canDrawOverApps = permissions.canDrawOverApps,
                        canSeeUsage = permissions.canSeeUsage,
                        apps = appsRepository.installedApps(),
                    )
                startIfReady()
            }
        }

        fun setEnabled(enabled: Boolean) {
            viewModelScope.launch {
                sidebarRepository.update { it.copy(enabled = enabled) }
                startIfReady()
            }
        }

        fun setShowEverywhere(everywhere: Boolean) {
            viewModelScope.launch {
                sidebarRepository.update { it.copy(showEverywhere = everywhere) }
                startIfReady()
            }
        }

        private suspend fun startIfReady() {
            val settings = sidebarRepository.settings.first()
            if (settings.enabled && permissions.areGrantedFor(settings)) starter.start()
        }

        private class DeviceState(
            val canDrawOverApps: Boolean,
            val canSeeUsage: Boolean,
            val apps: List<InstalledApp>,
        ) {
            val packages = apps.map { it.packageName }.toSet()
        }
    }
