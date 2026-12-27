package com.utilitytrail.app.feature.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.abs
import kotlin.math.sin

/** A stand-in for a game: a car on an open road at sunset. */
@Composable
internal fun GameScene(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val horizon = size.height * 0.5f
        drawRect(Brush.verticalGradient(SkyColors, endY = horizon))
        drawCircle(SunColor, size.width * 0.17f, Offset(size.width * 0.5f, horizon - size.width * 0.12f))
        drawHills(FarHills, horizon, size.height * 0.1f, bends = 6f, shift = 0.4f)
        drawHills(NearHills, horizon + size.height * 0.01f, size.height * 0.05f, bends = 9f, shift = 1.9f)
        drawRect(GroundColor, Offset(0f, horizon), Size(size.width, size.height - horizon))
        drawRoad(horizon)
        drawCar(Offset(size.width * 0.5f, size.height * 0.74f), size.width * 0.024f)
    }
}

private fun DrawScope.drawHills(
    color: Color,
    base: Float,
    height: Float,
    bends: Float,
    shift: Float,
) {
    val steps = 60
    val path =
        Path().apply {
            moveTo(0f, size.height)
            for (step in 0..steps) {
                val across = step / steps.toFloat()
                val rise = abs(sin(across * bends + shift)) + 0.35f * abs(sin(across * bends * 2.7f + shift))
                lineTo(across * size.width, base - height * rise)
            }
            lineTo(size.width, size.height)
            close()
        }
    drawPath(path, color)
}

private fun DrawScope.drawRoad(horizon: Float) {
    val middle = size.width / 2
    val length = size.height - horizon
    val road =
        Path().apply {
            moveTo(middle - size.width * 0.02f, horizon)
            lineTo(middle + size.width * 0.02f, horizon)
            lineTo(size.width * 1.15f, size.height)
            lineTo(-size.width * 0.15f, size.height)
            close()
        }
    drawPath(road, Brush.verticalGradient(RoadColors, startY = horizon, endY = size.height))
    repeat(LANE_MARKS) { mark ->
        // Farther marks are shorter and closer together.
        val near = mark / LANE_MARKS.toFloat()
        val top = near * near
        val bottom = (near + 0.07f) * (near + 0.07f)
        val width = size.width * (0.004f + 0.02f * top)
        drawRect(LaneColor, Offset(middle - width / 2, horizon + length * top), Size(width, length * (bottom - top)))
    }
}

private fun DrawScope.drawCar(
    center: Offset,
    unit: Float,
) {
    fun box(
        color: Color,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        corner: Float,
    ) = drawRoundRect(
        color,
        center + Offset(left * unit, top * unit),
        Size(width * unit, height * unit),
        CornerRadius(corner * unit),
    )

    drawOval(Color.Black.copy(alpha = 0.5f), center + Offset(-11 * unit, 5 * unit), Size(22 * unit, 4 * unit))
    val roof =
        Path().apply {
            moveTo(center.x - 6 * unit, center.y - 6 * unit)
            lineTo(center.x + 6 * unit, center.y - 6 * unit)
            lineTo(center.x + 8.4f * unit, center.y)
            lineTo(center.x - 8.4f * unit, center.y)
            close()
        }
    drawPath(roof, CarDark)
    box(CarRed, -10f, -0.6f, 20f, 6.4f, 2.4f)
    for (left in listOf(-9f, 5f)) box(CarDark, left, 4.4f, 4f, 3.4f, 1f)
    for (left in listOf(-8.4f, 4.8f)) box(CarLight, left, 1.1f, 3.6f, 1.5f, 1f)
    box(CarDark, -10.4f, -2.6f, 20.8f, 1.2f, 1f)
}

private val SkyColors = listOf(Color(0xFF1B2A4A), Color(0xFF6A4C7D), Color(0xFFF08A5D), Color(0xFFFFD08A))
private val RoadColors = listOf(Color(0xFF4A4A58), Color(0xFF2C2D37))
private val SunColor = Color(0xFFFFE8B8)
private val FarHills = Color(0xFF54456F)
private val NearHills = Color(0xFF33304F)
private val GroundColor = Color(0xFF1E2430)
private val LaneColor = Color(0xFFFFD27A)
private val CarRed = Color(0xFFD71921)
private val CarDark = Color(0xFF15171F)
private val CarLight = Color(0xFFFFC9A8)
private const val LANE_MARKS = 8
