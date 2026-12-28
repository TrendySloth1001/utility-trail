package com.utilitytrail.app.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.AppSettings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `about shows the developer and opens the links`() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            UtilityTrailTheme {
                SettingsScreen(
                    settings = AppSettings(),
                    showDynamicColor = true,
                    onThemeModeChange = {},
                    onDynamicColorChange = {},
                    onOpenLink = opened::add,
                    onOpenPrivacyPolicy = { opened += "privacy" },
                    onOpenTerms = { opened += "terms" },
                    onOpenIntro = { opened += "intro" },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Privacy policy").performScrollTo().performClick()
        composeRule.onNodeWithText("Terms and conditions").performScrollTo().performClick()
        composeRule.onNodeWithText("Introduction").performScrollTo().performClick()
        composeRule.onNodeWithText("Source code").performScrollTo().performClick()
        composeRule.onNodeWithText("Send feedback").performScrollTo().performClick()
        composeRule
            .onNodeWithText("@TrendySloth1001")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertThat(opened)
            .containsExactly(
                "privacy",
                "terms",
                "intro",
                "https://github.com/TrendySloth1001/utility-trail",
                "https://github.com/TrendySloth1001/utility-trail/issues",
                "https://github.com/TrendySloth1001",
            ).inOrder()
    }
}
