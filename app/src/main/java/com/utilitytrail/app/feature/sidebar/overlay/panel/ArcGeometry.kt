package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.ui.geometry.Offset
import com.utilitytrail.app.feature.sidebar.overlay.ScreenEdge
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Spreads [count] tiles over the half circle that faces the screen. Angles are in degrees: 0 points inward, negative is
 * up, or left at the top and bottom edges. The fan is the visible part of an endless wheel: tiles that leave at one end come back at the other. [radius] and
 * [tile] share any one unit.
 */
internal class ArcGeometry(
    private val count: Int,
    private val radius: Float,
    private val tile: Float,
) {
    /** The outermost angle a tile rests at: as far as it goes without touching the edge the fan opens from. */
    private val reach: Float = min(WIDEST_REACH, acos(min(1f, tile * EDGE_SPACING / radius)) * DEGREES)

    /** The angle from one tile to the next. */
    val step: Float =
        if (count < 2) {
            0f
        } else {
            val tightest = 2 * asin(min(1f, tile * SPACING / (2 * radius))) * DEGREES
            (2 * reach / (count - 1)).coerceIn(tightest, max(tightest, WIDEST_STEP))
        }
    private val halfSpan = step * (count - 1).coerceAtLeast(0) / 2

    /** Places on the whole wheel. Some stay empty if there are too few tiles to go around out of sight. */
    private val places: Int = if (count < 2) 1 else max(count, ceil(2 * (reach + FADE) / step).toInt())

    val canTurn: Boolean = count > 1

    /** The rotation it opens at: centered if everything fits, otherwise with the first tile at the top. */
    val start: Float = max(0f, halfSpan - reach)

    /** Half the length of the edge the fan takes up. */
    val halfHeight: Float = radius * sin((if (canTurn) reach else 0f) / DEGREES) + tile / 2

    fun angle(
        index: Int,
        rotation: Float,
    ): Float {
        val angle = index * step - halfSpan + rotation
        if (!canTurn) return angle
        val turn = places * step
        return (angle + turn / 2).mod(turn) - turn / 2
    }

    /** How many tiles [rotation] is away from [start], rounded. */
    fun stop(rotation: Float): Int = if (canTurn) ((rotation - start) / step).roundToInt() else 0

    fun nearestStop(rotation: Float): Float = start + stop(rotation) * step

    /** Whether the wheel at this [stop] looks the way it opened. */
    fun isStart(stop: Int): Boolean = stop.mod(places) == 0

    /** 1 within reach, fading to 0 for tiles that turn out of view. */
    fun visibility(angle: Float): Float = 1f - ((abs(angle) - reach) / FADE).coerceIn(0f, 1f)

    /** The tile in view closest to the direction [angle], or null if that points at none. */
    fun toward(
        angle: Float,
        rotation: Float,
    ): Int? =
        (0 until count)
            .filter { visibility(angle(it, rotation)) > MOSTLY_VISIBLE }
            .minByOrNull { abs(angle(it, rotation) - angle) }
            ?.takeIf { abs(angle(it, rotation) - angle) <= max(step / 2, AIM_REACH) }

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
        edge: ScreenEdge,
        distance: Float = radius,
    ): Offset = edge.inward * (distance * cos(angle / DEGREES)) + edge.along * (distance * sin(angle / DEGREES))

    companion object {
        const val DEGREES = (180 / PI).toFloat()
        private const val WIDEST_REACH = 78f
        private const val EDGE_SPACING = 0.6f
        private const val FADE = 14f
        private const val MOSTLY_VISIBLE = 0.5f
        private const val AIM_REACH = 20f
        private const val WIDEST_STEP = 48f
        private const val COVER = 0.62f
        private const val SPACING = 1.1f
    }
}
