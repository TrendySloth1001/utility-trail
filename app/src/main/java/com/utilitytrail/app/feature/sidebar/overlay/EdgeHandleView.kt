package com.utilitytrail.app.feature.sidebar.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.utilitytrail.app.R
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import kotlin.math.abs

/**
 * The handle. Tap it or swipe it inward to open the panel; hold it to drag it elsewhere.
 *
 * A plain view rather than Compose, because it stays on screen for the whole game. It works in raw screen coordinates
 * because its window moves with the finger.
 */
@SuppressLint("ViewConstructor") // Only created in code.
class EdgeHandleView(
    context: Context,
    private val onOpen: () -> Unit,
    private val onDragStart: (rawX: Float, rawY: Float) -> Unit,
    private val onDrag: (rawX: Float, rawY: Float) -> Unit,
    private val onDragEnd: () -> Unit,
) : View(context) {
    var settings = SidebarSettings()
        set(value) {
            field = value
            invalidate()
        }

    /** Whether to draw the round button instead of the strip at the edge. */
    var floating = false
        set(value) {
            if (field == value) return
            field = value
            animate(from = 0f, to = 1f) { reveal = it }
        }

    /** Fades and grows a new shape in, so switching between the two doesn't jump. */
    private var reveal = 1f

    /** While the panel is open it shows the handle in its own side. */
    var handedOver = false
        set(value) {
            if (field == value) return
            field = value
            animate(from = presence, to = if (value) 0f else 1f) { presence = it }
        }
    private var presence = 1f

    /** Grows the button a little while it is held. */
    private var lift = 0f

    private val painter = HandlePainter(resources.displayMetrics.density)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val touchArea = Rect()
    private val touchAreas = listOf(touchArea)
    private var gesture = Gesture.None
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f

    private val startDragging =
        Runnable {
            gesture = Gesture.Dragging
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            animate(from = 0f, to = 1f) { lift = it }
            onDragStart(lastX, lastY)
        }

    init {
        contentDescription = context.getString(R.string.sidebar_handle)
    }

    override fun onSizeChanged(
        width: Int,
        height: Int,
        oldWidth: Int,
        oldHeight: Int,
    ) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        // Keeps the system's back gesture from taking the swipe.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            touchArea.set(0, 0, width, height)
            systemGestureExclusionRects = touchAreas
        }
    }

    override fun onDraw(canvas: Canvas) {
        val opacity = (if (gesture == Gesture.Dragging) 1f else settings.handleOpacity) * reveal * presence
        if (floating) {
            painter.drawFloating(
                canvas = canvas,
                size = width.toFloat(),
                opacity = opacity,
                accent = settings.accent,
                scale = SMALLEST + (1 - SMALLEST) * reveal + LIFT * lift,
            )
        } else {
            painter.draw(
                canvas = canvas,
                width = width.toFloat(),
                height = height.toFloat(),
                side = settings.side,
                style = settings.handleStyle,
                opacity = opacity,
                accent = settings.accent,
            )
        }
    }

    private fun animate(
        from: Float,
        to: Float,
        onChange: (Float) -> Unit,
    ) {
        ValueAnimator.ofFloat(from, to).apply {
            duration = ANIMATION_MILLIS
            addUpdateListener {
                onChange(it.animatedValue as Float)
                invalidate()
            }
            start()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        lastX = event.rawX
        lastY = event.rawY
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                gesture = Gesture.Pressed
                downX = event.rawX
                downY = event.rawY
                postDelayed(startDragging, ViewConfiguration.getLongPressTimeout().toLong())
            }

            MotionEvent.ACTION_MOVE -> {
                onMove(event)
            }

            MotionEvent.ACTION_UP -> {
                val finished = gesture
                reset()
                if (finished == Gesture.Pressed) performClick()
                if (finished == Gesture.Dragging) drop()
            }

            MotionEvent.ACTION_CANCEL -> {
                val wasDragging = gesture == Gesture.Dragging
                reset()
                if (wasDragging) drop()
            }
        }
        return true
    }

    private fun onMove(event: MotionEvent) {
        if (gesture == Gesture.Dragging) {
            onDrag(event.rawX, event.rawY)
            return
        }
        if (gesture != Gesture.Pressed) return
        val inward = if (settings.side == SidebarSide.Right) downX - event.rawX else event.rawX - downX
        val vertical = abs(event.rawY - downY)
        if (!floating && inward > touchSlop && inward > vertical) {
            reset()
            open()
        } else if (vertical > touchSlop || abs(inward) > touchSlop) {
            // Neither a tap nor a swipe inward.
            reset()
        }
    }

    private fun drop() {
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        animate(from = lift, to = 0f) { lift = it }
        onDragEnd()
    }

    override fun performClick(): Boolean {
        super.performClick()
        open()
        return true
    }

    private fun open() {
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        onOpen()
    }

    override fun onDetachedFromWindow() {
        reset()
        super.onDetachedFromWindow()
    }

    private fun reset() {
        removeCallbacks(startDragging)
        gesture = Gesture.None
        invalidate()
    }

    private enum class Gesture { None, Pressed, Dragging }

    companion object {
        /** Touch area in dp at medium size; what is drawn is narrower. */
        const val WIDTH = 28
        const val HEIGHT = 84

        /** Width and height of the round button. */
        const val FLOATING = 60

        private const val ANIMATION_MILLIS = 180L
        private const val SMALLEST = 0.6f
        private const val LIFT = 0.18f
    }
}
