package com.utilitytrail.app.feature.update

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.utilitytrail.app.BuildConfig
import com.utilitytrail.app.R
import com.utilitytrail.app.core.data.SettingsRepository
import com.utilitytrail.app.core.data.SidebarRepository
import com.utilitytrail.app.core.designsystem.component.AppBadge
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.UpdateMode
import com.utilitytrail.app.core.update.AppUpdater
import com.utilitytrail.app.core.update.isNewerThan
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Something about updates worth telling while the app is open. */
sealed interface UpdateNotice {
    data class NewVersion(
        val version: String,
    ) : UpdateNotice

    /** Asks once whether the app may look for updates. */
    data object AskToCheck : UpdateNotice
}

internal fun AppSettings.updateNotice(
    isSetUp: Boolean,
    installedVersion: String = BuildConfig.VERSION_NAME,
): UpdateNotice? {
    val newer = latestVersion?.takeIf { it.isNewerThan(installedVersion) && it != dismissedVersion }
    return when {
        newer != null -> UpdateNotice.NewVersion(newer)

        // Setting up the sidebar comes first.
        updateMode == null && isSetUp -> UpdateNotice.AskToCheck

        else -> null
    }
}

@HiltViewModel
class UpdateNoticeViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
        sidebarRepository: SidebarRepository,
        private val updater: AppUpdater,
    ) : ViewModel() {
        val notice: StateFlow<UpdateNotice?> =
            combine(settingsRepository.settings, sidebarRepository.settings) { settings, sidebar ->
                settings.updateNotice(isSetUp = sidebar.enabled).takeIf { BuildConfig.SELF_UPDATE }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), initialValue = null)

        fun dismiss(version: String) {
            viewModelScope.launch { settingsRepository.dismissVersion(version) }
        }

        fun choose(mode: UpdateMode) {
            viewModelScope.launch {
                settingsRepository.setUpdateMode(mode)
                updater.checkIfDue()
            }
        }
    }

/** Slides in over the bottom of the screen and stays until the user answers or closes it. */
@Composable
fun UpdateNoticeHost(
    notice: UpdateNotice?,
    onOpen: () -> Unit,
    onDismiss: (version: String) -> Unit,
    onChoose: (UpdateMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = notice,
        transitionSpec = {
            (slideInVertically { it } + fadeIn())
                .togetherWith(slideOutVertically { it } + fadeOut())
                .using(SizeTransform(clip = false))
        },
        contentAlignment = Alignment.BottomCenter,
        label = "notice",
        modifier = modifier,
    ) { shown ->
        when (shown) {
            null -> {}

            is UpdateNotice.NewVersion -> {
                NoticeCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.compact),
                        modifier =
                            Modifier
                                .clickable(role = Role.Button, onClick = onOpen)
                                .padding(start = Spacing.medium, top = Spacing.compact, bottom = Spacing.compact),
                    ) {
                        NoticeText(
                            title = stringResource(R.string.update_available, shown.version),
                            body = stringResource(R.string.update_card_body),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onDismiss(shown.version) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.notice_close),
                                modifier = Modifier.size(Sizes.icon),
                            )
                        }
                    }
                }
            }

            UpdateNotice.AskToCheck -> {
                NoticeCard {
                    Column(modifier = Modifier.padding(Spacing.medium)) {
                        NoticeText(
                            title = stringResource(R.string.notice_ask),
                            body = stringResource(R.string.notice_ask_body),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.End),
                            modifier = Modifier.fillMaxWidth().padding(top = Spacing.compact),
                        ) {
                            TextButton(onClick = { onChoose(UpdateMode.OnRequest) }) {
                                Text(stringResource(R.string.notice_no))
                            }
                            Button(onClick = { onChoose(UpdateMode.Daily) }) {
                                Text(stringResource(R.string.notice_yes))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeCard(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(Sizes.divider, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = Spacing.small,
        modifier =
            Modifier
                .navigationBarsPadding()
                .padding(Spacing.medium)
                .widthIn(max = Sizes.contentMaxWidth)
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        content = content,
    )
}

@Composable
private fun NoticeText(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.compact),
        modifier = modifier,
    ) {
        AppBadge(size = Sizes.appIconSmall)
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
