package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.utilitytrail.app.feature.sidebar.overlay.ScreenEdge
import kotlin.math.abs
import kotlin.math.atan2

/** Picks an app by the direction of a swipe away from the middle of the arc. Letting go opens it. */
internal class ArcAim(
    private val dial: ArcDial,
    private val edge: ScreenEdge,
    private val radius: Float,
    /** Shorter swipes pick nothing, so sliding back cancels. */
    private val minimum: Float,
    private val onOpen: (index: Int) -> Unit,
) {
    /** The app the swipe points at now. */
    var target by mutableStateOf<Int?>(null)
        private set

    /** Whether a drag that starts at [from], relative to the center, aims rather than turns the dial. */
    fun startsWith(
        from: Offset,
        swipe: Offset,
    ): Boolean {
        val distance = from.getDistance()
        // Around the middle there is nothing to roll.
        if (distance < radius / 2) return true
        val outward = (from.x * swipe.x + from.y * swipe.y) / distance
        val across = (from.x * swipe.y - from.y * swipe.x) / distance
        return outward > abs(across)
    }

    fun follow(swipe: Offset) {
        target = if (swipe.getDistance() < minimum) null else dial.geometry.toward(angleOf(swipe), dial.rotation)
    }

    fun release() {
        target?.let(onOpen)
    }

    fun cancel() {
        target = null
    }

    private fun angleOf(swipe: Offset): Float =
        atan2(
            swipe.x * edge.along.x + swipe.y * edge.along.y,
            swipe.x * edge.inward.x + swipe.y * edge.inward.y,
        ) * ArcGeometry.DEGREES
}
