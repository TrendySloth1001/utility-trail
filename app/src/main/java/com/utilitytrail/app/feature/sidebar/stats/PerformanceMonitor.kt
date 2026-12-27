package com.utilitytrail.app.feature.sidebar.stats

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.Display
import com.utilitytrail.app.feature.sidebar.fps.FrameRateMonitor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

/** Reads device stats through public APIs, with no permissions. Only the frame rate needs extra setup. */
class PerformanceMonitor
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val frameRateMonitor: FrameRateMonitor,
    ) {
        /** Recent samples, oldest first, for as long as it is collected. */
        val history: Flow<List<PerformanceSample>> =
            flow {
                val reader = Reader()
                var samples = emptyList<PerformanceSample>()
                frameRateMonitor.connect().use { frameRate ->
                    while (true) {
                        if (reader.isScreenOn) {
                            samples = (samples + reader.read(frameRate.read())).takeLast(HISTORY_SIZE)
                            emit(samples)
                        }
                        delay(INTERVAL)
                    }
                }
            }.flowOn(Dispatchers.IO)

        private inner class Reader {
            private val activityManager = context.getSystemService(ActivityManager::class.java)
            private val powerManager = context.getSystemService(PowerManager::class.java)
            private val display =
                context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
            private val cores =
                File("/sys/devices/system/cpu")
                    .listFiles { file -> file.name.matches(Regex("cpu\\d+")) }
                    .orEmpty()
                    .mapNotNull { core ->
                        // The maximum never changes, so it is only read once.
                        val maximum = File(core, "cpufreq/cpuinfo_max_freq").readNumber()
                        maximum?.let { File(core, "cpufreq/scaling_cur_freq") to it }
                    }

            private var heat: HeatLevel? = null
            private var heatReadAt = 0L
            private var lastDownload: Pair<Long, Long>? = null

            val isScreenOn: Boolean
                get() = powerManager.isInteractive

            fun read(frameRate: Float?): PerformanceSample {
                val memory = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
                val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                return PerformanceSample(
                    frameRate = frameRate,
                    refreshRateHz = display.refreshRate.roundToInt(),
                    cpuSpeed =
                        averageCpuSpeed(
                            cores.mapNotNull { (speed, maximum) ->
                                speed.readNumber()?.let {
                                    it to
                                        maximum
                                }
                            },
                        ),
                    batteryTemperature =
                        battery
                            ?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                            ?.takeIf { it > 0 }
                            ?.let { it / 10f },
                    heat = readHeat(),
                    memoryUsed = 1f - memory.availMem.toFloat() / memory.totalMem,
                    memoryFreeBytes = memory.availMem,
                    batteryPercent = battery?.let(::percent),
                    downloadBytesPerSecond = readDownloadSpeed(),
                )
            }

            private fun File.readNumber(): Long? =
                try {
                    readText().trim().toLongOrNull()
                } catch (_: IOException) {
                    null // Offline core, or blocked on this device.
                }

            private fun percent(battery: Intent): Int? {
                val level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                return if (level >= 0 && scale > 0) level * 100 / scale else null
            }

            /** Asking more often than every ten seconds can return nothing. */
            private fun readHeat(): HeatLevel? {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
                val now = SystemClock.elapsedRealtime()
                if (heatReadAt == 0L || now - heatReadAt >= HEAT_INTERVAL.inWholeMilliseconds) {
                    heatReadAt = now
                    heat = HeatLevel.fromHeadroom(powerManager.getThermalHeadroom(0)) ?: heat
                }
                return heat
            }

            private fun readDownloadSpeed(): Long? {
                val total = TrafficStats.getTotalRxBytes()
                if (total == TrafficStats.UNSUPPORTED.toLong()) return null
                val now = SystemClock.elapsedRealtime()
                val previous = lastDownload
                lastDownload = now to total
                if (previous == null || now <= previous.first) return null
                return ((total - previous.second) * 1000 / (now - previous.first)).coerceAtLeast(0)
            }
        }

        companion object {
            const val HISTORY_SIZE = 60
            private val INTERVAL = 2.seconds
            private val HEAT_INTERVAL = 10.seconds
        }
    }
