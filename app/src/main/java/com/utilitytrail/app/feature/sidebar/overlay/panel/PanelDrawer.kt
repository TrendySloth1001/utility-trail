package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.model.PanelTheme
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import com.utilitytrail.app.feature.sidebar.key.KeyAnchor
import com.utilitytrail.app.feature.sidebar.overlay.EdgeHandleView
import com.utilitytrail.app.feature.sidebar.overlay.HandleGeometry
import com.utilitytrail.app.feature.sidebar.overlay.HandlePainter
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Holds the panel where the handle is. At an edge it is a drawer: it slides out with the handle set into its side, and
 * can be pushed back in. Away from the edges it grows out of the round button.
 */
@Composable
internal fun PanelDrawer(
    transition: Transition<Boolean>,
    settings: SidebarSettings,
    onClose: () -> Unit,
    /** The key it opens from, or null for the handle. */
    anchor: KeyAnchor?,
    /** From 0 to 1 while the arc turns into this panel. */
    expansion: () -> Float,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val opened by transition.animateFloat(transitionSpec = { Glide }, label = "drawer") { if (it) 1f else 0f }
    // How far a finger has pushed the drawer back in, in pixels.
    val pushed = remember { Animatable(0f) }
    val onLeft = settings.side == SidebarSide.Left
    val docked = settings.floatingAt == null
    // Turned sideways, the key is at the top or bottom, and the panel opens right at it instead of beside it.
    val centered = anchor?.edge?.isSide == false
    val outward = if (onLeft) -1 else 1

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val screen = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val geometry = HandleGeometry(screen, density.density)
        val handle = geometry.center(settings)
        val button = geometry.size(settings).width
        val margin = with(density) { Spacing.medium.toPx() }
        val placement =
            remember(screen, handle, button, margin, onLeft, docked, centered) {
                PanelPlacement(screen, handle, button, margin, onLeft, docked, centered)
            }
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(Color.Black, alpha = settings.dim * (opened * expansion()).coerceIn(0f, 1f)) }
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(R.string.sidebar_close),
                    onClick = onClose,
                ),
        )
        val handleHeight = EdgeHandleView.HEIGHT.dp * settings.handleSize.scale
        val corner = Spacing.large
        val shape =
            remember(placement, handleHeight) {
                if (docked) {
                    DrawerShape(onLeft, corner, handleHeight + GripEase) { handle.y - placement.top(it) }
                } else {
                    null
                }
            }
        Surface(
            modifier =
                Modifier
                    .layout { measurable, constraints ->
                        val panel =
                            measurable.measure(
                                constraints.copy(
                                    minWidth = 0,
                                    minHeight = 0,
                                    maxHeight = (constraints.maxHeight - margin * 2).roundToInt().coerceAtLeast(0),
                                ),
                            )
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            val left = placement.left(panel.width.toFloat())
                            panel.place(
                                IntOffset(left.roundToInt(), placement.top(panel.height.toFloat()).roundToInt()),
                            )
                        }
                    }.graphicsLayer {
                        val out = opened * expansion()
                        if (docked) {
                            translationX = outward * lerp(size.width, pushed.value, out)
                        } else {
                            alpha = out.coerceIn(0f, 1f)
                            scaleX = SMALLEST_PANEL + (1 - SMALLEST_PANEL) * out
                            scaleY = scaleX
                            transformOrigin =
                                TransformOrigin(
                                    (handle.x - placement.left(size.width)) / size.width,
                                    (handle.y - placement.top(size.height)) / size.height,
                                )
                        }
                    }.draggable(
                        state =
                            rememberDraggableState { delta ->
                                scope.launch { pushed.snapTo(max(0f, pushed.value + delta * outward)) }
                            },
                        orientation = Orientation.Horizontal,
                        enabled = docked,
                        onDragStopped = { velocity ->
                            val speed = velocity * outward
                            val far = with(density) { PushToClose.toPx() }
                            val fast = with(density) { FlingToClose.toPx() }
                            if (speed > fast || (pushed.value > far && speed > -fast)) {
                                onClose()
                            } else {
                                pushed.animateTo(0f, Glide, initialVelocity = speed)
                            }
                        },
                    ),
            shape = shape ?: MaterialTheme.shapes.large,
            color = panelColor(settings).copy(alpha = settings.panelOpacity),
            // Keeps the edge visible over dark scenes.
            border = BorderStroke(Sizes.divider, MaterialTheme.colorScheme.onSurface.copy(alpha = EDGE_OPACITY)),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Box(contentAlignment = AbsoluteAlignment.TopLeft) {
                val grip = if (docked) DrawerShape.GripWidth else 0.dp
                Box(
                    Modifier
                        .absolutePadding(left = if (onLeft) 0.dp else grip, right = if (onLeft) grip else 0.dp)
                        .then(if (docked) Modifier.keepClearOfCamera(onLeft) else Modifier),
                ) { content() }
                if (docked) Grip(settings, placement, handleHeight, onClose, Modifier.matchParentSize())
            }
        }
    }
}

