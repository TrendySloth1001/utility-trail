package com.utilitytrail.app.feature.sidebar.appearance

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.ChoiceRow
import com.utilitytrail.app.core.designsystem.component.RowSwitch
import com.utilitytrail.app.core.designsystem.component.ScreenColumn
import com.utilitytrail.app.core.designsystem.component.SectionLabel
import com.utilitytrail.app.core.designsystem.component.Tile
import com.utilitytrail.app.core.designsystem.component.TileRow
import com.utilitytrail.app.core.designsystem.component.ValueSlider
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.numeric
import com.utilitytrail.app.core.model.ArcSize
import com.utilitytrail.app.core.model.ArcTrack
import com.utilitytrail.app.core.model.HandleSize
import com.utilitytrail.app.core.model.HandleStyle
import com.utilitytrail.app.core.model.IconSize
import com.utilitytrail.app.core.model.PanelLayout
import com.utilitytrail.app.core.model.PanelSection
import com.utilitytrail.app.core.model.PanelTheme
import com.utilitytrail.app.core.model.SidebarAccent
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.feature.sidebar.overlay.panel.PanelTab

@Composable
fun AppearanceRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppearanceViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    AppScaffold(title = stringResource(R.string.appearance_title), onBack = onBack, modifier = modifier) { padding ->
        settings?.let { AppearanceContent(settings = it, onUpdate = viewModel::update, innerPadding = padding) }
    }
}

