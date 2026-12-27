package com.utilitytrail.app.feature.sidebar.fps

import com.utilitytrail.app.core.data.AppsRepository
import com.utilitytrail.app.core.data.SidebarRepository
import com.utilitytrail.app.feature.sidebar.VisibleAppsMonitor
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Reads the frame rate from within the app. Only use it while [DirectStatus.Ready]. */
class DirectFrameRate
    @Inject
    constructor(
        private val visibleApps: VisibleAppsMonitor,
        private val sidebarRepository: SidebarRepository,
        private val appsRepository: AppsRepository,
    ) {
        private val reader = FrameRateReader(::runCommand)

        suspend fun read(): Float? {
            val settings = sidebarRepository.settings.first()
            val apps =
                appsToMeasure(visibleApps.visiblePackages.first()) {
                    settings.isGame(it, appsRepository.isGameByDefault(it))
                }
            return reader.read(apps, System.nanoTime())
        }
    }

/** The game, even with other apps floating over it. Without a game, everything on screen. */
internal fun appsToMeasure(
    visible: Set<String>,
    isGame: (String) -> Boolean,
): Set<String> = visible.filter(isGame).toSet().ifEmpty { visible }
