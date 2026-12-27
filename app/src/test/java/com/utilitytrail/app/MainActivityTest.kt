package com.utilitytrail.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the real app, including Hilt, navigation and DataStore, on the JVM. */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun changesSettingsAndReturnsHome() {
        waitForText("Your apps,\nover your game")
        composeRule.onNodeWithText("Skip").performClick()
        waitForText("Sidebar")

        composeRule.onNodeWithContentDescription("Settings").performClick()
        waitForText("Automatic")
        composeRule.onNodeWithText("Automatic").assertIsSelected()

        composeRule.onNodeWithText("Dark").performClick()
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            runCatching { composeRule.onNodeWithText("Dark").assertIsSelected() }.isSuccess
        }

        composeRule.onNodeWithText("Wallpaper colors").performClick()
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            runCatching { composeRule.onNodeWithText("Wallpaper colors").assertIsOn() }.isSuccess
        }

        composeRule.onNodeWithContentDescription("Back").performClick()
        waitForText("Sidebar")
    }

    @Test
    fun `keeps the page when returning from the privacy policy`() {
        waitForText("Next")
        repeat(4) { composeRule.onNodeWithText("Next").performClick() }
        composeRule.onNodeWithText("Privacy policy").performClick()
        waitForText("We don't collect your data")

        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        waitForText("Get started")
    }

    private fun waitForText(text: String) =
        composeRule.waitUntil(
            TIMEOUT_MILLIS,
        ) { runCatching { composeRule.onNodeWithText(text).assertIsDisplayed() }.isSuccess }

    private companion object {
        /** The first screen can take a few seconds on a busy machine. */
        const val TIMEOUT_MILLIS = 15_000L
    }
}
