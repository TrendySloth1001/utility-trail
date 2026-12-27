package com.utilitytrail.app.feature.sidebar.picker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.InstalledApp
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppPickerScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var apps by mutableStateOf(listOf(app("Chess"), app("Chrome"), app("WhatsApp", isShortcut = true)))

    @Before
    fun showScreen() =
        composeRule.setContent {
            UtilityTrailTheme {
                AppPickerScreen(
                    title = "Shortcuts",
                    description = "",
                    selectedLabel = "In your sidebar",
                    apps = apps,
                    isSelected = PickableApp::isShortcut,
                    onSelectedChange = { name, on ->
                        apps = apps.map { if (it.app.packageName == name) it.copy(isShortcut = on) else it }
                    },
                    onBack = {},
                )
            }
        }

    @Test
    fun `search narrows the list and says when nothing matches`() {
        composeRule.onNodeWithContentDescription("Search apps").performTextInput("ch")
        composeRule.onNodeWithText("Chess").assertIsDisplayed()
        composeRule.onNodeWithText("WhatsApp").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Search apps").performTextInput("zz")
        composeRule.onNodeWithText("No app matches", substring = true).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.onNodeWithText("WhatsApp").assertIsDisplayed()
    }

    @Test
    fun `turning an app on keeps its row in place`() {
        val before = top("Chess")

        composeRule.onNodeWithText("Chess").performClick()

        composeRule.onNodeWithText("Chess").assertIsOn()
        assertThat(top("Chess")).isEqualTo(before)
    }

    private fun top(label: String) =
        composeRule
            .onNodeWithText(label)
            .fetchSemanticsNode()
            .positionInRoot.y

    private fun app(
        label: String,
        isShortcut: Boolean = false,
    ) = PickableApp(InstalledApp(label.lowercase(), label, isGameByDefault = false), isShortcut, isGame = false)
}
