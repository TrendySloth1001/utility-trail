package com.utilitytrail.app.feature.update

import android.content.Intent
import android.provider.Settings
import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.utilitytrail.app.BuildConfig
import com.utilitytrail.app.R
import com.utilitytrail.app.core.LATEST_RELEASE_URL
import com.utilitytrail.app.core.designsystem.component.AppBadge
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.ChoiceRow
import com.utilitytrail.app.core.designsystem.component.ScreenColumn
import com.utilitytrail.app.core.designsystem.component.SectionLabel
import com.utilitytrail.app.core.designsystem.component.Tile
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.designsystem.theme.numeric
import com.utilitytrail.app.core.designsystem.theme.wordmark
import com.utilitytrail.app.core.model.UpdateMode
import com.utilitytrail.app.core.openInBrowser
import com.utilitytrail.app.core.update.Release
import com.utilitytrail.app.core.update.UpdateProblem
import com.utilitytrail.app.core.update.UpdateState
import com.utilitytrail.app.core.update.readableNotes

@Composable
fun UpdateRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UpdateViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val canInstall by viewModel.canInstall.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    UpdateScreen(
        state = state,
        canInstall = canInstall,
        mode = mode,
        actions =
            UpdateActions(
                check = viewModel::check,
                download = viewModel::download,
                cancel = viewModel::cancel,
                install = viewModel::install,
                allow = {
                    viewModel.onAskForAccess()
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri()),
                    )
                },
                openPage = context::openInBrowser,
                setMode = viewModel::setMode,
            ),
        onBack = onBack,
        modifier = modifier,
    )
}

class UpdateActions(
    val check: () -> Unit,
    val download: (Release) -> Unit,
    val cancel: () -> Unit,
    val install: () -> Unit,
    /** Opens the system screen that lets this app install updates. */
    val allow: () -> Unit,
    val openPage: (url: String) -> Unit,
    val setMode: (UpdateMode) -> Unit,
)

@Composable
fun UpdateScreen(
    state: UpdateState,
    canInstall: Boolean,
    /** Null while loading. */
    mode: UpdateMode?,
    actions: UpdateActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    installedVersion: String = BuildConfig.VERSION_NAME,
    /** A test build has another app ID, so a release can't replace it. */
    isTestBuild: Boolean = BuildConfig.DEBUG,
) {
    AppScaffold(title = stringResource(R.string.update_title), onBack = onBack, modifier = modifier) { innerPadding ->
        if (mode == null) return@AppScaffold
        ScreenColumn(innerPadding) {
            AppHeader(installedVersion = installedVersion, newVersion = state.release?.version)
            Tile {
                if (mode == UpdateMode.Offline) {
                    OfflineSteps(onOpenPage = { actions.openPage(LATEST_RELEASE_URL) })
                } else {
                    // Animates between steps, but not for every bit of progress.
                    AnimatedContent(targetState = state, contentKey = { it::class }, label = "update") { shown ->
                        StepColumn {
                            Status(shown, canInstall, isTestBuild)
                            Steps(shown, canInstall, isTestBuild, actions)
                        }
                    }
                }
            }
            val notes = state.release?.let { readableNotes(it.notes) }.orEmpty()
            if (notes.isNotEmpty()) {
                SectionLabel(stringResource(R.string.update_notes))
                Tile {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(Spacing.compact),
                        modifier = Modifier.padding(Spacing.medium),
                    ) {
                        notes.forEach { line ->
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.compact)) {
                                Text(
                                    text = "•",
                                    color = MaterialTheme.colorScheme.tertiary,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(text = line, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            SectionLabel(stringResource(R.string.update_mode))
            ChoiceRow(
                options = UpdateMode.entries,
                selected = mode,
                label = {
                    stringResource(
                        when (it) {
                            UpdateMode.Daily -> R.string.update_mode_daily
                            UpdateMode.OnRequest -> R.string.update_mode_request
                            UpdateMode.Offline -> R.string.update_mode_offline
                        },
                    )
                },
                onSelect = actions.setMode,
            )
            Text(
                text =
                    stringResource(
                        when (mode) {
                            UpdateMode.Daily -> R.string.update_mode_daily_body
                            UpdateMode.OnRequest -> R.string.update_mode_request_body
                            UpdateMode.Offline -> R.string.update_mode_offline_body
                        },
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(Spacing.medium),
            )
        }
    }
}

/** The app's own icon and name, and which version it goes from and to. */
@Composable
private fun AppHeader(
    installedVersion: String,
    newVersion: String?,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.medium, bottom = Spacing.large),
    ) {
        AppBadge(size = Sizes.headerIcon)
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.wordmark,
            modifier = Modifier.padding(top = Spacing.medium, bottom = Spacing.extraSmall),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Text(
                text = installedVersion,
                style = MaterialTheme.typography.numeric,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (newVersion != null) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(Sizes.chipIcon),
                )
                Text(text = newVersion, style = MaterialTheme.typography.numeric)
            }
        }
    }
}

@Composable
private fun StepColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = Modifier.fillMaxWidth().padding(Spacing.large),
        content = content,
    )
}

