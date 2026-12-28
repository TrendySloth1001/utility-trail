package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * A panel that comes out of the screen edge. Its inner side swells out to hold the handle, so both read as one piece.
 * [gripCenter] is the middle of the handle, given the panel's height, both in pixels.
 */
internal data class DrawerShape(
    private val onLeft: Boolean,
    private val corner: Dp,
    private val gripHeight: Dp,
    private val gripCenter: Density.(height: Float) -> Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline =
        with(density) {
            val inner = GripWidth.toPx()
            // Past the screen edge, so no corner or border shows there.
            val outer = size.width + EdgeOverlap.toPx()
            val radius = min(corner.toPx(), size.height / 2)
            val half = min(gripHeight.toPx() / 2, size.height / 2 - radius)
            val middle =
                gripCenter(
                    size.height,
                ).coerceIn(radius + half, max(radius + half, size.height - radius - half))
            val path =
                Path().apply {
                    moveTo(outer, 0f)
                    lineTo(inner + radius, 0f)
                    arcTo(Rect(inner, 0f, inner + radius * 2, radius * 2), -90f, -90f, forceMoveTo = false)
                    lineTo(inner, middle - half)
                    val curve = half * CURVE
                    cubicTo(inner, middle - half + curve, 0f, middle - curve, 0f, middle)
                    cubicTo(0f, middle + curve, inner, middle + half - curve, inner, middle + half)
                    lineTo(inner, size.height - radius)
                    arcTo(
                        Rect(inner, size.height - radius * 2, inner + radius * 2, size.height),
                        180f,
                        -90f,
                        forceMoveTo = false,
                    )
                    lineTo(outer, size.height)
                    close()
                }
            if (onLeft) {
                path.transform(
                    Matrix().apply {
                        translate(x = size.width)
                        scale(x = -1f)
                    },
                )
            }
            Outline.Generic(path)
        }

    companion object {
        /** How far the grip stands out from the panel. */
        val GripWidth = 20.dp
        private val EdgeOverlap = 4.dp
        private const val CURVE = 0.5f
    }
}
