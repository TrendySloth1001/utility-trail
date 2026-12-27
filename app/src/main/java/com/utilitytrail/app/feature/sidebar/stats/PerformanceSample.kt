package com.utilitytrail.app.feature.sidebar.stats

import kotlin.math.roundToInt

/** One reading of the device. Null means this device doesn't report the value. */
data class PerformanceSample(
    /** Frames per second of the app on screen. Only available once the user has set it up. */
    val frameRate: Float?,
    /** The screen's refresh rate, which is not the frame rate of the app on it. */
    val refreshRateHz: Int,
    /** How fast the CPU cores run compared to their maximum, from 0 to 1. */
    val cpuSpeed: Float?,
    val batteryTemperature: Float?,
    val heat: HeatLevel?,
    /** Share of memory in use, from 0 to 1. */
    val memoryUsed: Float,
    val memoryFreeBytes: Long,
    val batteryPercent: Int?,
    val downloadBytesPerSecond: Long?,
)

/** The lowest and average frame rate, leaving out moments when nothing moved on screen. */
data class FrameRateSummary(
    val low: Int,
    val average: Int,
) {
    companion object {
        /** Null if the frame rate was never available. */
        fun of(samples: List<PerformanceSample>): FrameRateSummary? {
            val known = samples.mapNotNull { it.frameRate }.ifEmpty { return null }
            val moving = known.filter { it > 0 }.ifEmpty { known }
            return FrameRateSummary(low = moving.min().roundToInt(), average = moving.average().roundToInt())
        }
    }
}

enum class HeatLevel {
    Cool,
    Warm,
    Hot,
    ;

    companion object {
        /** Android defines 1.0 as the point where the device starts slowing down noticeably. */
        fun fromHeadroom(headroom: Float): HeatLevel? =
            when {
                headroom.isNaN() -> null
                headroom < 0.75f -> Cool
                headroom < 0.95f -> Warm
                else -> Hot
            }
    }
}

/** Average of current/maximum speed over all cores that report both. */
fun averageCpuSpeed(cores: List<Pair<Long, Long>>): Float? =
    cores
        .filter { (_, maximum) -> maximum > 0 }
        .map { (current, maximum) -> (current.toFloat() / maximum).coerceIn(0f, 1f) }
        .takeIf { it.isNotEmpty() }
        ?.average()
        ?.toFloat()
