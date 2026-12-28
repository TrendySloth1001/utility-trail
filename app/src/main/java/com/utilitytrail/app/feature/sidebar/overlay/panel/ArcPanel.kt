package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.zIndex
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppIcon
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.model.ArcTrack
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.SidebarAccent
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import com.utilitytrail.app.feature.sidebar.key.KeyAnchor
import com.utilitytrail.app.feature.sidebar.overlay.HandleGeometry
import com.utilitytrail.app.feature.sidebar.overlay.ScreenEdge
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** Apps fanned out around the handle, with a button in the middle that turns it into the full panel. */
@Composable
internal fun ArcPanel(
    transition: Transition<Boolean>,
    apps: List<InstalledApp>?,
    settings: SidebarSettings,
    actions: PanelActions,
    /** The key it opens from, or null for the handle. */
    anchor: KeyAnchor?,
    /** The app the key picked. */
    selected: Int?,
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
        val edge = anchor?.edge ?: ScreenEdge.of(settings.side)
        val opensAt = anchor?.pointOn(screen) ?: HandleGeometry(screen, density.density).center(settings)
        val center = metrics.fit(opensAt, screen, edge)
        val dial = remember(apps?.size, metrics.radius, metrics.tile) { ArcDial(metrics.geometry, scope) }
        DialClicks(dial, enabled = settings.arcHaptics)
        val openAt by rememberUpdatedState { index: Int ->
            apps?.getOrNull(index)?.let { actions.openApp(it.packageName) }
        }
        val aim =
            remember(dial, edge, settings.arcSwipe, apps.isNullOrEmpty()) {
                if (!settings.arcSwipe || apps.isNullOrEmpty()) return@remember null
                val minimum = with(density) { Sizes.arcSwipe.toPx() }
                ArcAim(dial, edge, metrics.radius, minimum) { openAt(it) }
            }
        val picked by rememberUpdatedState(selected)
        LaunchedEffect(dial, selected) { selected?.let(dial::reveal) }
        AimClicks(aim, enabled = settings.arcHaptics)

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
                    ).turnsDial(dial, center, edge, metrics.radius, aim),
        ) {
            ArcFan(
                settings = settings,
                metrics = metrics,
                center = center,
                edge = edge,
                isAtEdge = anchor != null || settings.floatingAt == null,
                apps = apps,
                rotation = { dial.rotation },
                hubProgress = { hub * (1 - expansion()) },
                tileProgress = { index ->
                    val progress by transition.animateFloat(
                        transitionSpec = { fanSpec(targetState, index) },
                        label = "tile",
                    ) { if (it) 1f else 0f }
                    val shown = { progress * (1 - expansion()) }
                    shown
                },
                aimedAt = { aim?.target ?: picked },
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
        edge: ScreenEdge,
    ): Offset {
        val length = if (edge.isSide) screen.height else screen.width
        val needed = min(geometry.halfHeight + margin, length / 2)
        return if (edge.isSide) {
            center.copy(y = center.y.coerceIn(needed, length - needed))
        } else {
            center.copy(x = center.x.coerceIn(needed, length - needed))
        }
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
    edge: ScreenEdge = ScreenEdge.of(settings.side),
    /** Whether the edge cuts the button in the middle in half. */
    isAtEdge: Boolean = settings.floatingAt == null,
    /** The app a swipe points at, or the key picked. */
    aimedAt: () -> Int? = { null },
    onOpenApp: ((packageName: String) -> Unit)? = null,
    onAddApps: (() -> Unit)? = null,
    onExpand: (() -> Unit)? = null,
) {
    Box(contentAlignment = AbsoluteAlignment.TopLeft, modifier = modifier.fillMaxSize()) {
        ArcTrackDrawing(settings, metrics, center, edge, rotation, hubProgress)
        if (apps != null && apps.isEmpty()) {
            val progress = tileProgress(0)
            ArcTile(settings.copy(arcTiles = true), metrics, edge, center, angle = {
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
                val aimed by remember { derivedStateOf { aimedAt() == index } }
                if (inView) {
                    ArcTile(
                        settings = settings,
                        metrics = metrics,
                        edge = edge,
                        center = center,
                        angle = angle,
                        progress = progress,
                        aimed = aimed,
                        onClick = onOpenApp?.let { open -> { open(app.packageName) } },
                        modifier = Modifier.semantics { contentDescription = app.label },
                    ) {
                        AppIcon(packageName = app.packageName, modifier = Modifier.size(metrics.icon))
                    }
                }
            }
        }
        ArcHub(settings, metrics, center, edge.takeIf { isAtEdge }, hubProgress, onExpand)
    }
}

/** What links the apps together, drawn behind them. */
@Composable
private fun ArcTrackDrawing(
    settings: SidebarSettings,
    metrics: ArcMetrics,
    center: Offset,
    edge: ScreenEdge,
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
                startAngle = edge.startAngle,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = center - Offset(radius, radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = metrics.tile.toPx() + Spacing.medium.toPx(), cap = StrokeCap.Round),
            )
        } else {
            // The dots turn with the apps, fading in at one end and out at the other.
            val turned = rotation().mod(TRACK_STEP.toFloat())
            for (place in -TRACK_REACH - TRACK_STEP..TRACK_REACH step TRACK_STEP) {
                val angle = place + turned
                // Tiles are see-through, so dots under them would show.
                if (metrics.geometry.isCovered(angle, rotation())) continue
                val fade = ((TRACK_REACH + TRACK_STEP - abs(angle)) / TRACK_STEP).coerceIn(0f, 1f)
                drawCircle(
                    color = dots,
                    alpha = shown * fade * TRACK_OPACITY,
                    radius = Sizes.arcDot.toPx() / 2,
                    center = center + metrics.geometry.position(angle, edge, radius),
                )
            }
        }
    }
}

