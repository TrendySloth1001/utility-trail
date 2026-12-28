package com.utilitytrail.app.feature.sidebar.controls

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Converts between Android's stored brightness (1 to 255) and a slider position (0 to 1) on the curve the system's own
 * slider uses, so both show the same level. The curve is hybrid log-gamma: even steps look evenly bright.
 */
internal object BrightnessScale {
    private const val DARKEST = 1
    private const val BRIGHTEST = 255
    private const val RANGE = 12f
    private const val R = 0.5f
    private const val A = 0.17883277f
    private const val B = 0.28466892f
    private const val C = 0.55991073f

    fun toSlider(stored: Int): Float {
        val light = (stored - DARKEST).toFloat() / (BRIGHTEST - DARKEST) * RANGE
        return (if (light <= 1f) sqrt(light.coerceAtLeast(0f)) * R else A * ln(light - B) + C).coerceIn(0f, 1f)
    }

    fun toStored(slider: Float): Int {
        val position = slider.coerceIn(0f, 1f)
        val light = if (position <= R) (position / R) * (position / R) else exp((position - C) / A) + B
        return (DARKEST + light / RANGE * (BRIGHTEST - DARKEST)).roundToInt().coerceIn(DARKEST, BRIGHTEST)
    }
}
