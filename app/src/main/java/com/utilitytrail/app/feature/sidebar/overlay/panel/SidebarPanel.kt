package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.PanelLayout
import com.utilitytrail.app.core.model.PanelTheme
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import kotlinx.coroutines.flow.first

@Composable
fun SidebarPanel(
    visible: MutableTransitionState<Boolean>,
    state: PanelState,
    actions: PanelActions,
) {
    val onHidden by rememberUpdatedState(actions.onHidden)
    LaunchedEffect(visible) {
        snapshotFlow { visible.isIdle && !visible.currentState && !visible.targetState }.first { it }
        onHidden()
    }
    // Null while loading.
    val apps by produceState<List<InstalledApp>?>(initialValue = null, state.settings.shortcuts) {
        val installed = actions.loadApps().associateBy { it.packageName }
        value = state.settings.shortcuts.mapNotNull(installed::get)
    }
    var expanded by remember { mutableStateOf(false) }
    val settings = state.settings
    // The arc folds away while the full panel grows out of the same edge.
    val expansion by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(EXPAND_MILLIS),
        label = "expansion",
    )
    if (settings.panelLayout == PanelLayout.Arc && expansion < 1f) {
        ArcPanel(
            transition = rememberTransition(visible, label = "arc"),
            apps = apps,
            settings = settings,
            actions = actions,
            expansion = { expansion },
            dimsScreen = !expanded,
            onExpand = { expanded = true },
        )
        if (!expanded) return
    }
    val onLeft = state.settings.side == SidebarSide.Left
    val fromEdge = { width: Int -> if (onLeft) -width / 3 else width / 3 }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visibleState = visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = settings.dim))
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClickLabel = stringResource(R.string.sidebar_close),
                            onClick = actions.close,
                        ),
            )
        }
        AnimatedVisibility(
            visibleState = visible,
            enter = slideInHorizontally(initialOffsetX = fromEdge) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = fromEdge) + fadeOut(),
            modifier =
                Modifier
                    .align(if (onLeft) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight)
                    .padding(Spacing.medium)
                    .graphicsLayer {
                        if (settings.panelLayout != PanelLayout.Arc) return@graphicsLayer
                        alpha = expansion
                        scaleX = SMALLEST_PANEL + (1 - SMALLEST_PANEL) * expansion
                        scaleY = scaleX
                        transformOrigin = TransformOrigin(if (onLeft) 0f else 1f, 0.5f)
                    },
        ) {
            Surface(
                modifier = Modifier.animateContentSize(),
                shape = MaterialTheme.shapes.large,
                color = panelColor(settings).copy(alpha = settings.panelOpacity),
                // Keeps the edge visible over dark scenes.
                border = BorderStroke(Sizes.divider, MaterialTheme.colorScheme.onSurface.copy(alpha = EDGE_OPACITY)),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                if (state.settings.panelLayout == PanelLayout.Slim && !expanded) {
                    SlimPanel(apps = apps.orEmpty(), settings = settings, actions = actions, onExpand = {
                        expanded =
                            true
                    })
                } else {
                    FullPanel(apps = apps, state = state, actions = actions, onLeft = onLeft)
                }
            }
        }
    }
}

@Composable
private fun FullPanel(
    apps: List<InstalledApp>?,
    state: PanelState,
    actions: PanelActions,
    onLeft: Boolean,
) {
    var tab by remember { mutableStateOf(state.startTab) }
    val select = { selected: PanelTab ->
        tab = selected
        actions.onTabChange(selected)
    }

    Row(modifier = Modifier.width(Sizes.panelWidth).heightIn(max = Sizes.panelHeight)) {
        // Tabs sit next to the screen edge, within reach of the thumb.
        if (onLeft) TabRail(selected = tab, onSelect = select)
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            PanelHeader(title = stringResource(tab.title))
            when (tab) {
                PanelTab.Apps -> AppsTab(apps = apps, settings = state.settings, actions = actions)
                PanelTab.Stats -> StatsTab(stats = state.stats, sessionStartedAt = state.sessionStartedAt)
                PanelTab.Controls -> ControlsTab(state = state, actions = actions)
                PanelTab.Clipboard -> ClipsTab(clips = state.clips, actions = actions)
            }
        }
        if (!onLeft) TabRail(selected = tab, onSelect = select)
    }
}

@Composable
private fun TabRail(
    selected: PanelTab,
    onSelect: (PanelTab) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxHeight()
                .padding(
                    vertical = Spacing.small,
                    horizontal = Spacing.small,
                ).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall, Alignment.CenterVertically),
    ) {
        PanelTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val container by animateColorAsState(
                targetValue = MaterialTheme.colorScheme.primary.copy(alpha = if (isSelected) 1f else 0f),
                label = "tab",
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(Sizes.touchTarget)
                        .clip(MaterialTheme.shapes.medium)
                        .background(container)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
            ) {
                Icon(
                    painter = painterResource(tab.icon),
                    contentDescription = stringResource(tab.title),
                    tint =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
        }
    }
}

/** Without the panel's transparency. */
@Composable
internal fun panelColor(settings: SidebarSettings): Color =
    if (settings.panelTheme == PanelTheme.Black) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

/** Quiet background for blocks inside the panel; it follows the panel's transparency. */
internal const val BLOCK_OPACITY = 0.07f
private const val EXPAND_MILLIS = 220
private const val SMALLEST_PANEL = 0.8f
private const val EDGE_OPACITY = 0.1f
