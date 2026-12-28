package com.utilitytrail.app.feature.sidebar.key

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.CommandLine
import com.utilitytrail.app.core.designsystem.component.NumberedStep
import com.utilitytrail.app.core.designsystem.component.ScreenColumn
import com.utilitytrail.app.core.designsystem.component.SectionLabel
import com.utilitytrail.app.core.designsystem.component.Tile
import com.utilitytrail.app.core.designsystem.component.TileRow
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.feature.sidebar.fps.FrameRateAccess
import com.utilitytrail.app.feature.sidebar.fps.ShizukuStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SpaceProgress { Idle, Working, Failed }

@HiltViewModel
class EssentialSpaceViewModel
    @Inject
    constructor(
        private val space: EssentialSpace,
        private val access: OwnAccess,
        private val shizukuAccess: FrameRateAccess,
    ) : ViewModel() {
        val isStopped: StateFlow<Boolean?> = space.isStopped
        val isPaired: StateFlow<Boolean> = access.isPaired
        val step: StateFlow<PairingStep> = access.step
        val shizuku: StateFlow<ShizukuStatus> =
            shizukuAccess.setup
                .map { it.shizuku }
                .stateIn(viewModelScope, SharingStarted.Eagerly, shizukuAccess.setup.value.shizuku)
        val canPair: Boolean = access.isSupported
        val canChange: Boolean get() = space.canChange

        private val mutableProgress = MutableStateFlow(SpaceProgress.Idle)
        val progress: StateFlow<SpaceProgress> = mutableProgress.asStateFlow()

        fun refresh() {
            val isChanging = mutableProgress.value == SpaceProgress.Working || step.value.isActive
            // Also forgets the earlier state once everything is back, but not while it is about to be needed.
            if (isChanging) space.refresh() else space.finish(stopped = false)
            shizukuAccess.refresh()
        }

        fun command(stopped: Boolean): String = space.computerCommand(stopped)

        /** Returns false if only the Shizuku app can change the user's earlier answer. */
        fun requestShizuku(): Boolean = shizukuAccess.requestShizuku()

        fun pair(stopped: Boolean) {
            mutableProgress.value = SpaceProgress.Idle
            access.pairAndRun(space.commands(stopped))
        }

        fun cancelPairing() = access.cancel()

        fun removePairing() {
            viewModelScope.launch { access.forget() }
        }

        fun setStopped(stopped: Boolean) {
            if (mutableProgress.value == SpaceProgress.Working) return
            mutableProgress.value = SpaceProgress.Working
            viewModelScope.launch {
                mutableProgress.value = if (space.setStopped(stopped)) SpaceProgress.Idle else SpaceProgress.Failed
            }
        }
    }

@Composable
fun EssentialSpaceRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EssentialSpaceViewModel = hiltViewModel(),
) {
    val isStopped by viewModel.isStopped.collectAsStateWithLifecycle()
    val isPaired by viewModel.isPaired.collectAsStateWithLifecycle()
    val step by viewModel.step.collectAsStateWithLifecycle()
    val shizuku by viewModel.shizuku.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val stopped = isStopped == true
    val command = viewModel.command(!stopped)
    val openShizuku = { context.open(context.packageManager.getLaunchIntentForPackage(FrameRateAccess.SHIZUKU)) }
    val startPairing = {
        viewModel.pair(!stopped)
        context.open(wirelessDebuggingSettings(context))
    }
    val askThenPair =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answers ->
            if (answers.values.all { it }) startPairing()
        }

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    // Pairing ends while the settings are in front.
    LaunchedEffect(step) { viewModel.refresh() }

    EssentialSpaceScreen(
        state =
            EssentialSpaceState(
                isStopped = stopped,
                canPair = viewModel.canPair,
                isPaired = isPaired,
                step = step,
                shizuku = shizuku,
                progress = progress,
                command = command,
            ),
        actions =
            EssentialSpaceActions(
                setStopped = { on ->
                    if (viewModel.canChange) viewModel.setStopped(on) else askThenPair.launch(pairingPermissions())
                },
                startPairing = { askThenPair.launch(pairingPermissions()) },
                cancelPairing = viewModel::cancelPairing,
                removePairing = viewModel::removePairing,
                copyCommand = {
                    context
                        .getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText(null, command))
                },
                useShizuku = {
                    when (shizuku) {
                        ShizukuStatus.NotInstalled -> {
                            context.open(Intent(Intent.ACTION_VIEW, "https://shizuku.rikka.app/".toUri()))
                        }

                        ShizukuStatus.NotRunning -> {
                            openShizuku()
                        }

                        ShizukuStatus.NotAllowed -> {
                            if (!viewModel.requestShizuku()) openShizuku()
                        }

                        ShizukuStatus.Ready -> {}
                    }
                },
            ),
        onBack = onBack,
        modifier = modifier,
    )
}

/** The code goes into a notification, and Android 17 asks before an app may look for the phone's own announcement. */
private fun pairingPermissions(): Array<String> =
    buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT >= ANDROID_17) add("android.permission.ACCESS_LOCAL_NETWORK")
    }.toTypedArray()

/** Without the developer options, starts where the user turns them on. */
private fun wirelessDebuggingSettings(context: Context): Intent {
    val hasDeveloperOptions =
        Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
    if (!hasDeveloperOptions) return Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)
    val row = "toggle_adb_wireless"
    return Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        .putExtra(":settings:fragment_args_key", row)
        .putExtra(":settings:show_fragment_args", Bundle().apply { putString(":settings:fragment_args_key", row) })
}

private fun Context.open(intent: Intent?) {
    try {
        intent?.let(::startActivity)
    } catch (_: ActivityNotFoundException) {
        // Nothing on this device can show it.
    }
}

