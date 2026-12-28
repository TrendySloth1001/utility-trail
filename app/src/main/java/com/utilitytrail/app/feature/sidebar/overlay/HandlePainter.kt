package com.utilitytrail.app.feature.sidebar.overlay

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.withSave
import com.utilitytrail.app.core.model.HandleStyle
import com.utilitytrail.app.core.model.SidebarAccent
import com.utilitytrail.app.core.model.SidebarSide

/**
 * Draws every handle style, both for the real handle and for the preview in the app.
 *
 * Colors are fixed because the handle sits on top of other apps. Light marks have a dark edge so they show on anything.
 */
class HandlePainter(
    private val density: Float,
) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private var mark = Color.WHITE
    private var firstDot = ACCENT

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        side: SidebarSide,
        style: HandleStyle,
        opacity: Float,
        accent: SidebarAccent,
    ) {
        mark = accent.argb
        firstDot = if (accent == SidebarAccent.Mono) ACCENT else accent.argb
        // Everything is drawn for the right edge and mirrored for the left.
        canvas.withSave {
            if (side == SidebarSide.Left) canvas.scale(-1f, 1f, width / 2, height / 2)
            when (style) {
                HandleStyle.Line -> drawLine(canvas, width, height, opacity)
                HandleStyle.Dots -> drawDots(canvas, width - 7.dp, height, opacity, outlined = true)
                HandleStyle.Pill -> drawPill(canvas, width, height, opacity)
                HandleStyle.Tab -> drawTab(canvas, width, height, opacity)
            }
        }
    }

    /** The handle's marks alone, for the side of the open drawer. The arrow points the way it closes. */
    fun drawInDrawer(
        canvas: Canvas,
        width: Float,
        height: Float,
        side: SidebarSide,
        style: HandleStyle,
        accent: SidebarAccent,
    ) {
        mark = accent.argb
        firstDot = if (accent == SidebarAccent.Mono) ACCENT else accent.argb
        canvas.withSave {
            if (side == SidebarSide.Left) canvas.scale(-1f, 1f, width / 2, height / 2)
            // A little inward, where the swelling is widest.
            val middle = width * 0.56f
            when (style) {
                HandleStyle.Line -> {
                    color(mark, 1f)
                    val half = height * 0.24f
                    canvas.drawRoundRect(
                        middle - 1.5f.dp,
                        height / 2 - half,
                        middle + 1.5f.dp,
                        height / 2 + half,
                        1.5f.dp,
                        1.5f.dp,
                        paint,
                    )
                }

                HandleStyle.Dots, HandleStyle.Pill -> {
                    // Closer together than at the edge, to stay inside the swelling.
                    canvas.translate(0f, height * 0.15f)
                    drawDots(canvas, middle, height * 0.7f, opacity = 1f, outlined = false)
                }

                HandleStyle.Tab -> {
                    drawChevron(canvas, middle, height / 2, tip = 2.5f.dp)
                }
            }
        }
    }

    /** The round button the handle turns into away from the edges. */
    fun drawFloating(
        canvas: Canvas,
        size: Float,
        opacity: Float,
        accent: SidebarAccent,
        scale: Float,
    ) {
        val middle = size / 2
        val radius = middle * FLOATING_FILL * scale
        color(Color.BLACK, opacity)
        canvas.drawCircle(middle, middle, radius, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f.dp
        color(accent.argb, opacity * EDGE_OPACITY)
        canvas.drawCircle(middle, middle, radius - 0.75f.dp, paint)
        paint.style = Paint.Style.FILL
        // Four dots in a square, like the apps it opens.
        val gap = radius * 0.27f
        repeat(4) { index ->
            val x = middle + if (index % 2 == 0) -gap else gap
            val y = middle + if (index < 2) -gap else gap
            color(if (index == 0 && accent == SidebarAccent.Mono) ACCENT else accent.argb, opacity)
            canvas.drawCircle(x, y, radius * 0.13f, paint)
        }
    }

    private fun drawLine(
        canvas: Canvas,
        width: Float,
        height: Float,
        opacity: Float,
    ) {
        val right = width - 4.dp
        val inset = height * 0.1f
        color(Color.BLACK, opacity * EDGE_OPACITY)
        canvas.drawRoundRect(right - 5.dp, inset - 1.dp, right + 1.dp, height - inset + 1.dp, 3.dp, 3.dp, paint)
        color(mark, opacity)
        canvas.drawRoundRect(right - 4.dp, inset, right, height - inset, 2.dp, 2.dp, paint)
    }

    private fun drawDots(
        canvas: Canvas,
        x: Float,
        height: Float,
        opacity: Float,
        outlined: Boolean,
    ) {
        val gap = height / (DOTS + 1)
        repeat(DOTS) { index ->
            val y = gap * (index + 1)
            if (outlined) {
                color(Color.BLACK, opacity * EDGE_OPACITY)
                canvas.drawCircle(x, y, 3.5f.dp, paint)
            }
            color(if (index == 0) firstDot else mark, opacity)
            canvas.drawCircle(x, y, 2.5f.dp, paint)
        }
    }

    private fun drawPill(
        canvas: Canvas,
        width: Float,
        height: Float,
        opacity: Float,
    ) {
        val right = width - 3.dp
        color(Color.BLACK, opacity)
        canvas.drawRoundRect(right - 12.dp, 0f, right, height, 6.dp, 6.dp, paint)
        drawDots(canvas, right - 6.dp, height, opacity = 1f, outlined = false)
    }

    private fun drawTab(
        canvas: Canvas,
        width: Float,
        height: Float,
        opacity: Float,
    ) {
        color(Color.BLACK, opacity)
        canvas.drawRoundRect(width - 18.dp, height * 0.1f, width + 18.dp, height * 0.9f, 14.dp, 14.dp, paint)
        drawChevron(canvas, width - 9.5f.dp, height / 2, tip = -2.5f.dp)
    }

    /** Points left or right, depending on the sign of [tip]. */
    private fun drawChevron(
        canvas: Canvas,
        x: Float,
        y: Float,
        tip: Float,
    ) {
        color(mark, 1f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.dp
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        path.rewind()
        path.moveTo(x - tip, y - 5.dp)
        path.lineTo(x + tip, y)
        path.lineTo(x - tip, y + 5.dp)
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.FILL
    }

    private fun color(
        color: Int,
        opacity: Float,
    ) {
        paint.color = color
        paint.alpha = (opacity * 255).toInt()
    }

    private val Int.dp get() = this * density
    private val Float.dp get() = this * density

    private companion object {
        const val DOTS = 4
        const val EDGE_OPACITY = 0.45f

        /** Leaves room for the button to grow while it is dragged. */
        const val FLOATING_FILL = 0.8f
        val ACCENT = Color.rgb(0xFF, 0x4A, 0x50)
    }
}
