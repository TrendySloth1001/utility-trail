package com.utilitytrail.app.feature.sidebar

import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.feature.sidebar.VisibleActivities.Activity
import org.junit.Test

class VisibleActivitiesTest {
    private val activities = VisibleActivities()
    private val game = Activity("game", "GameActivity")
    private val gameMenu = Activity("game", "MenuActivity")
    private val chat = Activity("chat", "ChatActivity")

    @Test
    fun `game stays visible while another app floats over it`() {
        activities.onResumed(game)
        activities.onResumed(chat)

        assertThat(activities.packages).containsExactly("game", "chat")
    }

    @Test
    fun `game is gone once it stops`() {
        activities.onResumed(game)
        activities.onStopped(game)

        assertThat(activities.packages).isEmpty()
    }

    @Test
    fun `moving between screens of a game keeps it visible`() {
        activities.onResumed(gameMenu)
        activities.onResumed(game)
        activities.onStopped(gameMenu)

        assertThat(activities.packages).containsExactly("game")
    }

    @Test
    fun `reading the same events twice gives the same result`() {
        repeat(2) {
            activities.onResumed(game)
            activities.onStopped(game)
            activities.onResumed(chat)
        }

        assertThat(activities.packages).containsExactly("chat")
    }
}
