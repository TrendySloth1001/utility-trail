package com.utilitytrail.app.feature.sidebar.key

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppIcon
import com.utilitytrail.app.core.designsystem.component.LeadingIcon
import com.utilitytrail.app.core.designsystem.component.SearchField
import com.utilitytrail.app.core.designsystem.component.TileRow
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.KeyAction
import com.utilitytrail.app.core.model.KeyGesture
import com.utilitytrail.app.core.model.KeyTask

@get:StringRes
internal val KeyGesture.label: Int
    get() =
        when (this) {
            KeyGesture.Press -> R.string.key_press
            KeyGesture.PressTwice -> R.string.key_press_twice
            KeyGesture.PressThrice -> R.string.key_press_thrice
            KeyGesture.Hold -> R.string.key_hold
        }

@get:StringRes
internal val KeyAction.label: Int
    get() =
        when (this) {
            KeyAction.None -> R.string.key_do_nothing
            KeyAction.OpenSidebar -> R.string.key_do_open_sidebar
            KeyAction.NextApp -> R.string.key_do_next_app
            KeyAction.PreviousApp -> R.string.key_do_previous_app
            KeyAction.OpenSelected -> R.string.key_do_open_selected
            KeyAction.CloseSidebar -> R.string.key_do_close_sidebar
            KeyAction.OpenApp -> R.string.key_do_open_app
            KeyAction.Screenshot -> R.string.key_do_screenshot
            KeyAction.Flashlight -> R.string.control_flashlight
            KeyAction.PlayPause -> R.string.control_play_pause
            KeyAction.NextTrack -> R.string.control_next
            KeyAction.PreviousTrack -> R.string.control_previous
            KeyAction.Mute -> R.string.control_mute
            KeyAction.DoNotDisturb -> R.string.control_dnd
            KeyAction.Stats -> R.string.control_hud
            KeyAction.Notifications -> R.string.key_do_notifications
            KeyAction.QuickSettings -> R.string.key_do_quick_settings
            KeyAction.LockScreen -> R.string.key_do_lock_screen
        }

@get:DrawableRes
internal val KeyAction.icon: Int
    get() =
        when (this) {
            KeyAction.None -> R.drawable.ic_nothing
            KeyAction.OpenSidebar -> R.drawable.ic_sidebar
            KeyAction.NextApp -> R.drawable.ic_next
            KeyAction.PreviousApp -> R.drawable.ic_previous
            KeyAction.OpenSelected -> R.drawable.ic_check
            KeyAction.CloseSidebar -> R.drawable.ic_close
            KeyAction.OpenApp -> R.drawable.ic_open_app
            KeyAction.Screenshot -> R.drawable.ic_screenshot
            KeyAction.Flashlight -> R.drawable.ic_flashlight
            KeyAction.PlayPause -> R.drawable.ic_play_pause
            KeyAction.NextTrack -> R.drawable.ic_next
            KeyAction.PreviousTrack -> R.drawable.ic_previous
            KeyAction.Mute -> R.drawable.ic_volume
            KeyAction.DoNotDisturb -> R.drawable.ic_do_not_disturb
            KeyAction.Stats -> R.drawable.ic_stats
            KeyAction.Notifications -> R.drawable.ic_notifications
            KeyAction.QuickSettings -> R.drawable.ic_settings
            KeyAction.LockScreen -> R.drawable.ic_lock
        }

/** Lists what the key can do. Opening an app leads on to a list of apps. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KeyActionPicker(
    gesture: KeyGesture,
    whileOpen: Boolean,
    current: KeyTask,
    apps: List<InstalledApp>,
    onPick: (KeyTask) -> Unit,
    onDismiss: () -> Unit,
) {
    var choosesApp by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        if (choosesApp) {
            AppList(apps = apps, current = current.app, onPick = { onPick(KeyTask(KeyAction.OpenApp, it)) })
        } else {
            KeyActionList(
                gesture = gesture,
                whileOpen = whileOpen,
                current = current.action,
                onPick = { if (it == KeyAction.OpenApp) choosesApp = true else onPick(KeyTask(it)) },
            )
        }
    }
}

@Composable
internal fun KeyActionList(
    gesture: KeyGesture,
    whileOpen: Boolean,
    current: KeyAction,
    onPick: (KeyAction) -> Unit,
) {
    val actions = remember(whileOpen) { KeyAction.entries.filter { if (whileOpen) it.whileOpen else it.whileClosed } }
    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.large)) {
        item { SheetTitle(stringResource(gesture.label)) }
        items(actions, key = { it.key }) { action ->
            val isCurrent = action == current
            TileRow(
                title = stringResource(action.label),
                leading = { LeadingIcon(action.icon, highlighted = isCurrent) },
                trailing = {
                    if (isCurrent) Icon(painter = painterResource(R.drawable.ic_check), contentDescription = null)
                },
                modifier =
                    Modifier.selectable(selected = isCurrent, role = Role.RadioButton, onClick = { onPick(action) }),
            )
        }
    }
}

@Composable
private fun AppList(
    apps: List<InstalledApp>,
    current: String?,
    onPick: (packageName: String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val found = apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    Column {
        SheetTitle(stringResource(R.string.key_choose_app))
        SearchField(
            query = query,
            onQueryChange = { query = it },
            hint = stringResource(R.string.search_apps),
            modifier = Modifier.padding(horizontal = Spacing.medium),
        )
        LazyColumn(contentPadding = PaddingValues(vertical = Spacing.small)) {
            items(found, key = { it.packageName }) { app ->
                TileRow(
                    title = app.label,
                    leading = { AppIcon(app.packageName, modifier = Modifier.size(Sizes.appIconSmall)) },
                    trailing = {
                        if (app.packageName == current) {
                            Icon(painter = painterResource(R.drawable.ic_check), contentDescription = null)
                        }
                    },
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(role = Role.Button) { onPick(app.packageName) },
                )
            }
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.large, vertical = Spacing.small),
    )
}