@Composable
internal fun AppearanceContent(
    settings: SidebarSettings,
    onUpdate: ((SidebarSettings) -> SidebarSettings) -> Unit,
    innerPadding: PaddingValues,
) {
    // Follow the finger here and store once it lifts.
    var handleOpacity by remember(settings.handleOpacity) { mutableFloatStateOf(settings.handleOpacity) }
    var dim by remember(settings.dim) { mutableFloatStateOf(settings.dim) }
    var panelOpacity by remember(settings.panelOpacity) { mutableFloatStateOf(settings.panelOpacity) }

    // The preview stays in view while the options below it scroll.
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize().padding(innerPadding),
    ) {
        SidebarPreview(
            settings = settings.copy(handleOpacity = handleOpacity, panelOpacity = panelOpacity, dim = dim),
            shortcuts = settings.shortcuts,
            modifier =
                Modifier
                    .widthIn(max = Sizes.contentMaxWidth)
                    .padding(horizontal = Spacing.medium, vertical = Spacing.small),
        )
        ScreenColumn(innerPadding = PaddingValues()) {
            SectionLabel(text = stringResource(R.string.appearance_layout))
            OptionsTile {
                ChoiceRow(
                    options = PanelLayout.entries,
                    selected = settings.panelLayout,
                    label = {
                        stringResource(
                            when (it) {
                                PanelLayout.Full -> R.string.layout_full
                                PanelLayout.Slim -> R.string.layout_slim
                                PanelLayout.Arc -> R.string.layout_arc
                            },
                        )
                    },
                    onSelect = { layout -> onUpdate { it.copy(panelLayout = layout) } },
                )
                Hint(
                    when (settings.panelLayout) {
                        PanelLayout.Full -> R.string.layout_full_body
                        PanelLayout.Slim -> R.string.layout_slim_body
                        PanelLayout.Arc -> R.string.layout_arc_body
                    },
                )
                if (settings.panelLayout == PanelLayout.Arc) ArcOptions(settings, onUpdate)
                Option(R.string.appearance_icons) {
                    ChoiceRow(
                        options = IconSize.entries,
                        selected = settings.iconSize,
                        label = {
                            stringResource(
                                when (it) {
                                    IconSize.Small -> R.string.size_small
                                    IconSize.Medium -> R.string.size_medium
                                    IconSize.Large -> R.string.size_large
                                },
                            )
                        },
                        onSelect = { size -> onUpdate { it.copy(iconSize = size) } },
                    )
                }
            }
            SectionLabel(text = stringResource(R.string.appearance_sections))
            Tile {
                PanelTab.entries.forEach { tab ->
                    val section = tab.section ?: return@forEach
                    val shown = section !in settings.hiddenSections
                    TileRow(
                        title = stringResource(tab.title),
                        body = stringResource(section.description),
                        trailing = { RowSwitch(checked = shown) },
                        modifier =
                            Modifier.toggleable(value = shown, role = Role.Switch) { on ->
                                onUpdate {
                                    val hidden = it.hiddenSections
                                    it.copy(hiddenSections = if (on) hidden - section else hidden + section)
                                }
                            },
                    )
                }
            }
            SectionLabel(text = stringResource(R.string.appearance_colors))
            OptionsTile {
                ChoiceRow(
                    options = PanelTheme.entries,
                    selected = settings.panelTheme,
                    label = {
                        stringResource(
                            when (it) {
                                PanelTheme.Dark -> R.string.panel_theme_dark
                                PanelTheme.Black -> R.string.panel_theme_black
                                PanelTheme.Light -> R.string.panel_theme_light
                            },
                        )
                    },
                    onSelect = { theme -> onUpdate { it.copy(panelTheme = theme) } },
                )
                OpacitySlider(
                    label = stringResource(R.string.appearance_opacity),
                    value = panelOpacity,
                    range = MIN_PANEL_OPACITY..1f,
                    onValueChange = { panelOpacity = it },
                    onValueChangeFinished = { onUpdate { it.copy(panelOpacity = panelOpacity) } },
                )
                OpacitySlider(
                    label = stringResource(R.string.appearance_dim),
                    value = dim,
                    range = 0f..MAX_DIM,
                    onValueChange = { dim = it },
                    onValueChangeFinished = { onUpdate { it.copy(dim = dim) } },
                )
            }
            SectionLabel(text = stringResource(R.string.appearance_handle))
            Tile {
                Column(
                    modifier = Modifier.padding(Spacing.medium),
                    verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                ) {
                    HandleStylePicker(
                        selected = settings.handleStyle,
                        onSelect = { style -> onUpdate { it.copy(handleStyle = style) } },
                    )
                    ChoiceRow(
                        options = HandleSize.entries,
                        selected = settings.handleSize,
                        label = {
                            stringResource(
                                when (it) {
                                    HandleSize.Small -> R.string.size_small
                                    HandleSize.Medium -> R.string.size_medium
                                    HandleSize.Large -> R.string.size_large
                                },
                            )
                        },
                        onSelect = { size -> onUpdate { it.copy(handleSize = size) } },
                    )
                    AccentPicker(
                        selected = settings.accent,
                        onSelect = { accent -> onUpdate { it.copy(accent = accent) } },
                    )
                    OpacitySlider(
                        label = stringResource(R.string.appearance_opacity),
                        value = handleOpacity,
                        range = MIN_HANDLE_OPACITY..1f,
                        onValueChange = { handleOpacity = it },
                        onValueChangeFinished = { onUpdate { it.copy(handleOpacity = handleOpacity) } },
                    )
                }
            }
            SectionLabel(text = stringResource(R.string.appearance_position))
            OptionsTile {
                ChoiceRow(
                    options = listOf(false, true),
                    selected = settings.freePlacement,
                    label = { stringResource(if (it) R.string.position_free else R.string.position_edge) },
                    onSelect = { free ->
                        onUpdate { it.copy(freePlacement = free, floatingAt = it.floatingAt.takeIf { free }) }
                    },
                )
                Hint(if (settings.freePlacement) R.string.position_free_body else R.string.position_edge_body)
            }
            SectionLabel(text = stringResource(R.string.appearance_readout))
            Tile {
                TileRow(
                    title = stringResource(R.string.control_hud),
                    body = stringResource(R.string.appearance_hud_body),
                    trailing = { RowSwitch(checked = settings.showHud) },
                    modifier =
                        Modifier.toggleable(
                            value = settings.showHud,
                            role = Role.Switch,
                            onValueChange = { on -> onUpdate { it.copy(showHud = on) } },
                        ),
                )
            }
        }
    }
}

private val PanelSection.description: Int
    @StringRes get() =
        when (this) {
            PanelSection.Controls -> R.string.section_controls_body
            PanelSection.Stats -> R.string.section_stats_body
            PanelSection.Clipboard -> R.string.section_clipboard_body
        }

@Composable
private fun OptionsTile(content: @Composable ColumnScope.() -> Unit) {
    Tile {
        Column(
            modifier = Modifier.padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            content = content,
        )
    }
}

@Composable
private fun Option(
    @StringRes label: Int,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Text(text = stringResource(label), style = MaterialTheme.typography.bodyMedium)
        content()
    }
}

