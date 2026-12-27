package com.utilitytrail.app.feature.onboarding

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.utilitytrail.app.core.designsystem.theme.Palette
import kotlin.math.abs

/** The color a page stands on, and what goes with it. */
internal enum class Ground(
    val color: Color,
    val ink: Color,
    val ribbon: Color,
) {
    Black(Palette.Gray950, Palette.White, Palette.Red),
    Paper(Palette.Gray200, Palette.Gray950, Palette.Red),
    Red(Palette.Red, Palette.White, Palette.Gray100),
}

/**
 * One wide picture behind all pages that moves with them, so the ribbon runs on from page to page.
 *
 * [position] is the current page, with a fraction while swiping.
 */
@Composable
internal fun OnboardingBackdrop(
    grounds: List<Ground>,
    position: () -> Float,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier =
            modifier.drawWithCache {
                val areas = grounds.indices.map { pageArea(it, grounds.lastIndex, size) }
                val ribbon = smoothPath(RibbonPoints.map { ribbonPoint(it, size) })
                val stroke = Stroke(width = minOf(size.width, size.height) * RIBBON_WIDTH, cap = StrokeCap.Round)
                onDrawBehind {
                    drawRect(grounds.first().color)
                    translate(left = -position() * size.width) {
                        grounds.forEachIndexed { index, ground ->
                            if (abs(index - position()) >= 2) return@forEachIndexed
                            clipPath(areas[index]) {
                                drawPath(areas[index], ground.color)
                                drawPath(ribbon, ground.ribbon, style = stroke)
                            }
                        }
                    }
                }
            },
    )
}

/** A page's color, with an edge that swells into its neighbors below the headline. */
private fun pageArea(
    index: Int,
    last: Int,
    size: Size,
): Path {
    val width = size.width
    val height = size.height

    // Down along the edge at the left of page [at], or back up.
    fun Path.edge(
        at: Int,
        down: Boolean,
    ) {
        val x = at * width
        // The swell changes direction from edge to edge.
        val swell = minOf(width, height * 0.6f) * EDGE_SWELL * if (at % 2 == 0) 1 else -1
        val points =
            listOf(
                Offset(x, height * 0.3f),
                Offset(x, height * 0.42f),
                Offset(x - swell, height * 0.46f),
                Offset(x - swell, height * 0.58f),
                Offset(x - swell, height * 0.74f),
                Offset(x, height * 0.76f),
                Offset(x, height * 0.88f),
            ).let { if (down) it else it.reversed() }
        lineTo(points[0].x, points[0].y)
        cubicTo(points[1].x, points[1].y, points[2].x, points[2].y, points[3].x, points[3].y)
        cubicTo(points[4].x, points[4].y, points[5].x, points[5].y, points[6].x, points[6].y)
    }

    return Path().apply {
        moveTo(index * width, 0f)
        if (index > 0) edge(index, down = true)
        lineTo(index * width, height)
        val right = (index + 1) * width
        lineTo(right, height)
        if (index != last) edge(index + 1, down = false)
        lineTo(right, 0f)
        close()
    }
}

/** In landscape the headline sits beside the phone, so the ribbon stays below it. */
private fun ribbonPoint(
    point: Offset,
    size: Size,
): Offset {
    val down = if (size.width > size.height) 0.62f + (point.y - 0.36f) * 0.5f else point.y
    return Offset(point.x * size.width, down * size.height)
}

/** A curve through all [points] (Catmull-Rom). */
private fun smoothPath(points: List<Offset>) =
    Path().apply {
        moveTo(points[0].x, points[0].y)
        for (i in 0 until points.lastIndex) {
            val before = points[maxOf(i - 1, 0)]
            val from = points[i]
            val to = points[i + 1]
            val after = points[minOf(i + 2, points.lastIndex)]
            val control1 = from + (to - before) / 6f
            val control2 = to - (after - from) / 6f
            cubicTo(control1.x, control1.y, control2.x, control2.y, to.x, to.y)
        }
    }

/** What each character between two pages wears. */
internal enum class Outfit { Antenna, Headphones, Flushed, Shades }

/** Characters that sit on the edge between two pages. Their faces turn to the page being shown. */
@Composable
internal fun OnboardingCharacters(
    position: () -> Float,
    modifier: Modifier = Modifier,
) {
    val blink by rememberInfiniteTransition(label = "blink").animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                animation =
                    keyframes {
                        durationMillis = BLINK_EVERY_MILLIS
                        1f at BLINK_EVERY_MILLIS - 200
                        0.1f at BLINK_EVERY_MILLIS - 100
                        1f at BLINK_EVERY_MILLIS
                    },
                repeatMode = RepeatMode.Restart,
            ),
        label = "blink",
    )
    Spacer(
        modifier =
            modifier.drawBehind {
                val shown = position()
                // On a short screen they would cover the cards.
                val lower = if (size.height < size.width * 1.9f) 0.1f else 0f
                val radius = minOf(size.width * 0.17f, size.height * 0.12f)
                Outfit.entries.forEachIndexed { index, outfit ->
                    val edge = index + 1
                    if (abs(edge - 0.5f - shown) > 1.2f) return@forEachIndexed
                    val center = Offset((edge - shown) * size.width, size.height * (CharacterHeights[index] + lower))
                    // -1 while the page to the left is shown, 1 for the one to the right.
                    val turn = ((shown - (edge - 1)) * 2 - 1).coerceIn(-1f, 1f)
                    drawPeek(center, radius, turn, blink, outfit)
                }
            },
    )
}

