package com.utilitytrail.app.feature.sidebar.fps

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.LeadingIcon
import com.utilitytrail.app.core.designsystem.component.ScreenColumn
import com.utilitytrail.app.core.designsystem.component.SectionLabel
import com.utilitytrail.app.core.designsystem.component.Tile
import com.utilitytrail.app.core.designsystem.component.TileRow
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.designsystem.theme.numeric
import com.utilitytrail.app.core.designsystem.theme.numericSmall

@Composable
fun FrameRateRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FrameRateViewModel = hiltViewModel(),
) {
    val setup by viewModel.setup.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val command = stringResource(R.string.fps_command, context.packageName)

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    FrameRateScreen(
        setup = setup,
        command = command,
        onCopyCommand = {
            context
                .getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText(null, command))
        },
        onCheckAgain = viewModel::refresh,
        onAllowUsage = { context.open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
        onSetUpShizuku = {
            when (setup.shizuku) {
                ShizukuStatus.NotInstalled -> {
                    // Opens in the browser; this app has no internet access.
                    context.open(Intent(Intent.ACTION_VIEW, "https://shizuku.rikka.app/".toUri()))
                }

                ShizukuStatus.NotRunning -> {
                    context.openShizuku()
                }

                ShizukuStatus.NotAllowed -> {
                    if (!viewModel.requestShizuku()) context.openShizuku()
                }

                ShizukuStatus.Ready -> {}
            }
        },
        onBack = onBack,
        modifier = modifier,
    )
}

private fun Context.openShizuku() {
    packageManager.getLaunchIntentForPackage(FrameRateAccess.SHIZUKU)?.let(::open)
}

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Nothing on this device can show it.
    }
}

@Composable
fun FrameRateScreen(
    setup: FrameRateSetup,
    command: String,
    onCopyCommand: () -> Unit,
    onCheckAgain: () -> Unit,
    onAllowUsage: () -> Unit,
    onSetUpShizuku: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(title = stringResource(R.string.fps_title), onBack = onBack, modifier = modifier) { innerPadding ->
        ScreenColumn(innerPadding) {
            StatusTile(setup)
            SectionLabel(stringResource(R.string.fps_direct_title))
            DirectTile(
                status = setup.direct,
                command = command,
                onCopyCommand = onCopyCommand,
                onCheckAgain = onCheckAgain,
                onAllowUsage = onAllowUsage,
            )
            SectionLabel(stringResource(R.string.fps_shizuku_title))
            ShizukuTile(status = setup.shizuku, onSetUp = onSetUpShizuku)
        }
    }
}

@Composable
private fun StatusTile(setup: FrameRateSetup) {
    Tile {
        TileRow(
            title = stringResource(if (setup.source == null) R.string.fps_off else R.string.fps_on),
            body =
                stringResource(
                    when (setup.source) {
                        FrameRateSource.Direct -> R.string.fps_on_direct
                        FrameRateSource.Shizuku -> R.string.fps_on_shizuku
                        null -> R.string.fps_off_body
                    },
                ),
            leading = { LeadingIcon(R.drawable.ic_stats, highlighted = setup.source != null) },
        )
    }
}

@Composable
private fun DirectTile(
    status: DirectStatus,
    command: String,
    onCopyCommand: () -> Unit,
    onCheckAgain: () -> Unit,
    onAllowUsage: () -> Unit,
) {
    Tile {
        Column(
            modifier = Modifier.padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            when (status) {
                DirectStatus.NotGranted -> {
                    Text(stringResource(R.string.fps_direct_body), style = MaterialTheme.typography.bodyMedium)
                    Step(number = 1, text = stringResource(R.string.fps_step_debugging))
                    Step(number = 2, text = stringResource(R.string.fps_step_command))
                    Command(command = command, onCopy = onCopyCommand)
                    Button(onClick = onCheckAgain, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.fps_check))
                    }
                }

                DirectStatus.NeedsRestart -> {
                    Text(stringResource(R.string.fps_restart), style = MaterialTheme.typography.bodyMedium)
                }

                DirectStatus.NeedsUsageAccess -> {
                    Text(stringResource(R.string.fps_usage), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onAllowUsage, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.permission_allow))
                    }
                }

                DirectStatus.Ready -> {
                    Text(stringResource(R.string.fps_direct_ready), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(
                text = stringResource(R.string.fps_direct_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Step(
    number: Int,
    text: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.compact)) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.numeric,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Command(
    command: String,
    onCopy: () -> Unit,
) {
    var copied by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(start = Spacing.compact, top = Spacing.extraSmall, bottom = Spacing.extraSmall),
    ) {
        Text(
            text = command,
            style = MaterialTheme.typography.numericSmall,
            modifier = Modifier.weight(1f).padding(vertical = Spacing.small),
        )
        TextButton(
            onClick = {
                onCopy()
                copied = true
            },
        ) {
            Text(stringResource(if (copied) R.string.clips_copied else R.string.clips_copy))
        }
    }
}

@Composable
private fun ShizukuTile(
    status: ShizukuStatus,
    onSetUp: () -> Unit,
) {
    val ready = status == ShizukuStatus.Ready
    val (body, action) =
        when (status) {
            ShizukuStatus.NotInstalled -> R.string.fps_not_installed to R.string.fps_get
            ShizukuStatus.NotRunning -> R.string.fps_not_running to R.string.fps_open
            ShizukuStatus.NotAllowed -> R.string.fps_not_allowed to R.string.permission_allow
            ShizukuStatus.Ready -> R.string.fps_shizuku_ready to R.string.permission_allowed
        }
    Tile {
        TileRow(
            title = stringResource(R.string.fps_shizuku),
            body = stringResource(body),
            trailing = {
                Text(
                    text = stringResource(action),
                    style = MaterialTheme.typography.labelLarge,
                    color =
                        if (ready) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                )
            },
            modifier = Modifier.clickable(enabled = !ready, role = Role.Button, onClick = onSetUp),
        )
    }
}

@PreviewLightDark
@Composable
private fun FrameRateScreenPreview() {
    UtilityTrailTheme {
        FrameRateScreen(
            setup = FrameRateSetup(),
            command = "adb shell pm grant com.utilitytrail.app android.permission.DUMP",
            onCopyCommand = {},
            onCheckAgain = {},
            onAllowUsage = {},
            onSetUpShizuku = {},
            onBack = {},
        )
    }
}