@Composable
private fun Hint(
    @StringRes text: Int,
) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ArcOptions(
    settings: SidebarSettings,
    onUpdate: ((SidebarSettings) -> SidebarSettings) -> Unit,
) {
    Option(R.string.arc_size) {
        ChoiceRow(
            options = ArcSize.entries,
            selected = settings.arcSize,
            label = {
                stringResource(
                    when (it) {
                        ArcSize.Compact -> R.string.arc_compact
                        ArcSize.Wide -> R.string.arc_wide
                    },
                )
            },
            onSelect = { size -> onUpdate { it.copy(arcSize = size) } },
        )
    }
    Option(R.string.arc_tiles) {
        ChoiceRow(
            options = listOf(false, true),
            selected = settings.arcTiles,
            label = { stringResource(if (it) R.string.arc_tiles_on else R.string.arc_tiles_off) },
            onSelect = { tiles -> onUpdate { it.copy(arcTiles = tiles) } },
        )
    }
    Option(R.string.arc_track) {
        ChoiceRow(
            options = ArcTrack.entries,
            selected = settings.arcTrack,
            label = {
                stringResource(
                    when (it) {
                        ArcTrack.None -> R.string.arc_track_none
                        ArcTrack.Dots -> R.string.arc_track_dots
                        ArcTrack.Band -> R.string.arc_track_band
                    },
                )
            },
            onSelect = { track -> onUpdate { it.copy(arcTrack = track) } },
        )
    }
    Option(R.string.arc_haptics) {
        ChoiceRow(
            options = listOf(false, true),
            selected = settings.arcHaptics,
            label = { stringResource(if (it) R.string.arc_haptics_on else R.string.arc_haptics_off) },
            onSelect = { haptics -> onUpdate { it.copy(arcHaptics = haptics) } },
        )
    }
    Option(R.string.arc_swipe) {
        ChoiceRow(
            options = listOf(false, true),
            selected = settings.arcSwipe,
            label = { stringResource(if (it) R.string.arc_swipe_on else R.string.arc_swipe_off) },
            onSelect = { swipe -> onUpdate { it.copy(arcSwipe = swipe) } },
        )
        Hint(R.string.arc_swipe_body)
    }
}

@Composable
private fun AccentPicker(
    selected: SidebarAccent,
    onSelect: (SidebarAccent) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
        SidebarAccent.entries.forEach { accent ->
            val isSelected = accent == selected
            val name =
                stringResource(
                    when (accent) {
                        SidebarAccent.Mono -> R.string.accent_mono
                        SidebarAccent.Red -> R.string.accent_red
                        SidebarAccent.Yellow -> R.string.accent_yellow
                        SidebarAccent.Green -> R.string.accent_green
                        SidebarAccent.Blue -> R.string.accent_blue
                    },
                )
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(Sizes.touchTarget)
                        .clip(CircleShape)
                        .border(
                            width = Sizes.selectedBorder,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = CircleShape,
                        ).selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(accent) })
                        .semantics { contentDescription = name },
            ) {
                Box(
                    Modifier
                        .size(Sizes.swatch)
                        .clip(CircleShape)
                        .background(Color(accent.argb))
                        .border(Sizes.divider, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun HandleStylePicker(
    selected: HandleStyle,
    onSelect: (HandleStyle) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        HandleStyle.entries.forEach { style ->
            val isSelected = style == selected
            val colors = MaterialTheme.colorScheme
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.small)
                        .border(
                            width = if (isSelected) Sizes.selectedBorder else Sizes.divider,
                            color = if (isSelected) colors.primary else colors.outlineVariant,
                            shape = MaterialTheme.shapes.small,
                        ).selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(style) })
                        .padding(vertical = Spacing.compact),
            ) {
                Box(
                    contentAlignment = Alignment.CenterEnd,
                    modifier =
                        Modifier
                            .size(width = 44.dp, height = 64.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(colors.outline),
                ) {
                    HandleDrawing(
                        settings = SidebarSettings(handleStyle = style, handleOpacity = 1f),
                        height = 52.dp,
                    )
                }
                Text(
                    text =
                        stringResource(
                            when (style) {
                                HandleStyle.Line -> R.string.handle_line
                                HandleStyle.Dots -> R.string.handle_dots
                                HandleStyle.Pill -> R.string.handle_pill
                                HandleStyle.Tab -> R.string.handle_tab
                            },
                        ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun OpacitySlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column {
        Row {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.stat_percent, (value * 100).toInt()),
                style = MaterialTheme.typography.numeric,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ValueSlider(
            label = label,
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = range,
        )
    }
}

/** Any lower and the handle is hard to find, or text in the panel hard to read. */
private const val MIN_HANDLE_OPACITY = 0.15f
private const val MIN_PANEL_OPACITY = 0.6f
private const val MAX_DIM = 0.7f
