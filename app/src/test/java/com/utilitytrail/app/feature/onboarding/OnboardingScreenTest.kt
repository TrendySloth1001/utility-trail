package com.utilitytrail.app.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()

    @Before
    fun showScreen() =
        composeRule.setContent {
            UtilityTrailTheme {
                OnboardingScreen(onFinish = { events += "finish" }, onOpenPrivacyPolicy = { events += "privacy" })
            }
        }

    @Test
    fun `walks through every page to the privacy promise`() {
        repeat(OnboardingPage.entries.size - 1) { composeRule.onNodeWithText("Next").performClick() }

        composeRule.onNodeWithContentDescription("Page 5 of 5").assertIsDisplayed()
        composeRule.onNodeWithText("We don't collect or forward your data").assertIsDisplayed()
        composeRule.onNodeWithText("Privacy policy").performClick()
        composeRule.onNodeWithText("Get started").performClick()
        assertThat(events).containsExactly("privacy", "finish").inOrder()
    }

    @Test
    fun `can be skipped right away`() {
        composeRule.onNodeWithText("Skip").performClick()

        assertThat(events).containsExactly("finish")
    }
}