/** The handle in the side of the drawer, level with where it sits at the screen edge. */
@Composable
private fun Grip(
    settings: SidebarSettings,
    placement: PanelPlacement,
    height: Dp,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    val onLeft = settings.side == SidebarSide.Left
    val label = stringResource(R.string.sidebar_close)
    BoxWithConstraints(modifier = modifier, contentAlignment = AbsoluteAlignment.TopLeft) {
        val panel = constraints.maxHeight.toFloat()
        val inset = with(LocalDensity.current) { (Spacing.large + GripEase / 2).toPx() }
        Box(
            contentAlignment = if (onLeft) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight,
            modifier =
                Modifier
                    .absoluteOffset {
                        val width = DrawerShape.GripWidth.toPx()
                        val top = placement.handleY - placement.top(panel) - height.toPx() / 2
                        val lowest = max(inset, panel - inset - height.toPx())
                        IntOffset(
                            x = if (onLeft) (constraints.maxWidth - width).roundToInt() else 0,
                            y = top.coerceIn(inset, lowest).roundToInt(),
                        )
                    }.width(DrawerShape.GripWidth)
                    .height(height)
                    .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClose)
                    .semantics { contentDescription = label },
        ) {
            GripMark(settings = settings, height = height)
        }
    }
}

@Composable
internal fun GripMark(
    settings: SidebarSettings,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val painter = remember(density) { HandlePainter(density) }
    // White marks would vanish on a light panel.
    val dark = settings.panelTheme != PanelTheme.Light
    Canvas(
        modifier
            .width(DrawerShape.GripWidth)
            .height(height)
            .graphicsLayer { colorFilter = if (dark) null else ColorFilter.tint(Color.Black, BlendMode.SrcIn) },
    ) {
        drawIntoCanvas {
            painter.drawInDrawer(
                canvas = it.nativeCanvas,
                width = size.width,
                height = size.height,
                side = settings.side,
                style = settings.handleStyle,
                accent = settings.accent,
            )
        }
    }
}

/** Where the panel goes, in pixels: level with the handle, as far as the screen allows. */
internal class PanelPlacement(
    private val screen: Size,
    private val handle: Offset,
    private val button: Float,
    private val margin: Float,
    private val onLeft: Boolean,
    private val docked: Boolean,
    private val centered: Boolean = false,
) {
    val handleY: Float get() = handle.y

    fun top(height: Float): Float =
        (handle.y - height / 2).coerceIn(margin, max(margin, screen.height - margin - height))

    fun left(width: Float): Float {
        val end = screen.width - width
        if (docked) return if (onLeft) 0f else end
        val left =
            when {
                centered -> handle.x - width / 2

                // Beside the button, toward the side with more room.
                onLeft -> handle.x + button / 2

                else -> handle.x - button / 2 - width
            }
        return left.coerceIn(margin, max(margin, end - margin))
    }
}

/** In landscape the camera can be on the side the drawer comes out of. */
@Composable
private fun Modifier.keepClearOfCamera(onLeft: Boolean): Modifier =
    windowInsetsPadding(
        WindowInsets.displayCutout.only(if (onLeft) WindowInsetsSides.Left else WindowInsetsSides.Right),
    )

/** Quick, and settles without a bounce, which would open a gap at the screen edge. */
private val Glide =
    spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f, visibilityThreshold = 0.001f)

/** How much longer than the handle the swelling around it is. */
private val GripEase = 40.dp
private val PushToClose = 72.dp
private val FlingToClose = 500.dp
private const val SMALLEST_PANEL = 0.4f
private const val EDGE_OPACITY = 0.1f
