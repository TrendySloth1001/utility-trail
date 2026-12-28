package com.utilitytrail.app.feature.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.ChoiceRow
import com.utilitytrail.app.core.designsystem.component.LeadingIcon
import com.utilitytrail.app.core.designsystem.component.RowChevron
import com.utilitytrail.app.core.designsystem.component.RowSwitch
import com.utilitytrail.app.core.designsystem.component.ScreenColumn
import com.utilitytrail.app.core.designsystem.component.SectionLabel
import com.utilitytrail.app.core.designsystem.component.Tile
import com.utilitytrail.app.core.designsystem.component.TileDivider
import com.utilitytrail.app.core.designsystem.component.TileRow
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.designsystem.theme.wordmark
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.feature.sidebar.appearance.SidebarPreview
import com.utilitytrail.app.feature.sidebar.key.hasEssentialKey

@Composable
fun HomeRoute(
    onOpenSettings: () -> Unit,
    onOpenShortcuts: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenFrameRate: () -> Unit,
    onOpenEssentialKey: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val newerVersion by viewModel.newerVersion.collectAsStateWithLifecycle(initialValue = null)
    val hearsKey by viewModel.hearsKey.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hasKey = remember { hasEssentialKey() }

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    HomeScreen(
        uiState = uiState,
        onEnabledChange = viewModel::setEnabled,
        onShowEverywhereChange = viewModel::setShowEverywhere,
        onAllowOverlay = { context.openPermissionSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION) },
        onAllowUsage = { context.openPermissionSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
        onOpenFrameRate = onOpenFrameRate,
        onOpenEssentialKey = onOpenEssentialKey.takeIf { hasKey },
        hearsKey = hearsKey,
        onOpenShortcuts = onOpenShortcuts,
        onOpenGames = onOpenGames,
        onOpenAppearance = onOpenAppearance,
        onOpenSettings = onOpenSettings,
        newerVersion = newerVersion,
        modifier = modifier,
    )
}

/** Goes straight to this app's entry, or to the full list on devices that don't support that. */
private fun Context.openPermissionSettings(action: String) {
    try {
        startActivity(Intent(action, "package:$packageName".toUri()))
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(action))
    }
}

@Composable
fun HomeScreen(
    uiState: HomeUiState?,
    onEnabledChange: (Boolean) -> Unit,
    onShowEverywhereChange: (Boolean) -> Unit,
    onAllowOverlay: () -> Unit,
    onAllowUsage: () -> Unit,
    onOpenFrameRate: () -> Unit,
    onOpenShortcuts: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    /** Null if the app is up to date as far as it knows. */
    newerVersion: String? = null,
    /** Null on phones without that key. */
    onOpenEssentialKey: (() -> Unit)? = null,
    hearsKey: Boolean = false,
) {
    AppScaffold(
        title = stringResource(R.string.app_name),
        titleStyle = MaterialTheme.typography.wordmark,
        modifier = modifier,
        actions = {
            IconButton(onClick = onOpenSettings) {
                // Stays after the notice about a new version was closed.
                BadgedBox(
                    badge = { if (newerVersion != null) Badge(containerColor = MaterialTheme.colorScheme.tertiary) },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = stringResource(R.string.home_open_settings),
                    )
                }
            }
        },
    ) { innerPadding ->
        if (uiState != null) {
            ScreenColumn(innerPadding) {
                SidebarCard(uiState = uiState, onEnabledChange = onEnabledChange)
                if (!uiState.hasPermissions) {
                    SetUpSteps(uiState = uiState, onAllowOverlay = onAllowOverlay, onAllowUsage = onAllowUsage)
                }
                SectionLabel(stringResource(R.string.show_in))
                ChoiceRow(
                    options = listOf(false, true),
                    selected = uiState.sidebar.showEverywhere,
                    label = { stringResource(if (it) R.string.show_in_everywhere else R.string.show_in_games) },
                    onSelect = onShowEverywhereChange,
                )
                SectionLabel(stringResource(R.string.sidebar_customize))
                CustomizeRows(
                    uiState = uiState,
                    onOpenShortcuts = onOpenShortcuts,
                    onOpenGames = onOpenGames,
                    onOpenAppearance = onOpenAppearance,
                    onOpenFrameRate = onOpenFrameRate,
                    onOpenEssentialKey = onOpenEssentialKey,
                    hearsKey = hearsKey,
                )
                SectionLabel(stringResource(R.string.how_to_title))
                HowTo(supportsFloatingWindows = uiState.supportsFloatingWindows)
            }
        }
    }
}

/** What the sidebar looks like now, and whether it is running. */
@Composable
private fun SidebarCard(
    uiState: HomeUiState,
    onEnabledChange: (Boolean) -> Unit,
) {
    Tile {
        SidebarPreview(
            settings = uiState.sidebar,
            shortcuts = uiState.shortcuts,
            enabled = uiState.isOn,
            modifier = Modifier.padding(Spacing.small),
        )
        TileRow(
            title = stringResource(R.string.sidebar_title),
            body =
                stringResource(
                    when {
                        !uiState.hasPermissions -> R.string.sidebar_needs_permissions
                        !uiState.isOn -> R.string.sidebar_off
                        uiState.sidebar.showEverywhere -> R.string.sidebar_on_everywhere
                        else -> R.string.sidebar_on_games
                    },
                ),
            trailing = { RowSwitch(checked = uiState.isOn, enabled = uiState.hasPermissions) },
            modifier =
                Modifier.toggleable(
                    value = uiState.isOn,
                    enabled = uiState.hasPermissions,
                    role = Role.Switch,
                    onValueChange = onEnabledChange,
                ),
        )
    }
}

