package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Spreads [count] tiles over the half circle that faces the screen. Angles are in degrees: 0 points inward, negative is
 * up. If the tiles don't fit, the fan turns like a dial. [radius] and [tile] share any one unit.
 */
internal class ArcGeometry(
    private val count: Int,
    private val radius: Float,
    private val tile: Float,
) {
    /** The outermost angle a tile rests at: as far as it goes without touching the edge the fan opens from. */
    private val reach: Float = min(WIDEST_REACH, acos(min(1f, tile * EDGE_SPACING / radius)) * DEGREES)

    private val step: Float =
        if (count < 2) {
            0f
        } else {
            val tightest = 2 * asin(min(1f, tile * SPACING / (2 * radius))) * DEGREES
            (2 * reach / (count - 1)).coerceIn(tightest, max(tightest, WIDEST_STEP))
        }
    private val halfSpan = step * (count - 1).coerceAtLeast(0) / 2

    /** How far the fan can turn either way. 0 if everything fits. */
    val maxRotation: Float = max(0f, halfSpan - reach)

    /** Half the height the fan takes up. */
    val halfHeight: Float = radius * sin(min(halfSpan, reach) / DEGREES) + tile / 2

    fun angle(
        index: Int,
        rotation: Float,
    ): Float = index * step - halfSpan + rotation

    /** 1 within reach, fading to 0 for tiles that turn out of view. */
    fun visibility(angle: Float): Float = 1f - ((abs(angle) - reach) / FADE).coerceIn(0f, 1f)

    /** Whether a tile covers the point of the arc at [angle]. */
    fun isCovered(
        angle: Float,
        rotation: Float,
    ): Boolean {
        val tileReach = asin(min(1f, tile * COVER / (2 * radius))) * 2 * DEGREES
        return (0 until count).any { index ->
            val tileAngle = angle(index, rotation)
            visibility(tileAngle) > 0f && abs(tileAngle - angle) < tileReach
        }
    }

    /** Relative to the center of the fan. */
    fun position(
        angle: Float,
        onLeft: Boolean,
        distance: Float = radius,
    ): Offset {
        val inward = distance * cos(angle / DEGREES)
        return Offset(if (onLeft) inward else -inward, distance * sin(angle / DEGREES))
    }

    companion object {
        const val DEGREES = (180 / PI).toFloat()
        private const val WIDEST_REACH = 78f
        private const val EDGE_SPACING = 0.6f
        private const val FADE = 14f
        private const val WIDEST_STEP = 48f
        private const val COVER = 0.62f
        private const val SPACING = 1.16f
    }
}
