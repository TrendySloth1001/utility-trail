package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.PanelLayout
import com.utilitytrail.app.core.model.PanelTheme
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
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
    val selected = state.selection?.takeUnless { apps.isNullOrEmpty() }?.mod(apps.orEmpty().size)
    SelectionClicks(state)
    val transition = rememberTransition(visible, label = "panel")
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
            transition = transition,
            apps = apps,
            settings = settings,
            actions = actions,
            anchor = state.anchor,
            selected = selected,
            expansion = { expansion },
            dimsScreen = !expanded,
            onExpand = { expanded = true },
        )
        if (!expanded) return
    }
    val onLeft = state.settings.side == SidebarSide.Left

    PanelDrawer(
        transition = transition,
        settings = settings,
        onClose = actions.close,
        anchor = state.anchor,
        expansion = { if (settings.panelLayout == PanelLayout.Arc) expansion else 1f },
    ) {
        // Grows from the screen edge when the slim panel turns into the full one.
        Box(
            Modifier.animateContentSize(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                alignment = if (onLeft) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight,
            ),
        ) {
            if (settings.panelLayout == PanelLayout.Slim && !expanded) {
                SlimPanel(
                    apps = apps.orEmpty(),
                    settings = settings,
                    actions = actions,
                    selected = selected,
                    onExpand = { expanded = true },
                )
            } else {
                FullPanel(apps = apps, selected = selected, state = state, actions = actions, onLeft = onLeft)
            }
        }
    }
}

@Composable
private fun FullPanel(
    apps: List<InstalledApp>?,
    selected: Int?,
    state: PanelState,
    actions: PanelActions,
    onLeft: Boolean,
) {
    val tabs = PanelTab.shownFor(state.settings)
    var chosen by remember { mutableStateOf(state.startTab) }
    // The tab used last may have been left out since.
    val tab = chosen.takeIf { it in tabs } ?: PanelTab.Apps
    val select = { picked: PanelTab ->
        chosen = picked
        actions.onTabChange(picked)
    }
    // The key moves through the apps, so they have to be in view.
    LaunchedEffect(state.selection) { if (state.selection != null) chosen = PanelTab.Apps }

    Row(modifier = Modifier.width(Sizes.panelWidth).heightIn(max = Sizes.panelHeight)) {
        // Tabs sit next to the screen edge, within reach of the thumb.
        val showRail = tabs.size > 1
        if (showRail && onLeft) TabRail(tabs, selected = tab, onSelect = select)
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            PanelHeader(title = stringResource(tab.title))
            when (tab) {
                PanelTab.Apps -> AppsTab(apps, state.settings, actions, selected)
                PanelTab.Stats -> StatsTab(stats = state.stats, sessionStartedAt = state.sessionStartedAt)
                PanelTab.Controls -> ControlsTab(state = state, actions = actions)
                PanelTab.Clipboard -> ClipsTab(clips = state.clips, actions = actions)
            }
        }
        if (showRail && !onLeft) TabRail(tabs, selected = tab, onSelect = select)
    }
}

@Composable
private fun TabRail(
    tabs: List<PanelTab>,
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
        tabs.forEach { tab ->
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

/** A click each time the key moves on to another app. */
@Composable
private fun SelectionClicks(state: PanelState) {
    val view = LocalView.current
    val current by rememberUpdatedState(state)
    LaunchedEffect(view) {
        snapshotFlow { current.selection }
            .drop(1)
            .filterNotNull()
            .collect { if (current.settings.arcHaptics) view.click(isStart = false) }
    }
}

/** Marks the app the key picked. */
@Composable
internal fun Modifier.picked(
    isPicked: Boolean,
    shape: Shape,
): Modifier {
    val strength by animateFloatAsState(if (isPicked) 1f else 0f, label = "picked")
    val color = MaterialTheme.colorScheme.onSurface
    return background(color.copy(alpha = strength * PICKED_OPACITY), shape)
        .border(Sizes.pickedRing, color.copy(alpha = strength), shape)
}

/** Without the panel's transparency. */
@Composable
internal fun panelColor(settings: SidebarSettings): Color =
    if (settings.panelTheme == PanelTheme.Black) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

/** Quiet background for blocks inside the panel; it follows the panel's transparency. */
internal const val BLOCK_OPACITY = 0.07f
private const val PICKED_OPACITY = 0.14f
private const val EXPAND_MILLIS = 220