@Composable
private fun ArcTile(
    settings: SidebarSettings,
    metrics: ArcMetrics,
    edge: ScreenEdge,
    center: Offset,
    angle: () -> Float,
    progress: () -> Float,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    aimed: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val growth by animateFloatAsState(
        targetValue = if (aimed) AIMED_TILE else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "aimed",
    )
    // Round without a tile, so the press effect matches the icon.
    val shape = if (settings.arcTiles) MaterialTheme.shapes.medium else CircleShape
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .zIndex(growth)
                .absoluteOffset {
                    // Tiles start at the hub and swing out to their place.
                    val out = progress()
                    val half = metrics.tile.toPx() / 2
                    val middle = center + metrics.geometry.position(angle() * out, edge, metrics.radius * out)
                    IntOffset((middle.x - half).roundToInt(), (middle.y - half).roundToInt())
                }.graphicsLayer {
                    val out = progress()
                    alpha = out.coerceIn(0f, 1f) * metrics.geometry.visibility(angle())
                    scaleX = (SMALLEST_TILE + (1 - SMALLEST_TILE) * out) * growth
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
                ).picked(aimed, shape)
                .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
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
    /** Null if it is away from the edges. */
    edge: ScreenEdge?,
    progress: () -> Float,
    onExpand: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val ring = if (settings.accent == SidebarAccent.Mono) colors.onSurface else Color(settings.accent.argb)
    val shift = edge?.inward ?: Offset.Zero
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .zIndex(1f)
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
            modifier =
                Modifier
                    .absoluteOffset(
                        metrics.hub / 4 * shift.x,
                        metrics.hub / 4 * shift.y,
                    ).size(Sizes.chipIcon),
        )
    }
}

private fun KeyAnchor.pointOn(screen: Size): Offset =
    when (edge) {
        ScreenEdge.Left -> Offset(0f, along * screen.height)
        ScreenEdge.Right -> Offset(screen.width, along * screen.height)
        ScreenEdge.Top -> Offset(along * screen.width, 0f)
        ScreenEdge.Bottom -> Offset(along * screen.width, screen.height)
    }

/** Where the half circle starts, going clockwise from the right as canvases count. */
private val ScreenEdge.startAngle: Float
    get() =
        when (this) {
            ScreenEdge.Left -> -90f
            ScreenEdge.Right -> 90f
            ScreenEdge.Top -> 0f
            ScreenEdge.Bottom -> 180f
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
private const val SMALLEST_TILE = 0.4f
private const val AIMED_TILE = 1.35f
private const val TILE_EDGE_OPACITY = 0.12f
private const val BAND_OPACITY = 0.7f
private const val TRACK_OPACITY = 0.45f
private const val TRACK_REACH = 88
private const val TRACK_STEP = 8
