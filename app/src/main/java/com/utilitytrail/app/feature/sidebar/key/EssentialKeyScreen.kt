package com.utilitytrail.app.feature.sidebar.key

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.utilitytrail.app.R
import com.utilitytrail.app.core.data.AppsRepository
import com.utilitytrail.app.core.data.SidebarRepository
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.LeadingIcon
import com.utilitytrail.app.core.designsystem.component.RowChevron
import com.utilitytrail.app.core.designsystem.component.RowSwitch
import com.utilitytrail.app.core.designsystem.component.ScreenColumn
import com.utilitytrail.app.core.designsystem.component.SectionLabel
import com.utilitytrail.app.core.designsystem.component.Tile
import com.utilitytrail.app.core.designsystem.component.TileDivider
import com.utilitytrail.app.core.designsystem.component.TileRow
import com.utilitytrail.app.core.designsystem.component.ValueSlider
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.di.ApplicationScope
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.KeyGesture
import com.utilitytrail.app.core.model.KeyMap
import com.utilitytrail.app.core.model.KeyTask
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EssentialKeyViewModel
    @Inject
    constructor(
        private val repository: SidebarRepository,
        private val space: EssentialSpace,
        appsRepository: AppsRepository,
        essentialKey: EssentialKey,
        // Goes on if the user leaves the screen.
        @param:ApplicationScope private val scope: CoroutineScope,
    ) : ViewModel() {
        val isConnected: StateFlow<Boolean> = essentialKey.isConnected
        val heard: StateFlow<HeardGesture?> = essentialKey.heard
        val isSpaceStopped: StateFlow<Boolean?> = space.isStopped

        val apps: StateFlow<List<InstalledApp>> =
            flow { emit(appsRepository.installedApps()) }
                .stateIn(viewModelScope, SharingStarted.Lazily, initialValue = emptyList())

        fun refresh() = space.refresh()

        /** Turning the button off also gives it back to Essential Space, if it was stopped here. */
        fun setEnabled(on: Boolean) {
            update { it.copy(essentialKey = on) }
            if (!on && space.stoppedHere && space.canChange) {
                scope.launch { space.setStopped(false) }
            }
        }

        /** Null while loading. */
        val settings: StateFlow<SidebarSettings?> =
            repository.settings.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                initialValue = null,
            )

        fun update(transform: (SidebarSettings) -> SidebarSettings) {
            viewModelScope.launch { repository.update(transform) }
        }
    }

@Composable
fun EssentialKeyRoute(
    onBack: () -> Unit,
    onOpenEssentialSpace: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EssentialKeyViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isConnected by viewModel.isConnected.collectAsStateWithLifecycle()
    val heard by viewModel.heard.collectAsStateWithLifecycle()
    val isSpaceStopped by viewModel.isSpaceStopped.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    EssentialKeyScreen(
        settings = settings,
        isConnected = isConnected,
        heard = heard,
        isSpaceStopped = isSpaceStopped,
        apps = apps,
        actions =
            EssentialKeyActions(
                update = viewModel::update,
                setEnabled = viewModel::setEnabled,
                openAccessibility = { context.open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                openAppInfo = {
                    context.open(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            "package:${context.packageName}".toUri(),
                        ),
                    )
                },
                openEssentialSpace = onOpenEssentialSpace,
            ),
        onBack = onBack,
        modifier = modifier,
    )
}

class EssentialKeyActions(
    val update: ((SidebarSettings) -> SidebarSettings) -> Unit,
    val setEnabled: (Boolean) -> Unit,
    val openAccessibility: () -> Unit,
    val openAppInfo: () -> Unit,
    val openEssentialSpace: () -> Unit,
)

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Nothing on this device can show it.
    }
}

