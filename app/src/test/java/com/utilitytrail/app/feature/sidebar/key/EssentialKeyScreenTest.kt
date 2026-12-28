package com.utilitytrail.app.feature.sidebar.key

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.KeyAction
import com.utilitytrail.app.core.model.KeyGesture
import com.utilitytrail.app.core.model.KeyMap
import com.utilitytrail.app.core.model.KeyTask
import com.utilitytrail.app.core.model.SidebarSettings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EssentialKeyScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val settings = mutableStateOf(SidebarSettings())
    private val isConnected = mutableStateOf(false)
    private var lookups = 0
    private var openedSpace = false

    @Test
    fun `looks up the phone only once it is turned on, then leads to the access`() {
        show()
        assertThat(lookups).isEqualTo(0)

        composeRule.onNodeWithText("Use the button").performClick()
        composeRule.waitForIdle()

        assertThat(lookups).isEqualTo(1)
        composeRule.onNodeWithText("Open accessibility settings").assertExists()
        composeRule.onNodeWithText("Phone (3)").assertExists()
    }

    @Test
    fun `can hide the handle once the key works`() {
        settings.value = SidebarSettings(enabled = true, essentialKey = true)
        show()
        composeRule.onNodeWithText("Hide the handle").assertIsNotEnabled()

        isConnected.value = true
        composeRule.onNodeWithText("Hide the handle").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertThat(settings.value.hideHandle).isTrue()
        composeRule.onNodeWithText("Open accessibility settings").assertDoesNotExist()
    }

    @Test
    fun `the handle stays if no press opens the sidebar`() {
        settings.value =
            SidebarSettings(enabled = true, essentialKey = true, keyWhileClosed = KeyMap(), hideHandle = true)
        isConnected.value = true
        show()

        composeRule.onNodeWithText("Hide the handle").assertIsNotEnabled()
        assertThat(settings.value.canHideHandle).isFalse()
    }

    @Test
    fun `gives a press an app to open, then goes back to the suggested setup`() {
        settings.value = SidebarSettings(enabled = true, essentialKey = true)
        isConnected.value = true
        show()

        composeRule.onAllNodesWithText("Hold")[0].performScrollTo().performClick()
        composeRule.onNodeWithText("Open an app").performScrollTo().performClick()
        composeRule.onNodeWithText("Maps").performClick()
        composeRule.waitForIdle()

        assertThat(settings.value.keyWhileClosed[KeyGesture.Hold])
            .isEqualTo(KeyTask(KeyAction.OpenApp, "com.example.maps"))
        composeRule.onNodeWithText("Open Maps").assertExists()

        composeRule.onNodeWithText("Back to the suggested setup").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertThat(settings.value.keyWhileClosed).isEqualTo(KeyMap.WhileClosed)
    }

    @Test
    fun `leads to stopping Essential Space`() {
        settings.value = SidebarSettings(enabled = true, essentialKey = true)
        show()
        composeRule.onNodeWithText("Stop Essential Space").performScrollTo().performClick()
        assertThat(openedSpace).isTrue()
    }

    private fun show() =
        composeRule.setContent {
            UtilityTrailTheme {
                EssentialKeyScreen(
                    settings = settings.value,
                    isConnected = isConnected.value,
                    heard = null,
                    isSpaceStopped = false,
                    apps = listOf(InstalledApp("com.example.maps", "Maps", isGameByDefault = false)),
                    actions =
                        EssentialKeyActions(
                            update = { settings.value = it(settings.value) },
                            setEnabled = { on -> settings.value = settings.value.copy(essentialKey = on) },
                            openAccessibility = {},
                            openAppInfo = {},
                            openEssentialSpace = { openedSpace = true },
                        ),
                    onBack = {},
                    findPlace = {
                        lookups++
                        essentialKeyPlace("A024")
                    },
                )
            }
        }
}