@Composable
private fun SetUpSteps(
    uiState: HomeUiState,
    onAllowOverlay: () -> Unit,
    onAllowUsage: () -> Unit,
) {
    val granted = listOfNotNull(uiState.canDrawOverApps, uiState.canSeeUsage.takeIf { uiState.needsUsage })
    SectionLabel(stringResource(R.string.set_up_title, granted.count { it }, granted.size))
    Tile {
        SetUpStep(
            title = stringResource(R.string.permission_overlay),
            body = stringResource(R.string.permission_overlay_body),
            done = uiState.canDrawOverApps,
            isNext = !uiState.canDrawOverApps,
            onAllow = onAllowOverlay,
        )
        if (uiState.needsUsage) {
            TileDivider()
            SetUpStep(
                title = stringResource(R.string.permission_usage),
                body = stringResource(R.string.permission_usage_body),
                done = uiState.canSeeUsage,
                isNext = uiState.canDrawOverApps && !uiState.canSeeUsage,
                onAllow = onAllowUsage,
            )
        }
    }
}

/** Only the next step gets the strong button, so there is one obvious thing to do. */
@Composable
private fun SetUpStep(
    title: String,
    body: String,
    done: Boolean,
    isNext: Boolean,
    onAllow: () -> Unit,
) {
    TileRow(
        title = title,
        body = body,
        trailing = {
            when {
                done -> {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = stringResource(R.string.permission_allowed),
                    )
                }

                isNext -> {
                    Button(onClick = onAllow) { Text(stringResource(R.string.permission_allow)) }
                }

                else -> {
                    TextButton(onClick = onAllow) { Text(stringResource(R.string.permission_allow)) }
                }
            }
        },
    )
}

@Composable
private fun CustomizeRows(
    uiState: HomeUiState,
    onOpenShortcuts: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenFrameRate: () -> Unit,
    onOpenEssentialKey: (() -> Unit)?,
    hearsKey: Boolean,
) {
    val shortcutCount = uiState.shortcuts.size
    Tile {
        LinkRow(
            icon = R.drawable.ic_apps,
            title = stringResource(R.string.shortcuts_title),
            body = pluralStringResource(R.plurals.app_count, shortcutCount, shortcutCount),
            onClick = onOpenShortcuts,
        )
        TileDivider()
        LinkRow(
            icon = R.drawable.ic_appearance,
            title = stringResource(R.string.appearance_title),
            body = stringResource(R.string.appearance_body),
            onClick = onOpenAppearance,
        )
        if (onOpenEssentialKey != null) {
            TileDivider()
            LinkRow(
                icon = R.drawable.ic_key,
                title = stringResource(R.string.key_title),
                body =
                    stringResource(
                        when {
                            !uiState.sidebar.essentialKey -> R.string.key_row_off
                            !hearsKey -> R.string.key_row_waiting
                            else -> R.string.key_row_on
                        },
                    ),
                onClick = onOpenEssentialKey,
            )
        }
        if (!uiState.sidebar.showEverywhere) {
            TileDivider()
            LinkRow(
                icon = R.drawable.ic_games,
                title = stringResource(R.string.games_title),
                body = pluralStringResource(R.plurals.app_count, uiState.gameCount, uiState.gameCount),
                onClick = onOpenGames,
            )
        }
        TileDivider()
        LinkRow(
            icon = R.drawable.ic_stats,
            title = stringResource(R.string.fps_title),
            body = stringResource(if (uiState.showsFrameRate) R.string.fps_ready else R.string.fps_optional),
            onClick = onOpenFrameRate,
        )
    }
}

@Composable
private fun LinkRow(
    @DrawableRes icon: Int,
    title: String,
    body: String,
    onClick: () -> Unit,
) {
    TileRow(
        title = title,
        body = body,
        leading = { LeadingIcon(icon) },
        trailing = { RowChevron() },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
    )
}

@Composable
private fun HowTo(supportsFloatingWindows: Boolean) {
    Tile {
        TileRow(
            title = stringResource(R.string.how_to_open),
            body = stringResource(R.string.how_to_open_body),
            leading = { LeadingIcon(R.drawable.ic_swipe) },
        )
        TileDivider()
        TileRow(
            title = stringResource(R.string.how_to_move),
            body = stringResource(R.string.how_to_move_body),
            leading = { LeadingIcon(R.drawable.ic_move) },
        )
        TileDivider()
        TileRow(
            title = stringResource(R.string.how_to_float),
            body =
                stringResource(
                    if (supportsFloatingWindows) R.string.how_to_float_body else R.string.sidebar_no_floating_windows,
                ),
            leading = { LeadingIcon(R.drawable.ic_layers) },
        )
    }
}

@PreviewLightDark
@Composable
private fun HomeScreenPreview() {
    UtilityTrailTheme {
        HomeScreen(
            uiState =
                HomeUiState(
                    sidebar = SidebarSettings(),
                    canDrawOverApps = true,
                    canSeeUsage = false,
                    shortcuts = emptyList(),
                    gameCount = 1,
                    supportsFloatingWindows = true,
                    showsFrameRate = false,
                ),
            onEnabledChange = {},
            onShowEverywhereChange = {},
            onAllowOverlay = {},
            onAllowUsage = {},
            onOpenFrameRate = {},
            onOpenShortcuts = {},
            onOpenGames = {},
            onOpenAppearance = {},
            onOpenSettings = {},
        )
    }
}
