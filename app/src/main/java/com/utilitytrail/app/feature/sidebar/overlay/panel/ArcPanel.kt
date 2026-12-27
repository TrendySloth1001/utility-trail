package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppIcon
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.model.ArcTrack
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.SidebarAccent
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import com.utilitytrail.app.feature.sidebar.overlay.HandleGeometry
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

/** Apps fanned out around the handle, with a button in the middle that turns it into the full panel. */
@Composable
internal fun ArcPanel(
    transition: Transition<Boolean>,
    apps: List<InstalledApp>?,
    settings: SidebarSettings,
    actions: PanelActions,
    /** From 0 (fanned out) to 1 (gone, the full panel has taken over). */
    expansion: () -> Float,
    /** Off once the full panel darkens the screen, so the two don't add up. */
    dimsScreen: Boolean,
    onExpand: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scrim by transition.animateFloat(label = "scrim") { if (it) 1f else 0f }
    val hub by transition.animateFloat(transitionSpec = { fanSpec(targetState, 0) }, label = "hub") {
        if (it) 1f else 0f
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val screen = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val metrics = arcMetrics(settings, apps.orEmpty().size, density)
        val rotation = remember(metrics.geometry.maxRotation) { Animatable(metrics.geometry.maxRotation) }
        val turn = { degrees: Float ->
            (rotation.value + degrees).coerceIn(-metrics.geometry.maxRotation, metrics.geometry.maxRotation)
        }

        Box(
            contentAlignment = AbsoluteAlignment.TopLeft,
            modifier =
                Modifier
                    .fillMaxSize()
                    .drawBehind { if (dimsScreen) drawRect(Color.Black, alpha = settings.dim * scrim) }
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClickLabel = stringResource(R.string.sidebar_close),
                        onClick = actions.close,
                    ).draggable(
                        enabled = metrics.geometry.maxRotation > 0f,
                        orientation = Orientation.Vertical,
                        state =
                            rememberDraggableState { delta ->
                                scope.launch { rotation.snapTo(turn(delta / metrics.radius * ArcGeometry.DEGREES)) }
                            },
                        onDragStopped = { velocity ->
                            val glide = velocity * GLIDE_SECONDS / metrics.radius * ArcGeometry.DEGREES
                            rotation.animateTo(turn(glide), spring(stiffness = Spring.StiffnessLow))
                        },
                    ),
        ) {
            ArcFan(
                settings = settings,
                metrics = metrics,
                center =
                    metrics.fit(HandleGeometry(screen, density.density).center(settings), screen),
                apps = apps,
                rotation = { rotation.value },
                hubProgress = { hub * (1 - expansion()) },
                tileProgress = { index ->
                    val progress by transition.animateFloat(
                        transitionSpec = { fanSpec(targetState, index) },
                        label = "tile",
                    ) { if (it) 1f else 0f }
                    val shown = { progress * (1 - expansion()) }
                    shown
                },
                onOpenApp = actions.openApp,
                onAddApps = actions.editShortcuts,
                onExpand = onExpand,
            )
        }
    }
}

/** Sizes in pixels, shared by the panel and its preview. */
internal class ArcMetrics(
    val icon: Dp,
    val tile: Dp,
    val hub: Dp,
    val radius: Float,
    private val margin: Float,
    count: Int,
    tilePixels: Float,
) {
    val geometry = ArcGeometry(count = count, radius = radius, tile = tilePixels)

    /** Moves the center so the whole fan stays on screen when the handle is near a corner. */
    fun fit(
        center: Offset,
        screen: Size,
    ): Offset {
        val needed = min(geometry.halfHeight + margin, screen.height / 2)
        return center.copy(y = center.y.coerceIn(needed, screen.height - needed))
    }
}