/** The character from the app icon. [turn] moves the face from the left (-1) to the right (1). */
internal fun DrawScope.drawPeek(
    center: Offset,
    radius: Float,
    turn: Float,
    blink: Float,
    outfit: Outfit?,
) {
    val line = radius * 0.07f
    val ink = Palette.Gray950
    val outline = Stroke(width = line, cap = StrokeCap.Round)

    if (outfit == Outfit.Antenna) {
        val top = center + Offset(radius * 0.25f * turn, -radius * 1.45f)
        // A light rim keeps the line visible on black.
        drawLine(Palette.White, center + Offset(0f, -radius), top, line * 3, StrokeCap.Round)
        drawLine(ink, center + Offset(0f, -radius), top, line, StrokeCap.Round)
        drawCircle(Palette.White, radius * 0.24f, top)
        drawCircle(Palette.Red, radius * 0.17f, top)
    }
    drawCircle(Palette.White, radius, center)
    drawCircle(ink, radius - line / 2, center, style = outline)

    rotate(degrees = turn * 12f, pivot = center) {
        val face = center + Offset(radius * 0.48f * turn, -radius * 0.12f)
        val gap = radius * 0.21f
        if (outfit == Outfit.Shades) {
            val lens = Size(radius * 0.4f, radius * 0.3f)
            drawLine(
                ink,
                face - Offset(gap, radius * 0.08f),
                face + Offset(gap, -radius * 0.08f),
                line,
                StrokeCap.Round,
            )
            for (side in listOf(-1f, 1f)) {
                val corner = face + Offset(side * gap - lens.width / 2, -lens.height / 2)
                drawRoundRect(ink, corner, lens, CornerRadius(radius * 0.13f))
                drawLine(
                    Palette.White,
                    corner + Offset(lens.width * 0.28f, lens.height * 0.62f),
                    corner + Offset(lens.width * 0.5f, lens.height * 0.3f),
                    line * 0.8f,
                    StrokeCap.Round,
                )
            }
        } else {
            for (side in listOf(-1f, 1f)) {
                val eye = Size(radius * 0.2f, radius * 0.34f * blink)
                drawOval(ink, face + Offset(side * gap - eye.width / 2, -eye.height / 2), eye)
            }
        }
        // A small smile.
        drawArc(
            color = ink,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = face + Offset(-radius * 0.13f, radius * 0.16f),
            size = Size(radius * 0.26f, radius * 0.2f),
            style = outline,
        )
        when (outfit) {
            Outfit.Headphones -> drawHeadphones(center, radius, line)
            Outfit.Flushed -> drawCheeks(face, radius)
            else -> Unit
        }
    }
}

private fun DrawScope.drawHeadphones(
    center: Offset,
    radius: Float,
    line: Float,
) {
    val band = radius * 1.12f
    for ((color, width) in listOf(Palette.White to line * 4.5f, Palette.Gray950 to line * 2.2f)) {
        drawArc(
            color = color,
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = center - Offset(band, band),
            size = Size(band * 2, band * 2),
            style = Stroke(width),
        )
    }
    val cup = Size(radius * 0.34f, radius * 0.62f)
    for (side in listOf(-1f, 1f)) {
        val corner = center + Offset(side * band - cup.width / 2, -radius * 0.32f)
        drawRoundRect(Palette.Gray950, corner, cup, CornerRadius(radius * 0.15f))
        drawRoundRect(Palette.White, corner, cup, CornerRadius(radius * 0.15f), style = Stroke(line))
        drawCircle(Palette.Red, radius * 0.07f, corner + Offset(cup.width / 2, cup.height / 2))
    }
}

private fun DrawScope.drawCheeks(
    face: Offset,
    radius: Float,
) {
    for (side in listOf(-1f, 1f)) {
        drawCircle(Palette.Red, radius * 0.08f, face + Offset(side * radius * 0.36f, radius * 0.2f), alpha = 0.7f)
    }
}

/** In pages across and screen heights down. */
private val RibbonPoints =
    listOf(
        Offset(-0.3f, 0.46f),
        Offset(0.1f, 0.6f),
        Offset(0.5f, 0.78f),
        Offset(0.92f, 0.64f),
        Offset(1.12f, 0.4f),
        Offset(1.5f, 0.36f),
        Offset(1.86f, 0.56f),
        Offset(2.2f, 0.74f),
        Offset(2.7f, 0.62f),
        Offset(2.98f, 0.4f),
        Offset(3.3f, 0.36f),
        Offset(3.7f, 0.6f),
        Offset(4.05f, 0.74f),
        Offset(4.5f, 0.6f),
        Offset(4.86f, 0.42f),
        Offset(5.3f, 0.4f),
    )
private val CharacterHeights = listOf(0.72f, 0.74f, 0.7f, 0.73f)
private const val RIBBON_WIDTH = 0.13f
private const val EDGE_SWELL = 0.11f
private const val BLINK_EVERY_MILLIS = 3_600
