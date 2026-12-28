package com.utilitytrail.app.feature.sidebar.overlay.panel

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.ActionChip
import com.utilitytrail.app.core.designsystem.component.CONTROL_OPACITY
import com.utilitytrail.app.core.designsystem.component.LevelSlider
import com.utilitytrail.app.core.designsystem.component.ToggleChip
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing

@Composable
internal fun ControlsTab(
    state: PanelState,
    actions: PanelActions,
) {
    val controls = state.controls
    val device = actions.controls
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.compact),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                LevelSlider(
                    icon = R.drawable.ic_volume,
                    label = stringResource(R.string.control_volume),
                    value = controls.volume,
                    onValueChange = device::setVolume,
                    active = !controls.muted,
                    modifier = Modifier.weight(1f),
                )
                ToggleChip(
                    label = stringResource(R.string.control_mute),
                    on = controls.muted,
                    onChange = device::setMuted,
                    modifier = Modifier.width(SideChipWidth),
                )
            }
            if (controls.canSetBrightness) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    LevelSlider(
                        icon = R.drawable.ic_brightness,
                        label = stringResource(R.string.control_brightness),
                        value = controls.brightness,
                        onValueChange = device::setBrightness,
                        modifier = Modifier.weight(1f),
                    )
                    ToggleChip(
                        label = stringResource(R.string.control_auto),
                        description = stringResource(R.string.control_brightness_auto),
                        on = controls.autoBrightness,
                        onChange = device::setAutoBrightness,
                        modifier = Modifier.width(SideChipWidth),
                    )
                }
            } else {
                ActionChip(
                    icon = R.drawable.ic_brightness,
                    label = stringResource(R.string.control_brightness_allow),
                    onClick = {
                        actions.close()
                        device.requestBrightnessAccess()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Toggles(state = state, actions = actions)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            MusicButtons(onKey = device::sendMediaKey, modifier = Modifier.weight(1f))
            if (device.hasNetworkPanel) {
                ActionChip(
                    icon = R.drawable.ic_network,
                    label = stringResource(R.string.control_network),
                    showLabel = false,
                    onClick = {
                        actions.close()
                        device.openNetworkPanel()
                    },
                    modifier = Modifier.width(SideChipWidth),
                )
            }
        }
    }
}

@Composable
private fun Toggles(
    state: PanelState,
    actions: PanelActions,
) {
    val controls = state.controls
    val device = actions.controls
    val chips =
        buildList<@Composable RowScope.() -> Unit> {
            add {
                ToggleChip(
                    icon = R.drawable.ic_stats,
                    label = stringResource(R.string.control_hud_short),
                    description = stringResource(R.string.control_hud),
                    on = state.settings.showHud,
                    onChange = actions.setHud,
                    modifier = Modifier.weight(1f),
                )
            }
            add {
                ToggleChip(
                    icon = R.drawable.ic_timer,
                    label = controls.timerStartedAt?.let { elapsedTime(it) } ?: stringResource(R.string.control_timer),
                    description = stringResource(R.string.control_timer),
                    on = controls.timerStartedAt != null,
                    onChange = device::setTimer,
                    modifier = Modifier.weight(1f),
                )
            }
            add {
                ToggleChip(
                    icon = R.drawable.ic_awake,
                    label = stringResource(R.string.control_awake_short),
                    description = stringResource(R.string.control_awake),
                    on = controls.keepAwake,
                    onChange = device::setKeepAwake,
                    modifier = Modifier.weight(1f),
                )
            }
            add {
                ToggleChip(
                    icon = R.drawable.ic_do_not_disturb,
                    label = stringResource(R.string.control_dnd_short),
                    description = stringResource(R.string.control_dnd),
                    on = controls.doNotDisturb,
                    onChange = device::setDoNotDisturb,
                    modifier = Modifier.weight(1f),
                )
            }
            add {
                ToggleChip(
                    icon = R.drawable.ic_rotation,
                    label = stringResource(R.string.control_rotation_short),
                    description = stringResource(R.string.control_rotation),
                    on = controls.rotationLocked,
                    onChange = device::setRotationLocked,
                    modifier = Modifier.weight(1f),
                )
            }
            if (controls.hasFlashlight) {
                add {
                    ToggleChip(
                        icon = R.drawable.ic_flashlight,
                        label = stringResource(R.string.control_flashlight_short),
                        description = stringResource(R.string.control_flashlight),
                        on = controls.flashlight,
                        onChange = device::setFlashlight,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    // Equal widths keep every control in the same place, so it can be hit without looking.
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        chips.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) { pair.forEach { chip -> chip() } }
        }
    }
}

@Composable
private fun MusicButtons(
    onKey: (keyCode: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttons =
        listOf(
            Triple(R.drawable.ic_previous, R.string.control_previous, KeyEvent.KEYCODE_MEDIA_PREVIOUS),
            Triple(R.drawable.ic_play_pause, R.string.control_play_pause, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE),
            Triple(R.drawable.ic_next, R.string.control_next, KeyEvent.KEYCODE_MEDIA_NEXT),
        )
    Row(
        modifier =
            modifier
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = CONTROL_OPACITY)),
    ) {
        buttons.forEach { (icon, label, key) ->
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .weight(1f)
                        .height(Sizes.control)
                        .clickable(role = Role.Button, onClick = { onKey(key) }),
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = stringResource(label),
                    modifier = Modifier.size(Sizes.icon),
                )
            }
        }
    }
}

private val SideChipWidth = 60.dp
