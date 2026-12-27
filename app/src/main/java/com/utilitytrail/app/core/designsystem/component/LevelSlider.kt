package com.utilitytrail.app.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing

/**
 * A thick slider with its icon inside, easy to hit in the middle of a game. Tap or drag anywhere on it.
 *
 * [value] runs from 0 to 1. [active] dims the level while something else, such as auto brightness, decides it.
 */
@Composable
fun LevelSlider(
    @DrawableRes icon: Int,
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    val change by rememberUpdatedState(onValueChange)
    val colors = MaterialTheme.colorScheme
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val level = colors.primary.copy(alpha = if (active) 1f else INACTIVE_OPACITY)
    val shown = value.coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            modifier
                .height(Sizes.control)
                .clip(MaterialTheme.shapes.small)
                .background(colors.onSurface.copy(alpha = CONTROL_OPACITY))
                .drawBehind {
                    val width = size.width * shown
                    drawRect(
                        color = level,
                        topLeft = Offset(if (rightToLeft) size.width - width else 0f, 0f),
                        size = Size(width, size.height),
                    )
                }.semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
                    setProgress {
                        change(it.coerceIn(0f, 1f))
                        true
                    }
                }.pointerInput(rightToLeft) {
                    fun levelAt(x: Float) = (x / size.width).coerceIn(0f, 1f).let { if (rightToLeft) 1 - it else it }
                    detectTapGestures { change(levelAt(it.x)) }
                }.pointerInput(rightToLeft) {
                    fun levelAt(x: Float) = (x / size.width).coerceIn(0f, 1f).let { if (rightToLeft) 1 - it else it }
                    detectHorizontalDragGestures { pointer, _ ->
                        pointer.consume()
                        change(levelAt(pointer.position.x))
                    }
                },
    ) {
        LevelIcon(icon = icon, tint = colors.onSurface)
        if (active) {
            // The same icon in the opposite color, only where the level covers it.
            LevelIcon(
                icon = icon,
                tint = colors.onPrimary,
                modifier =
                    Modifier.matchParentSize().drawWithContent {
                        val width = size.width * shown
                        val left = if (rightToLeft) size.width - width else 0f
                        clipRect(left = left, right = left + width) { this@drawWithContent.drawContent() }
                    },
            )
        }
    }
}

@Composable
private fun LevelIcon(
    @DrawableRes icon: Int,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Box(contentAlignment = Alignment.CenterStart, modifier = modifier.padding(horizontal = Spacing.compact)) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(Sizes.icon),
        )
    }
}

/** Background of controls that are off. It follows the panel's transparency. */
internal const val CONTROL_OPACITY = 0.1f
private const val INACTIVE_OPACITY = 0.25f
