package com.utilitytrail.app.feature.sidebar.overlay.panel

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker1D
import androidx.compose.ui.platform.LocalView
import com.utilitytrail.app.feature.sidebar.overlay.ScreenEdge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** Turns the fan: it follows the finger, spins on after a flick and always stops with an app in each place. */
internal class ArcDial(
    val geometry: ArcGeometry,
    private val scope: CoroutineScope,
) {
    /** In degrees, growing downward. Not limited to one turn. */
    var rotation by mutableFloatStateOf(geometry.start)
        private set

    private var spin: Job? = null

    val isSpinning: Boolean get() = spin?.isActive == true

    fun turnBy(degrees: Float) {
        rotation += degrees
    }

    fun stop() {
        spin?.cancel()
    }

    /** Lets go at [velocity] degrees per second. */
    fun release(velocity: Float) {
        stop()
        val speed = velocity.coerceIn(-MAX_VELOCITY, MAX_VELOCITY)
        val from = rotation
        val natural = Friction.calculateTargetValue(from, speed) - from
        val target = geometry.nearestStop(from + natural)
        spin =
            scope.launch {
                val state = AnimationState(initialValue = from, initialVelocity = speed)
                val distance = target - from
                if (abs(natural) > geometry.step / 2 && sign(distance) == sign(natural)) {
                    // A slightly different speed makes it run out right at the stop, so nothing pulls it there.
                    AnimationState(initialValue = from, initialVelocity = speed * distance / natural)
                        .animateDecay(Friction) { rotation = value }
                    AnimationState(initialValue = rotation).animateTo(target, Settle) { rotation = value }
                } else {
                    state.animateTo(target, Settle) { rotation = value }
                }
            }
    }

    /** Turns until the tile at [index] is well in view. */
    fun reveal(index: Int) {
        val angle = geometry.angle(index, rotation)
        if (!geometry.canTurn || geometry.visibility(angle) == 1f) return
        stop()
        val target = geometry.nearestStop(rotation - angle)
        spin = scope.launch { AnimationState(initialValue = rotation).animateTo(target, Settle) { rotation = value } }
    }

    private companion object {
        val Friction = exponentialDecay<Float>(frictionMultiplier = 0.65f, absVelocityThreshold = 6f)
        val Settle = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
        const val MAX_VELOCITY = 1600f
    }
}

/**
 * Turns [dial] by dragging around [center]. A touch while it spins only stops it. With [aim], a swipe outward opens the
 * app it points at.
 */
internal fun Modifier.turnsDial(
    dial: ArcDial,
    center: Offset,
    edge: ScreenEdge,
    radius: Float,
    aim: ArcAim? = null,
): Modifier =
    pointerInput(dial, center, edge, radius, aim) {
        if (!dial.geometry.canTurn && aim == null) return@pointerInput
        awaitEachGesture {
            // Initial, to get the touch before the app under the finger does.
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val caught = dial.isSpinning
            if (caught) {
                dial.stop()
                down.consume()
            }
            // The app may use this same touch for a tap. Waiting for that keeps it from ending the drag.
            awaitFirstDown(requireUnconsumed = false)
            val tracker = VelocityTracker1D(isDataDifferential = false)
            val turn = { change: PointerInputChange ->
                dial.turnBy(
                    dragDegrees(change.position - center, change.positionChange(), edge, radius),
                )
                tracker.addDataPoint(change.uptimeMillis, dial.rotation)
                change.consume()
            }
            val start =
                if (caught) down else awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
            if (start == null) return@awaitEachGesture
            if (aim != null && !caught && aim.startsWith(down.position - center, start.position - down.position)) {
                try {
                    aim.follow(start.position - down.position)
                    val lifted =
                        drag(start.id) {
                            aim.follow(it.position - down.position)
                            it.consume()
                        }
                    if (lifted) aim.release()
                } finally {
                    aim.cancel()
                }
            } else if (dial.geometry.canTurn) {
                tracker.addDataPoint(start.uptimeMillis, dial.rotation)
                val lifted = drag(start.id) { turn(it) }
                dial.release(if (lifted) tracker.calculateVelocity() else 0f)
            }
        }
    }

/** How far a drag of [delta] at [position], relative to the center, turns the dial. */
internal fun dragDegrees(
    position: Offset,
    delta: Offset,
    edge: ScreenEdge,
    radius: Float,
): Float {
    val distance = position.getDistance()
    if (distance == 0f) return 0f
    val across = (position.x * delta.y - position.y * delta.x) / distance
    // Close to the center tiny moves would be huge turns, and far out the dial would feel heavy.
    val lever = distance.coerceIn(radius / 2, radius)
    return across * edge.turn / lever * ArcGeometry.DEGREES
}

/** A click for each app that passes, and a firmer one when the fan is back where it opened. */
@Composable
internal fun DialClicks(
    dial: ArcDial,
    enabled: Boolean,
) {
    val view = LocalView.current
    LaunchedEffect(dial, enabled) {
        if (!enabled) return@LaunchedEffect
        snapshotFlow { dial.geometry.stop(dial.rotation) }
            .drop(1)
            .collect { stop -> view.click(isStart = dial.geometry.isStart(stop)) }
    }
}

/** A click for each app a swipe comes to point at. */
@Composable
internal fun AimClicks(
    aim: ArcAim?,
    enabled: Boolean,
) {
    val view = LocalView.current
    LaunchedEffect(aim, enabled) {
        if (aim == null || !enabled) return@LaunchedEffect
        snapshotFlow { aim.target }.filterNotNull().collect { view.click(isStart = false) }
    }
}

internal fun View.click(isStart: Boolean) {
    performHapticFeedback(
        when {
            isStart -> HapticFeedbackConstants.CONTEXT_CLICK
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.SEGMENT_TICK
            else -> HapticFeedbackConstants.CLOCK_TICK
        },
    )
}