internal fun arcMetrics(
    settings: SidebarSettings,
    count: Int,
    density: Density,
): ArcMetrics =
    with(density) {
        val slot = Sizes.arcIcon * settings.iconSize.scale + Spacing.small
        // On a tile the icon gives up some room for the tile's edge.
        val icon = slot - if (settings.arcTiles) Spacing.medium else Spacing.small
        ArcMetrics(
            icon = icon,
            tile = slot,
            hub = Sizes.arcHub,
            radius = (Sizes.arcRadius * settings.arcSize.scale).toPx(),
            margin = Spacing.small.toPx(),
            count = count.coerceAtLeast(1),
            tilePixels = slot.toPx(),
        )
    }

/** Draws the fan. Without [onOpenApp] and the other callbacks it is only a picture. */
@Composable
internal fun ArcFan(
    settings: SidebarSettings,
    metrics: ArcMetrics,
    center: Offset,
    apps: List<InstalledApp>?,
    rotation: () -> Float,
    hubProgress: () -> Float,
    tileProgress: @Composable (index: Int) -> () -> Float,
    modifier: Modifier = Modifier,
    onOpenApp: ((packageName: String) -> Unit)? = null,
    onAddApps: (() -> Unit)? = null,
    onExpand: (() -> Unit)? = null,
) {
    val onLeft = settings.side == SidebarSide.Left
    Box(contentAlignment = AbsoluteAlignment.TopLeft, modifier = modifier.fillMaxSize()) {
        ArcTrackDrawing(settings, metrics, center, onLeft, rotation, hubProgress)
        if (apps != null && apps.isEmpty()) {
            val progress = tileProgress(0)
            ArcTile(settings.copy(arcTiles = true), metrics, onLeft, center, angle = {
                0f
            }, progress = progress, onClick = onAddApps) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.sidebar_choose_apps),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        apps.orEmpty().forEachIndexed { index, app ->
            key(app.packageName) {
                val angle = { metrics.geometry.angle(index, rotation()) }
                val inView by remember(metrics) { derivedStateOf { metrics.geometry.visibility(angle()) > 0f } }
                val progress = tileProgress(index)
                if (inView) {
                    ArcTile(
                        settings = settings,
                        metrics = metrics,
                        onLeft = onLeft,
                        center = center,
                        angle = angle,
                        progress = progress,
                        onClick = onOpenApp?.let { open -> { open(app.packageName) } },
                        modifier = Modifier.semantics { contentDescription = app.label },
                    ) {
                        AppIcon(packageName = app.packageName, modifier = Modifier.size(metrics.icon))
                    }
                }
            }
        }
        ArcHub(settings, metrics, center, onLeft, hubProgress, onExpand)
    }
}

/** What links the apps together, drawn behind them. */
@Composable
private fun ArcTrackDrawing(
    settings: SidebarSettings,
    metrics: ArcMetrics,
    center: Offset,
    onLeft: Boolean,
    rotation: () -> Float,
    progress: () -> Float,
) {
    if (settings.arcTrack == ArcTrack.None) return
    val band = panelColor(settings).copy(alpha = settings.panelOpacity * BAND_OPACITY)
    val dots = MaterialTheme.colorScheme.onSurface
    Canvas(modifier = Modifier.fillMaxSize()) {
        val shown = progress().coerceIn(0f, 1f)
        if (shown == 0f) return@Canvas
        val radius = metrics.radius * shown
        if (settings.arcTrack == ArcTrack.Band) {
            drawArc(
                color = band,
                alpha = shown * band.alpha,
                startAngle = if (onLeft) -90f else 90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = center - Offset(radius, radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = metrics.tile.toPx() + Spacing.medium.toPx(), cap = StrokeCap.Round),
            )
        } else {
            for (angle in -TRACK_REACH..TRACK_REACH step TRACK_STEP) {
                // Tiles are see-through, so dots under them would show.
                if (metrics.geometry.isCovered(angle.toFloat(), rotation())) continue
                drawCircle(
                    color = dots,
                    alpha = shown * TRACK_OPACITY,
                    radius = Sizes.arcDot.toPx() / 2,
                    center = center + metrics.geometry.position(angle.toFloat(), onLeft, radius),
                )
            }
        }
    }
}

