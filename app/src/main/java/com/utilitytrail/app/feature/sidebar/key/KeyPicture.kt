package com.utilitytrail.app.feature.sidebar.key

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.Tile
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.model.KeyGesture
import com.utilitytrail.app.core.model.SidebarSide

/** The user's phone with its button marked, and the press that was heard last. */
@Composable
internal fun KeyPicture(
    place: KeyPlace,
    isListening: Boolean,
    onlyInGames: Boolean,
    heard: HeardGesture?,
) {
    // A ring leaves the button with every press.
    val ring = remember { Animatable(1f) }
    LaunchedEffect(heard) {
        if (heard == null) return@LaunchedEffect
        ring.snapTo(0f)
        ring.animateTo(1f, tween(RING_MILLIS))
    }
    val colors = MaterialTheme.colorScheme
    Tile {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.large),
            modifier = Modifier.fillMaxWidth().padding(Spacing.large),
        ) {
            Canvas(Modifier.size(width = Sizes.keyPictureWidth, height = Sizes.keyPictureHeight)) {
                val line = Sizes.pickedRing.toPx()
                val inset = Spacing.small.toPx()
                val body = Size(size.width - inset * 2, size.height - line)
                val corner = CornerRadius(Spacing.medium.toPx())
                drawRoundRect(colors.surfaceContainerHighest, Offset(inset, line / 2), body, corner)
                drawRoundRect(colors.outline, Offset(inset, line / 2), body, corner, style = Stroke(line))
                val x = if (place.side == SidebarSide.Left) inset else size.width - inset
                val y = line / 2 + body.height * place.height
                val half = body.height * KEY_LENGTH / 2
                if (ring.value < 1f) {
                    drawCircle(
                        color = colors.tertiary,
                        radius = half + Spacing.large.toPx() * ring.value,
                        center = Offset(x, y),
                        alpha = 1 - ring.value,
                        style = Stroke(line),
                    )
                }
                drawLine(
                    color = if (isListening) colors.tertiary else colors.onSurfaceVariant,
                    start = Offset(x, y - half),
                    end = Offset(x, y + half),
                    strokeWidth = line * 2.5f,
                    cap = StrokeCap.Round,
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(
                    text = place.phone,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text =
                        stringResource(
                            when {
                                !isListening -> R.string.key_not_listening
                                heard == null && onlyInGames -> R.string.key_try_in_game
                                heard == null -> R.string.key_try
                                else -> heard.gesture.label
                            },
                        ),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text =
                        stringResource(
                            when {
                                !isListening -> R.string.key_not_listening_body
                                heard == null && onlyInGames -> R.string.key_try_in_game_body
                                heard == null -> R.string.key_try_body
                                else -> R.string.key_heard_body
                            },
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** A dot for each press, or a bar for holding. */
@Composable
internal fun GestureMark(
    gesture: KeyGesture,
    isUsed: Boolean,
) {
    val color = if (isUsed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
    Canvas(Modifier.size(Sizes.icon)) {
        val dot = size.width / 8
        val middle = size.height / 2
        if (gesture == KeyGesture.Hold) {
            drawLine(
                color,
                Offset(dot, middle),
                Offset(size.width - dot, middle),
                strokeWidth = dot * 2,
                cap = StrokeCap.Round,
            )
            return@Canvas
        }
        val count = gesture.ordinal + 1
        repeat(count) { index ->
            drawCircle(color, dot, Offset(size.width / 2 + (index - (count - 1) / 2f) * dot * 3, middle))
        }
    }
}

private const val RING_MILLIS = 500
private const val KEY_LENGTH = 0.09f
