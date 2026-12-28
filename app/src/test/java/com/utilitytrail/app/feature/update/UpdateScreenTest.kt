package com.utilitytrail.app.feature.update

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.LATEST_RELEASE_URL
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.UpdateMode
import com.utilitytrail.app.core.update.Release
import com.utilitytrail.app.core.update.UpdateProblem
import com.utilitytrail.app.core.update.UpdateState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val release = Release("0.4.0", "- A new drawer", "https://page", "https://apk", 2_000_000, "")
    private val state = mutableStateOf<UpdateState>(UpdateState.Available(release))
    private val canInstall = mutableStateOf(false)
    private val mode = mutableStateOf(UpdateMode.OnRequest)
    private val done = mutableListOf<String>()

    @Test
    fun `leads through an update one step at a time`() {
        show()
        composeRule.onNodeWithText("Version 0.4.0 is here").assertIsDisplayed()
        composeRule.onNodeWithText("A new drawer").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Update now").performScrollTo().performClick()

        state.value = UpdateState.Downloading(release, bytes = 1_000_000)
        composeRule.onNodeWithText("50%").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()

        state.value = UpdateState.Ready(release)
        composeRule.onNodeWithText("Allow").performClick()
        canInstall.value = true
        composeRule.onNodeWithText("Install").performClick()

        assertThat(done).containsExactly("download", "cancel", "allow", "install").inOrder()
    }

    @Test
    fun `tries the step again that failed`() {
        state.value = UpdateState.Failed(UpdateProblem.Offline)
        show()
        composeRule.onNodeWithText("Try again").performClick()

        state.value = UpdateState.Failed(UpdateProblem.Damaged, release)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Try again").performClick()

        assertThat(done).containsExactly("check", "download").inOrder()
    }

    @Test
    fun `sends a test build to the release page`() {
        show(isTestBuild = true)

        composeRule.onNodeWithText("Open on GitHub").performClick()

        assertThat(done).containsExactly("https://page")
    }

    @Test
    fun `offers the browser wherever installing needs access`() {
        show()
        composeRule.onNodeWithText("Download in the browser").performClick()
        state.value = UpdateState.Ready(release)
        composeRule.onNodeWithText("Allow").assertIsDisplayed()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Download in the browser").performClick()

        assertThat(done).containsExactly("https://apk", "https://apk")
    }

    @Test
    fun `offline there is only the browser`() {
        mode.value = UpdateMode.Offline
        state.value = UpdateState.Idle
        show()

        composeRule.onNodeWithText("Looking for updates").assertDoesNotExist()
        composeRule.onNodeWithText("See the latest version").performClick()
        composeRule.onNodeWithText("Daily").performScrollTo().performClick()

        assertThat(done).containsExactly(LATEST_RELEASE_URL, "daily").inOrder()
    }

    private fun show(isTestBuild: Boolean = false) =
        composeRule.setContent {
            UtilityTrailTheme {
                UpdateScreen(
                    state = state.value,
                    canInstall = canInstall.value,
                    mode = mode.value,
                    actions =
                        UpdateActions(
                            check = { done += "check" },
                            download = { done += "download" },
                            cancel = { done += "cancel" },
                            install = { done += "install" },
                            allow = { done += "allow" },
                            openPage = { done += it },
                            setMode = { done += it.key },
                        ),
                    onBack = {},
                    isTestBuild = isTestBuild,
                )
            }
        }
}
