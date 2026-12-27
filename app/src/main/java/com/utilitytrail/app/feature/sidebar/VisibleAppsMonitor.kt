package com.utilitytrail.app.feature.sidebar

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.shareIn
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/** Android has no callback for "another app opened", so this reads usage events once a second while the screen is on. */
@Singleton
class VisibleAppsMonitor
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        /** Shared, so showing the frame rate in a game doesn't read the events twice. */
        val visiblePackages: Flow<Set<String>> =
            flow {
                val usageStats = context.getSystemService(UsageStatsManager::class.java)
                val power = context.getSystemService(PowerManager::class.java)
                val activities = VisibleActivities()
                var readFrom = System.currentTimeMillis() - INITIAL_HISTORY.inWholeMilliseconds
                while (true) {
                    if (power.isInteractive) {
                        val now = System.currentTimeMillis()
                        activities.read(usageStats.queryEvents(readFrom, now))
                        // Events can arrive late. Reading some twice is harmless: the last one per activity wins.
                        readFrom = now - OVERLAP.inWholeMilliseconds
                        emit(activities.packages)
                    }
                    delay(INTERVAL)
                }
            }.distinctUntilChanged().shareIn(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000, replayExpirationMillis = 0),
                replay = 1,
            )

        private fun VisibleActivities.read(events: UsageEvents?) {
            val event = UsageEvents.Event()
            while (events?.getNextEvent(event) == true) {
                val activity = VisibleActivities.Activity(event.packageName ?: continue, event.className ?: continue)
                when (event.eventType) {
                    RESUMED -> onResumed(activity)
                    STOPPED, DESTROYED -> onStopped(activity)
                }
            }
        }

        private companion object {
            val INTERVAL = 1.seconds
            val OVERLAP = 3.seconds

            /** Finds a game that was already open if the service restarts. */
            val INITIAL_HISTORY = 6.hours

            const val RESUMED = 1 // ACTIVITY_RESUMED, called MOVE_TO_FOREGROUND before Android 10
            const val DESTROYED = 24 // ACTIVITY_DESTROYED, not public

            /** Android 8 and 9 don't report stops, so pausing has to do. */
            val STOPPED = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) 23 else 2
        }
    }