data class EssentialSpaceState(
    val isStopped: Boolean,
    /** Whether this phone and edition can pair with its own wireless debugging. */
    val canPair: Boolean = true,
    val isPaired: Boolean = false,
    val step: PairingStep = PairingStep.Idle,
    val shizuku: ShizukuStatus = ShizukuStatus.NotInstalled,
    val progress: SpaceProgress = SpaceProgress.Idle,
    val command: String = "",
) {
    val isPairing = step.isActive
    val isBusy = isPairing || progress == SpaceProgress.Working
    val needsPairing = canPair && !isPaired && shizuku != ShizukuStatus.Ready
}

class EssentialSpaceActions(
    val setStopped: (Boolean) -> Unit,
    val startPairing: () -> Unit,
    val cancelPairing: () -> Unit,
    val removePairing: () -> Unit,
    val copyCommand: () -> Unit,
    val useShizuku: () -> Unit,
)

@Composable
fun EssentialSpaceScreen(
    state: EssentialSpaceState,
    actions: EssentialSpaceActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showOtherWays by rememberSaveable { mutableStateOf(false) }
    AppScaffold(title = stringResource(R.string.space_title), onBack = onBack, modifier = modifier) { innerPadding ->
        ScreenColumn(innerPadding) {
            Tile {
                SwitchRow(
                    title = stringResource(R.string.space_stop_title),
                    body = stringResource(state.status),
                    checked = state.isStopped,
                    enabled = !state.isBusy,
                    onChange = actions.setStopped,
                )
            }
            Text(
                text = stringResource(R.string.space_about),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.compact),
            )
            if (state.needsPairing || state.isPairing) PairingTile(state, actions)
            if (state.isPaired) {
                Tile(modifier = Modifier.padding(top = Spacing.compact)) {
                    TileRow(
                        title = stringResource(R.string.pairing_remove),
                        body = stringResource(R.string.pairing_remove_body),
                        modifier =
                            Modifier.clickable(
                                enabled = !state.isBusy,
                                role = Role.Button,
                                onClick = actions.removePairing,
                            ),
                    )
                }
            }
            TextButton(onClick = { showOtherWays = !showOtherWays }) {
                Text(stringResource(if (showOtherWays) R.string.space_other_hide else R.string.space_other))
            }
            if (showOtherWays) OtherWays(state, actions)
        }
    }
}

private val EssentialSpaceState.status: Int
    get() =
        when {
            step == PairingStep.Working || progress == SpaceProgress.Working -> R.string.pairing_working
            step == PairingStep.WaitingForCode -> R.string.pairing_code_ready
            step == PairingStep.WaitingForDialog -> R.string.pairing_open_dialog
            step == PairingStep.WrongCode -> R.string.pairing_wrong_code
            step == PairingStep.Failed || progress == SpaceProgress.Failed -> R.string.space_failed
            isStopped -> R.string.space_row_stopped
            else -> R.string.space_on_body
        }

@Composable
private fun PairingTile(
    state: EssentialSpaceState,
    actions: EssentialSpaceActions,
) {
    SectionLabel(stringResource(R.string.pairing_title))
    Tile {
        TextBlock {
            Text(stringResource(R.string.pairing_body), style = MaterialTheme.typography.bodyMedium)
            NumberedStep(number = 1, text = stringResource(R.string.pairing_step_settings))
            NumberedStep(number = 2, text = stringResource(R.string.pairing_step_dialog))
            NumberedStep(number = 3, text = stringResource(R.string.pairing_step_code))
            if (state.isPairing) {
                OutlinedButton(onClick = actions.cancelPairing, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.pairing_cancel))
                }
            } else {
                Button(
                    onClick = actions.startPairing,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.pairing_start)) }
            }
        }
    }
}

@Composable
private fun OtherWays(
    state: EssentialSpaceState,
    actions: EssentialSpaceActions,
) {
    Tile {
        TextBlock {
            Text(stringResource(R.string.fps_shizuku), style = MaterialTheme.typography.titleMedium)
            Text(
                text =
                    stringResource(
                        when (state.shizuku) {
                            ShizukuStatus.NotInstalled -> R.string.space_shizuku_get
                            ShizukuStatus.NotRunning -> R.string.fps_not_running
                            ShizukuStatus.NotAllowed -> R.string.fps_not_allowed
                            ShizukuStatus.Ready -> R.string.space_shizuku_ready
                        },
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.shizuku != ShizukuStatus.Ready) {
                OutlinedButton(onClick = actions.useShizuku, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(
                            when (state.shizuku) {
                                ShizukuStatus.NotInstalled -> R.string.space_shizuku_button
                                ShizukuStatus.NotRunning -> R.string.fps_open
                                else -> R.string.permission_allow
                            },
                        ),
                    )
                }
            }
        }
    }
    Tile(modifier = Modifier.padding(top = Spacing.compact)) {
        TextBlock {
            Text(stringResource(R.string.space_computer), style = MaterialTheme.typography.titleMedium)
            NumberedStep(number = 1, text = stringResource(R.string.fps_step_debugging))
            NumberedStep(number = 2, text = stringResource(R.string.fps_step_command))
            CommandLine(command = state.command, onCopy = actions.copyCommand)
        }
    }
}

private const val ANDROID_17 = 37

@Composable
private fun TextBlock(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.compact),
    ) { content() }
}

@PreviewLightDark
@Composable
private fun EssentialSpaceScreenPreview() {
    UtilityTrailTheme {
        EssentialSpaceScreen(
            state = EssentialSpaceState(isStopped = false),
            actions = EssentialSpaceActions({}, {}, {}, {}, {}, {}),
            onBack = {},
        )
    }
}
