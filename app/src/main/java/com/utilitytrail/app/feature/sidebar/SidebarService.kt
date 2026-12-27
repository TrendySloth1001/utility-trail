package com.utilitytrail.app.feature.sidebar

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.utilitytrail.app.MainActivity
import com.utilitytrail.app.R
import com.utilitytrail.app.core.data.AppsRepository
import com.utilitytrail.app.core.data.SidebarRepository
import com.utilitytrail.app.feature.sidebar.overlay.OverlayDependencies
import com.utilitytrail.app.feature.sidebar.overlay.SidebarOverlay
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Runs while the sidebar is turned on, and shows the edge handle in games, or everywhere if the user prefers. */
@AndroidEntryPoint
class SidebarService : Service() {
    @Inject lateinit var sidebarRepository: SidebarRepository

    @Inject lateinit var appsRepository: AppsRepository

    @Inject lateinit var visibleAppsMonitor: VisibleAppsMonitor

    @Inject lateinit var permissions: SidebarPermissions

    @Inject lateinit var overlayDependencies: OverlayDependencies

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var overlay: SidebarOverlay

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        overlay =
            SidebarOverlay(
                context = this,
                scope = scope,
                dependencies = overlayDependencies,
                // Android 17 ignores volume changes unless a user action started the service, which isn't the case
                // after a reboot or an update. Opening the panel is one, so start it again from there.
                onUserAction = { start(this) },
            )
        scope.launch {
            sidebarRepository.settings
                .map { it.showEverywhere }
                .distinctUntilChanged()
                .flatMapLatest { everywhere ->
                    // Games don't need detecting when the sidebar shows everywhere.
                    if (everywhere) flowOf(emptySet()) else visibleAppsMonitor.visiblePackages
                }.combine(sidebarRepository.settings) { visible, settings ->
                    val inGame = visible.any { settings.isGame(it, appsRepository.isGameByDefault(it)) }
                    settings to inGame
                }.flowOn(Dispatchers.Default)
                .collect { (settings, inGame) ->
                    when {
                        !settings.enabled -> stopSelf()
                        !permissions.canDrawOverApps -> overlay.hide()
                        inGame || settings.showEverywhere -> overlay.show(settings, inGame)
                        else -> overlay.hide()
                    }
                }
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        startInForeground() // Every start has to be answered with this, even while already running.
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlay.onScreenChanged()
    }

    override fun onDestroy() {
        overlay.hide()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startInForeground() {
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.sidebar_title),
                NotificationManager.IMPORTANCE_MIN,
            )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val openApp =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat
                .Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_sidebar)
                .setContentTitle(getString(R.string.sidebar_notification))
                .setContentIntent(openApp)
                .setOngoing(true)
                .build()
        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    companion object {
        private const val CHANNEL_ID = "sidebar"
        private const val NOTIFICATION_ID = 1

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, SidebarService::class.java))
        }
    }
}
