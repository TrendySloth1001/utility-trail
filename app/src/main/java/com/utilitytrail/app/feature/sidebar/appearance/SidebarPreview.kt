package com.utilitytrail.app.feature.sidebar.appearance

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppIcon
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.PanelLayout
import com.utilitytrail.app.core.model.PanelTheme
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import com.utilitytrail.app.feature.sidebar.overlay.EdgeHandleView
import com.utilitytrail.app.feature.sidebar.overlay.HandlePainter
import com.utilitytrail.app.feature.sidebar.overlay.panel.ArcFan
import com.utilitytrail.app.feature.sidebar.overlay.panel.DrawerShape
import com.utilitytrail.app.feature.sidebar.overlay.panel.GripMark
import com.utilitytrail.app.feature.sidebar.overlay.panel.arcMetrics
import com.utilitytrail.app.feature.sidebar.overlay.panel.panelColor

/** A small landscape phone that shows the sidebar as it is set up now. Dimmed while the sidebar is off. */
@Composable
fun SidebarPreview(
    settings: SidebarSettings,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shortcuts: List<String> = emptyList(),
) {
    UtilityTrailTheme(darkTheme = true) {
        val colors = MaterialTheme.colorScheme
        val onLeft = settings.side == SidebarSide.Left
        val description = stringResource(R.string.appearance_preview)
        val edge = if (onLeft) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight
        Box(
            modifier =
                modifier
                    .fillMaxWidth()
                    .height(PreviewHeight)
                    .clip(MaterialTheme.shapes.large)
                    .drawWithCache {
                        // A stand-in scene with light and dark areas, to judge transparency against.
                        val sky = Brush.verticalGradient(listOf(colors.surfaceContainerHighest, colors.outline))
                        val hill =
                            Path().apply {
                                moveTo(0f, size.height * 0.78f)
                                cubicTo(
                                    size.width * 0.3f,
                                    size.height * 0.45f,
                                    size.width * 0.55f,
                                    size.height * 0.95f,
                                    size.width,
                                    size.height * 0.55f,
                                )
                                lineTo(size.width, size.height)
                                lineTo(0f, size.height)
                                close()
                            }
                        onDrawBehind {
                            drawRect(sky)
                            drawCircle(colors.onSurface.copy(alpha = 0.7f), size.height * 0.11f, sunPosition(size))
                            drawPath(hill, colors.surfaceContainer)
                        }
                    }.semantics { contentDescription = description },
        ) {
            Box(modifier = Modifier.matchParentSize().alpha(if (enabled) 1f else OFF_OPACITY)) {
                if (settings.showHud) HudPreview(Modifier.align(if (onLeft) TopRight else TopLeft))
                Box(Modifier.matchParentSize().background(colors.scrim.copy(alpha = settings.dim)))
                UtilityTrailTheme(darkTheme = settings.panelTheme != PanelTheme.Light) {
                    if (settings.panelLayout == PanelLayout.Arc) {
                        ArcPreview(settings = settings, shortcuts = shortcuts)
                    } else {
                        PanelPreview(
                            settings = settings,
                            shortcuts = shortcuts,
                            modifier = Modifier.align(edge),
                        )
                    }
                }
            }
        }
    }
}

/** The real arc at a smaller scale. */
@Composable
private fun ArcPreview(
    settings: SidebarSettings,
    shortcuts: List<String>,
) {
    val real = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(real.density * ARC_SCALE, real.fontScale)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val apps = shortcuts.map { InstalledApp(packageName = it, label = "", isGameByDefault = false) }
            val metrics = arcMetrics(settings, apps.size, LocalDensity.current)
            val docked = if (settings.side == SidebarSide.Left) 0f else 1f
            ArcFan(
                settings = settings,
                metrics = metrics,
                center =
                    Offset(
                        x = (settings.floatingAt ?: docked) * constraints.maxWidth,
                        y = constraints.maxHeight / 2f,
                    ),
                apps = apps,
                rotation = { metrics.geometry.start },
                hubProgress = { 1f },
                tileProgress = { { 1f } },
            )
        }
    }
}

@Composable
private fun PanelPreview(
    settings: SidebarSettings,
    shortcuts: List<String>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val columns = if (settings.panelLayout == PanelLayout.Slim) 1 else 3
    val slots = List(columns * PREVIEW_ROWS) { shortcuts.getOrNull(it) }
    val onLeft = settings.side == SidebarSide.Left
    val handleHeight = EdgeHandleView.HEIGHT.dp * settings.handleSize.scale
    // The same drawer as the real one, with the handle set into its side.
    val shape = DrawerShape(onLeft, Spacing.medium, handleHeight + Spacing.medium) { it / 2 }
    Box(
        modifier
            .clip(shape)
            .background(panelColor(settings).copy(alpha = settings.panelOpacity))
            .border(Sizes.divider, colors.onSurface.copy(alpha = 0.1f), shape),
    ) {
        GripMark(
            settings = settings,
            height = handleHeight,
            modifier = Modifier.align(if (onLeft) AbsoluteAlignment.CenterRight else AbsoluteAlignment.CenterLeft),
        )
        PanelPreviewApps(
            settings,
            slots,
            columns,
            Modifier.absolutePadding(
                left = Spacing.compact + if (onLeft) 0.dp else DrawerShape.GripWidth,
                right = Spacing.compact + if (onLeft) DrawerShape.GripWidth else 0.dp,
                top = Spacing.compact,
                bottom = Spacing.compact,
            ),
        )
    }
}

@Composable
private fun PanelPreviewApps(
    settings: SidebarSettings,
    slots: List<String?>,
    columns: Int,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.compact), modifier = modifier) {
        slots.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.compact)) {
                row.forEach { packageName ->
                    if (packageName == null) {
                        Box(
                            Modifier
                                .size(PreviewIcon * settings.iconSize.scale)
                                .clip(CircleShape)
                                .background(colors.onSurface.copy(alpha = 0.14f)),
                        )
                    } else {
                        AppIcon(
                            packageName = packageName,
                            modifier =
                                Modifier.size(PreviewIcon * settings.iconSize.scale),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudPreview(modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
        modifier =
            modifier
                .padding(Spacing.compact)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.8f))
                .padding(horizontal = Spacing.small, vertical = Spacing.extraSmall),
    ) {
        repeat(3) {
            Box(
                Modifier
                    .size(width = Spacing.medium, height = Spacing.extraSmall)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (it == 0) 0.9f else 0.4f)),
            )
        }
    }
}

/** The real handle, drawn by the same code as the one on screen. */
@Composable
internal fun HandleDrawing(
    settings: SidebarSettings,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val painter = remember(density) { HandlePainter(density) }
    Canvas(modifier = modifier.width(EdgeHandleView.WIDTH.dp).height(height)) {
        drawIntoCanvas {
            painter.draw(
                canvas = it.nativeCanvas,
                width = size.width,
                height = size.height,
                side = settings.side,
                style = settings.handleStyle,
                opacity = settings.handleOpacity,
                accent = settings.accent,
            )
        }
    }
}

private fun sunPosition(size: Size) = Offset(size.width * 0.26f, size.height * 0.34f)

private val TopLeft = AbsoluteAlignment.TopLeft
private val TopRight = AbsoluteAlignment.TopRight
private val PreviewHeight = 188.dp
private val PreviewIcon = 28.dp
private const val ARC_SCALE = 0.58f
private const val PREVIEW_ROWS = 3
private const val OFF_OPACITY = 0.35f
