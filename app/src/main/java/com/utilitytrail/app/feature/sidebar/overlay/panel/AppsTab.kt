package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.ActionChip
import com.utilitytrail.app.core.designsystem.component.AppIcon
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.SidebarSettings

@Composable
internal fun ColumnScope.AppsTab(
    apps: List<InstalledApp>?,
    settings: SidebarSettings,
    actions: PanelActions,
    /** The app the key picked. */
    selected: Int?,
) {
    if (apps == null) return
    if (apps.isEmpty()) {
        EmptyState(icon = R.drawable.ic_apps, text = stringResource(R.string.sidebar_no_shortcuts)) {
            ActionChip(
                icon = R.drawable.ic_edit,
                label = stringResource(R.string.sidebar_choose_apps),
                onClick = actions.editShortcuts,
            )
        }
        return
    }
    val grid = rememberLazyGridState()
    LaunchedEffect(selected) {
        val inView = grid.layoutInfo.visibleItemsInfo
        // The first and last one may be cut off.
        if (selected != null && inView.drop(1).dropLast(1).none { it.index == selected }) {
            grid.animateScrollToItem((selected - COLUMNS).coerceAtLeast(0))
        }
    }
    LazyVerticalGrid(
        state = grid,
        columns = GridCells.Fixed(COLUMNS),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = Modifier.weight(1f),
    ) {
        itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
            GridTile(
                label = app.label,
                onClick = { actions.openApp(app.packageName) },
                isPicked = index == selected,
            ) {
                AppIcon(
                    packageName = app.packageName,
                    modifier =
                        Modifier.size(Sizes.appIconLarge * settings.iconSize.scale),
                )
            }
        }
        item {
            GridTile(label = stringResource(R.string.sidebar_edit), onClick = actions.editShortcuts, quiet = true) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(Sizes.appIconLarge * settings.iconSize.scale)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = BLOCK_OPACITY)),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(Sizes.icon),
                    )
                }
            }
        }
    }
}

@Composable
private fun GridTile(
    label: String,
    onClick: () -> Unit,
    quiet: Boolean = false,
    isPicked: Boolean = false,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .picked(isPicked, MaterialTheme.shapes.medium)
                .clickable(onClick = onClick)
                .padding(horizontal = Spacing.extraSmall, vertical = Spacing.small),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        icon()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (quiet) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SlimPanel(
    apps: List<InstalledApp>,
    settings: SidebarSettings,
    actions: PanelActions,
    selected: Int?,
    onExpand: () -> Unit,
) {
    Column(
        modifier = Modifier.heightIn(max = Sizes.panelHeight).padding(Spacing.small),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val list = rememberLazyListState()
        LaunchedEffect(selected) {
            val inView = list.layoutInfo.visibleItemsInfo
            // The first and last one may be cut off.
            if (selected != null && inView.drop(1).dropLast(1).none { it.index == selected }) {
                list.animateScrollToItem((selected - 1).coerceAtLeast(0))
            }
        }
        LazyColumn(state = list, modifier = Modifier.weight(1f, fill = false)) {
            itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
                AppIcon(
                    packageName = app.packageName,
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .picked(index == selected, MaterialTheme.shapes.medium)
                            .clickable { actions.openApp(app.packageName) }
                            .semantics { contentDescription = app.label }
                            .padding(Spacing.small)
                            .size(Sizes.appIconSmall * settings.iconSize.scale),
                )
            }
        }
        IconButton(onClick = onExpand) {
            Icon(
                painter = painterResource(R.drawable.ic_more),
                contentDescription = stringResource(R.string.panel_more),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Says what belongs here and offers the next step. */
@Composable
internal fun ColumnScope.EmptyState(
    @DrawableRes icon: Int,
    text: String,
    action: @Composable () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterVertically),
        modifier = Modifier.weight(1f).fillMaxWidth().padding(Spacing.medium),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action()
    }
}

private const val COLUMNS = 3