@Composable
fun EssentialKeyScreen(
    settings: SidebarSettings?,
    isConnected: Boolean,
    heard: HeardGesture?,
    /** Null on phones without it. */
    isSpaceStopped: Boolean?,
    apps: List<InstalledApp>,
    actions: EssentialKeyActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    findPlace: () -> KeyPlace = ::essentialKeyPlace,
) {
    var editing by remember { mutableStateOf<Editing?>(null) }
    AppScaffold(title = stringResource(R.string.key_title), onBack = onBack, modifier = modifier) { innerPadding ->
        if (settings == null) return@AppScaffold
        ScreenColumn(innerPadding) {
            Tile {
                SwitchRow(
                    title = stringResource(R.string.key_enable),
                    body = stringResource(R.string.key_enable_body),
                    checked = settings.essentialKey,
                    onChange = actions.setEnabled,
                )
            }
            if (!settings.essentialKey) {
                // Turning it off couldn't bring them back without a new pairing.
                if (isSpaceStopped == true) {
                    Tile(modifier = Modifier.padding(top = Spacing.compact)) {
                        SpaceRow(isStopped = true, onOpen = actions.openEssentialSpace)
                    }
                }
                return@ScreenColumn
            }
            // Which phone this is only matters from here on.
            val place = remember { findPlace() }
            if (!isConnected) AccessStep(actions.openAccessibility, actions.openAppInfo)
            SectionLabel(stringResource(R.string.key_your_button))
            KeyPicture(
                place = place.copy(height = settings.keyHeight ?: place.height),
                isListening = isConnected && settings.enabled,
                onlyInGames = !settings.showEverywhere,
                heard = heard,
            )

            if (isSpaceStopped == false) {
                // It gets in the way of the suggested setup, so say so before the choices.
                Tile(modifier = Modifier.padding(top = Spacing.compact)) {
                    SpaceRow(isStopped = false, onOpen = actions.openEssentialSpace)
                }
            }

            SectionLabel(stringResource(R.string.key_while_closed))
            GestureTile(settings.keyWhileClosed, apps) { editing = Editing(it, whileOpen = false) }
            SectionLabel(stringResource(R.string.key_while_open))
            GestureTile(settings.keyWhileOpen, apps) { editing = Editing(it, whileOpen = true) }
            Note(stringResource(R.string.key_note))
            val isCustom =
                settings.keyWhileClosed != KeyMap.WhileClosed || settings.keyWhileOpen != KeyMap.WhileOpen
            if (isCustom) {
                TextButton(
                    onClick = {
                        actions.update {
                            it.copy(keyWhileClosed = KeyMap.WhileClosed, keyWhileOpen = KeyMap.WhileOpen)
                        }
                    },
                ) { Text(stringResource(R.string.key_defaults)) }
            }

            SectionLabel(stringResource(R.string.key_more))
            Tile {
                if (isSpaceStopped == true) {
                    SpaceRow(isStopped = true, onOpen = actions.openEssentialSpace)
                    TileDivider()
                }
                val canHide = isConnected && settings.canHideHandle
                SwitchRow(
                    title = stringResource(R.string.key_hide_handle),
                    body =
                        stringResource(
                            if (canHide) R.string.key_hide_handle_body else R.string.key_hide_handle_waiting,
                        ),
                    checked = settings.hideHandle && canHide,
                    enabled = canHide,
                    onChange = { on -> actions.update { it.copy(hideHandle = on) } },
                )
            }

            SectionLabel(stringResource(R.string.key_place))
            PlaceTile(
                place = place,
                chosen = settings.keyHeight,
                onChoose = { height -> actions.update { it.copy(keyHeight = height) } },
            )
        }
    }
    val edited = editing
    if (settings != null && edited != null) {
        KeyActionPicker(
            gesture = edited.gesture,
            whileOpen = edited.whileOpen,
            current = (if (edited.whileOpen) settings.keyWhileOpen else settings.keyWhileClosed)[edited.gesture],
            apps = apps,
            onPick = { task ->
                actions.update { it.withKeyTask(edited, task) }
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

private data class Editing(
    val gesture: KeyGesture,
    val whileOpen: Boolean,
)

private fun SidebarSettings.withKeyTask(
    editing: Editing,
    task: KeyTask,
): SidebarSettings =
    if (editing.whileOpen) {
        copy(keyWhileOpen = keyWhileOpen.with(editing.gesture, task))
    } else {
        copy(keyWhileClosed = keyWhileClosed.with(editing.gesture, task))
    }

@Composable
private fun SpaceRow(
    isStopped: Boolean,
    onOpen: () -> Unit,
) {
    TileRow(
        title = stringResource(if (isStopped) R.string.space_title else R.string.space_stop_title),
        body = stringResource(if (isStopped) R.string.space_row_stopped else R.string.space_row_on),
        leading = { LeadingIcon(R.drawable.ic_nothing, highlighted = !isStopped) },
        trailing = { RowChevron() },
        modifier = Modifier.clickable(role = Role.Button, onClick = onOpen),
    )
}

/** Every way to press the button, and what it does. */
@Composable
private fun GestureTile(
    map: KeyMap,
    apps: List<InstalledApp>,
    onEdit: (KeyGesture) -> Unit,
) {
    Tile {
        KeyGesture.entries.forEachIndexed { index, gesture ->
            if (index > 0) TileDivider()
            val task = map[gesture]
            val app = apps.find { it.packageName == task.app }?.label
            TileRow(
                title = stringResource(gesture.label),
                body = app?.let { stringResource(R.string.key_opens_app, it) } ?: stringResource(task.action.label),
                leading = { GestureMark(gesture, isUsed = map.isUsed(gesture)) },
                trailing = { RowChevron() },
                modifier = Modifier.clickable(role = Role.Button) { onEdit(gesture) },
            )
        }
    }
}

/** Says what the access is for before sending the user to turn it on. */
@Composable
private fun AccessStep(
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    SectionLabel(stringResource(R.string.key_access))
    Tile {
        Column(
            modifier = Modifier.padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.compact),
        ) {
            Text(stringResource(R.string.key_access_body), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onOpenAccessibility, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.key_access_open))
            }
            Text(
                text = stringResource(R.string.key_access_restricted),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onOpenAppInfo, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.key_access_app_info))
            }
        }
    }
}