@Composable
private fun ArcTile(
    settings: SidebarSettings,
    metrics: ArcMetrics,
    onLeft: Boolean,
    center: Offset,
    angle: () -> Float,
    progress: () -> Float,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // Round without a tile, so the press effect matches the icon.
    val shape = if (settings.arcTiles) MaterialTheme.shapes.medium else CircleShape
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .absoluteOffset {
                    // Tiles start at the hub and swing out to their place.
                    val out = progress()
                    val half = metrics.tile.toPx() / 2
                    val middle = center + metrics.geometry.position(angle() * out, onLeft, metrics.radius * out)
                    IntOffset((middle.x - half).roundToInt(), (middle.y - half).roundToInt())
                }.graphicsLayer {
                    val out = progress()
                    alpha = out.coerceIn(0f, 1f) * metrics.geometry.visibility(angle())
                    scaleX = SMALLEST_TILE + (1 - SMALLEST_TILE) * out
                    scaleY = scaleX
                }.size(metrics.tile)
                .clip(shape)
                .then(
                    if (settings.arcTiles) {
                        Modifier
                            .background(panelColor(settings).copy(alpha = settings.panelOpacity))
                            .border(Sizes.divider, colors.onSurface.copy(alpha = TILE_EDGE_OPACITY), shape)
                    } else {
                        Modifier
                    },
                ).then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
                .then(modifier),
    ) {
        content()
    }
}

/** The ring around the handle. At an edge only its inner half shows, so the button moves over to that half. */
@Composable
private fun ArcHub(
    settings: SidebarSettings,
    metrics: ArcMetrics,
    center: Offset,
    onLeft: Boolean,
    progress: () -> Float,
    onExpand: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val ring = if (settings.accent == SidebarAccent.Mono) colors.onSurface else Color(settings.accent.argb)
    val shift =
        when {
            settings.floatingAt != null -> 0.dp
            onLeft -> metrics.hub / 4
            else -> -metrics.hub / 4
        }
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .absoluteOffset {
                    val half = metrics.hub.toPx() / 2
                    IntOffset((center.x - half).roundToInt(), (center.y - half).roundToInt())
                }.graphicsLayer {
                    alpha = progress().coerceIn(0f, 1f)
                    scaleX = progress()
                    scaleY = progress()
                }.size(metrics.hub)
                .clip(CircleShape)
                .background(panelColor(settings).copy(alpha = settings.panelOpacity))
                .border(Sizes.arcRing, ring, CircleShape)
                .then(if (onExpand == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onExpand)),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_expand),
            contentDescription = stringResource(R.string.panel_expand),
            tint = colors.onSurface,
            modifier = Modifier.absoluteOffset(x = shift).size(Sizes.chipIcon),
        )
    }
}

/** Opens one tile after the other with a slight overshoot, and closes all at once. */
private fun fanSpec(
    opening: Boolean,
    index: Int,
): FiniteAnimationSpec<Float> =
    if (opening) {
        tween(
            durationMillis = OPEN_MILLIS,
            delayMillis = min(index, MAX_STAGGERED) * STAGGER_MILLIS,
            easing = Overshoot,
        )
    } else {
        tween(durationMillis = CLOSE_MILLIS, easing = FastOutLinearInEasing)
    }

private val Overshoot = CubicBezierEasing(0.3f, 1.35f, 0.5f, 1f)
private const val OPEN_MILLIS = 300
private const val CLOSE_MILLIS = 150
private const val STAGGER_MILLIS = 28
private const val MAX_STAGGERED = 6
private const val GLIDE_SECONDS = 0.15f
private const val SMALLEST_TILE = 0.4f
private const val TILE_EDGE_OPACITY = 0.12f
private const val BAND_OPACITY = 0.7f
private const val TRACK_OPACITY = 0.45f
private const val TRACK_REACH = 88
private const val TRACK_STEP = 8
