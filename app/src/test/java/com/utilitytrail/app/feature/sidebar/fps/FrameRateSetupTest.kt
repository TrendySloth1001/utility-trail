package com.utilitytrail.app.feature.sidebar.fps

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FrameRateSetupTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `prefers direct reading and falls back to Shizuku`() {
        assertThat(FrameRateSetup(DirectStatus.Ready, ShizukuStatus.Ready).source).isEqualTo(FrameRateSource.Direct)
        assertThat(FrameRateSetup(DirectStatus.NeedsRestart, ShizukuStatus.Ready).source)
            .isEqualTo(FrameRateSource.Shizuku)
        assertThat(FrameRateSetup(DirectStatus.NotGranted, ShizukuStatus.NotRunning).source).isNull()
    }

    @Test
    fun `recognizes a refusal`() {
        assertThat(isRefused("Permission Denial: can't dump SurfaceFlinger from pid=1, uid=2")).isTrue()
        assertThat(isRefused("VRI-com.example/.Main#1")).isFalse()
    }

    @Test
    fun `shows the command to run and copies it`() {
        var copied = false
        show(FrameRateSetup(), onCopy = { copied = true })

        composeRule.onNodeWithText(COMMAND).assertIsDisplayed()
        composeRule.onNodeWithText("Copy").performClick()

        composeRule.onNodeWithText("Copied").assertIsDisplayed()
        assertThat(copied).isTrue()
    }

    @Test
    fun `asks for a restart when the system still refuses`() {
        show(FrameRateSetup(direct = DirectStatus.NeedsRestart))

        composeRule.onNodeWithText("Restart your phone", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(COMMAND).assertDoesNotExist()
    }

    private fun show(
        setup: FrameRateSetup,
        onCopy: () -> Unit = {},
    ) = composeRule.setContent {
        UtilityTrailTheme {
            FrameRateScreen(
                setup = setup,
                command = COMMAND,
                onCopyCommand = onCopy,
                onCheckAgain = {},
                onAllowUsage = {},
                onSetUpShizuku = {},
                onBack = {},
            )
        }
    }

    private companion object {
        const val COMMAND = "adb shell pm grant com.example android.permission.DUMP"
    }
}