@Composable
private fun PlaceTile(
    place: KeyPlace,
    chosen: Float?,
    onChoose: (Float?) -> Unit,
) {
    // Follows the finger here and is stored once it lifts.
    var height by remember(chosen, place) { mutableFloatStateOf(chosen ?: place.height) }
    val side =
        stringResource(if (place.side == SidebarSide.Left) R.string.key_place_left else R.string.key_place_right)
    Tile {
        Column(modifier = Modifier.padding(Spacing.medium)) {
            Text(
                text = stringResource(R.string.key_place_phone, place.phone, side),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text =
                    stringResource(if (place.isMeasured) R.string.key_place_measured else R.string.key_place_guessed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ValueSlider(
                label = stringResource(R.string.key_place),
                value = height,
                onValueChange = { height = it },
                onValueChangeFinished = { onChoose(height) },
            )
            if (chosen != null) {
                TextButton(onClick = { onChoose(null) }) { Text(stringResource(R.string.key_place_reset)) }
            }
        }
    }
}

@Composable
internal fun SwitchRow(
    title: String,
    body: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    TileRow(
        title = title,
        body = body,
        trailing = { RowSwitch(checked = checked, enabled = enabled) },
        modifier = Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
    )
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(Spacing.medium),
    )
}

@PreviewLightDark
@Composable
private fun EssentialKeyScreenPreview() {
    UtilityTrailTheme {
        EssentialKeyScreen(
            settings = SidebarSettings(enabled = true, essentialKey = true),
            isConnected = true,
            heard = null,
            isSpaceStopped = false,
            apps = emptyList(),
            actions = EssentialKeyActions({}, {}, {}, {}, {}),
            onBack = {},
            findPlace = { essentialKeyPlace("A024") },
        )
    }
}
