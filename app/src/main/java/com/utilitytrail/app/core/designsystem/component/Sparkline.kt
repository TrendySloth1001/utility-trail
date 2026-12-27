package com.utilitytrail.app.core.designsystem.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.utilitytrail.app.core.designsystem.theme.Sizes

/**
 * A thin history line that ends in a red dot at the newest value. Give it a size through [modifier].
 *
 * [values] run from 0 to 1. Decorative: always show the current value as text next to it.
 */
@Composable
fun Sparkline(
    values: List<Float>,
    capacity: Int,
    modifier: Modifier = Modifier,
) {
    val line = MaterialTheme.colorScheme.onSurface
    val base = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.tertiary

    Spacer(
        modifier =
            modifier.drawWithCache {
                val dot = Sizes.sparklineDot.toPx() / 2
                val points = sparklinePoints(values, capacity, size, inset = dot)
                val path =
                    Path().apply {
                        points.forEachIndexed { index, point ->
                            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                        }
                    }
                val stroke = Stroke(Sizes.sparklineStroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val floor = size.height - dot
                onDrawBehind {
                    drawLine(base, Offset(0f, floor), Offset(size.width, floor), Sizes.divider.toPx())
                    drawPath(path, line, style = stroke)
                    points.lastOrNull()?.let { drawCircle(accent, dot, it) }
                }
            },
    )
}

/** The newest value sits at the right edge, and [capacity] values fill the whole width. */
internal fun sparklinePoints(
    values: List<Float>,
    capacity: Int,
    size: Size,
    inset: Float,
): List<Offset> {
    val shown = values.takeLast(capacity)
    val step = (size.width - 2 * inset) / (capacity - 1).coerceAtLeast(1)
    val height = size.height - 2 * inset
    return shown.mapIndexed { index, value ->
        Offset(
            x = size.width - inset - (shown.lastIndex - index) * step,
            y = inset + (1 - value.coerceIn(0f, 1f)) * height,
        )
    }
}