/** The app makes no connection here, so it can't tell whether there is something new. */
@Composable
private fun OfflineSteps(onOpenPage: () -> Unit) {
    StepColumn {
        Text(text = stringResource(R.string.update_offline_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(R.string.update_offline_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onOpenPage, modifier = Modifier.fillMaxWidth().padding(top = Spacing.small)) {
            Text(stringResource(R.string.update_open_browser))
        }
    }
}

/** For anyone who doesn't want this app to install anything. The browser downloads the same file. */
@Composable
private fun BrowserInstead(onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(
            painter = painterResource(R.drawable.ic_open_link),
            contentDescription = null,
            modifier = Modifier.padding(end = Spacing.small).size(Sizes.chipIcon),
        )
        Text(stringResource(R.string.update_in_browser))
    }
}

/** One large line that says where things stand, and one below it with the details. */
@Composable
private fun Status(
    state: UpdateState,
    canInstall: Boolean,
    isTestBuild: Boolean,
) {
    val context = LocalContext.current
    val size = { bytes: Long -> Formatter.formatShortFileSize(context, bytes) }
    val title: String
    val body: String
    when (state) {
        UpdateState.Idle, UpdateState.Checking -> {
            title = stringResource(R.string.update_checking)
            body = stringResource(R.string.update_checking_body)
        }

        UpdateState.UpToDate -> {
            title = stringResource(R.string.update_none)
            body = stringResource(R.string.update_none_body)
        }

        is UpdateState.Available -> {
            title = stringResource(R.string.update_available, state.release.version)
            body =
                if (isTestBuild) {
                    stringResource(R.string.update_test_build)
                } else {
                    stringResource(R.string.update_available_body, size(state.release.apkBytes))
                }
        }

        is UpdateState.Downloading -> {
            title =
                if (state.bytes == 0L) {
                    stringResource(R.string.update_starting)
                } else {
                    stringResource(R.string.stat_percent, (state.progress * 100).toInt())
                }
            body = stringResource(R.string.update_downloading, size(state.bytes), size(state.release.apkBytes))
        }

        is UpdateState.Ready -> {
            title = stringResource(if (canInstall) R.string.update_ready else R.string.update_allow_title)
            body = stringResource(if (canInstall) R.string.update_ready_body else R.string.update_allow_body)
        }

        is UpdateState.Installing -> {
            title = stringResource(R.string.update_installing)
            body = stringResource(R.string.update_installing_body)
        }

        is UpdateState.Failed -> {
            title = stringResource(R.string.update_failed)
            body =
                stringResource(
                    when (state.problem) {
                        UpdateProblem.Offline -> R.string.update_offline
                        UpdateProblem.NoRelease -> R.string.update_no_release
                        UpdateProblem.Damaged -> R.string.update_damaged
                        UpdateProblem.NotInstalled -> R.string.update_not_installed
                    },
                )
        }
    }
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        // Progress would be read out over and over.
        modifier =
            Modifier.semantics {
                if (state !is UpdateState.Downloading) liveRegion = LiveRegionMode.Polite
            },
    )
    Text(text = body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The one thing to do next. */
@Composable
private fun Steps(
    state: UpdateState,
    canInstall: Boolean,
    isTestBuild: Boolean,
    actions: UpdateActions,
) {
    val wide = Modifier.fillMaxWidth().padding(top = Spacing.small)
    when (state) {
        UpdateState.Idle, UpdateState.Checking, is UpdateState.Installing -> {
            LinearProgressIndicator(modifier = wide)
        }

        UpdateState.UpToDate -> {
            OutlinedButton(onClick = actions.check, modifier = wide) { Text(stringResource(R.string.update_again)) }
        }

        is UpdateState.Available -> {
            if (isTestBuild) {
                Button(onClick = { actions.openPage(state.release.page) }, modifier = wide) {
                    Text(stringResource(R.string.update_open_page))
                }
            } else {
                Button(onClick = { actions.download(state.release) }, modifier = wide) {
                    Text(stringResource(R.string.update_now))
                }
                BrowserInstead { actions.openPage(state.release.apkUrl) }
            }
        }

        is UpdateState.Downloading -> {
            val progress by animateFloatAsState(targetValue = state.progress, label = "progress")
            // GitHub can take a few seconds to start sending.
            if (state.bytes == 0L) {
                LinearProgressIndicator(modifier = wide)
            } else {
                LinearProgressIndicator(progress = { progress }, modifier = wide)
            }
            OutlinedButton(onClick = actions.cancel, modifier = wide) { Text(stringResource(R.string.update_cancel)) }
        }

        is UpdateState.Ready -> {
            Button(onClick = if (canInstall) actions.install else actions.allow, modifier = wide) {
                Text(stringResource(if (canInstall) R.string.update_install else R.string.permission_allow))
            }
            if (!canInstall) BrowserInstead { actions.openPage(state.release.apkUrl) }
        }

        is UpdateState.Failed -> {
            Button(
                onClick = { state.release?.let(actions.download) ?: actions.check() },
                modifier = wide,
            ) { Text(stringResource(R.string.update_retry)) }
            BrowserInstead { actions.openPage(state.release?.apkUrl ?: LATEST_RELEASE_URL) }
        }
    }
}

private val UpdateState.Downloading.progress: Float
    get() = if (release.apkBytes <= 0) 0f else (bytes.toFloat() / release.apkBytes).coerceIn(0f, 1f)

private val UpdateState.release: Release?
    get() =
        when (this) {
            is UpdateState.Available -> release
            is UpdateState.Downloading -> release
            is UpdateState.Ready -> release
            is UpdateState.Installing -> release
            is UpdateState.Failed -> release
            UpdateState.Idle, UpdateState.Checking, UpdateState.UpToDate -> null
        }

@PreviewLightDark
@Composable
private fun UpdateScreenPreview() {
    val release = Release("0.4.0", "- A drawer that follows your finger", "", "", 2_100_000, "")
    UtilityTrailTheme {
        UpdateScreen(
            state = UpdateState.Available(release),
            canInstall = true,
            mode = UpdateMode.OnRequest,
            actions = UpdateActions({}, {}, {}, {}, {}, {}, {}),
            onBack = {},
            isTestBuild = false,
        )
    }
}
