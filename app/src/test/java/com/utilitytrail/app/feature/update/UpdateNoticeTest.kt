package com.utilitytrail.app.feature.update

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.UpdateMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateNoticeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `tells about each new version until it is closed`() {
        val settings = AppSettings(updateMode = UpdateMode.OnRequest, latestVersion = "0.5.0")

        assertThat(settings.updateNotice(isSetUp = true, "0.4.2")).isEqualTo(UpdateNotice.NewVersion("0.5.0"))
        assertThat(settings.updateNotice(isSetUp = true, "0.5.0")).isNull()
        assertThat(settings.copy(dismissedVersion = "0.5.0").updateNotice(isSetUp = true, "0.4.2")).isNull()
        assertThat(settings.copy(dismissedVersion = "0.4.9").updateNotice(isSetUp = true, "0.4.2"))
            .isEqualTo(UpdateNotice.NewVersion("0.5.0"))
    }

    @Test
    fun `asks once whether to check`() {
        assertThat(AppSettings().updateNotice(isSetUp = false, "0.4.2")).isNull()
        assertThat(AppSettings().updateNotice(isSetUp = true, "0.4.2")).isEqualTo(UpdateNotice.AskToCheck)
        UpdateMode.entries.forEach {
            assertThat(AppSettings(updateMode = it).updateNotice(isSetUp = true, "0.4.2")).isNull()
        }
    }

    @Test
    fun `can be opened, closed and answered`() {
        val done = mutableListOf<String>()
        val notice = mutableStateOf<UpdateNotice?>(UpdateNotice.NewVersion("0.5.0"))
        composeRule.setContent {
            UtilityTrailTheme {
                UpdateNoticeHost(
                    notice = notice.value,
                    onOpen = { done += "open" },
                    onDismiss = { done += it },
                    onChoose = { done += it.key },
                )
            }
        }

        composeRule.onNodeWithText("Version 0.5.0 is here", substring = true).performClick()
        composeRule.onNodeWithContentDescription("Close").performClick()
        notice.value = UpdateNotice.AskToCheck
        composeRule.onNodeWithText("Check daily").performClick()

        assertThat(done).containsExactly("open", "0.5.0", "daily").inOrder()
    }
}
