package com.flxrs.dankchat.ui.main

import android.app.Application
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.flxrs.dankchat.ui.main.channel.ChannelTabUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class FloatingToolbarMenuTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `toolbar menu closes when a chat menu opens`() {
        var isChatMenuOpen by mutableStateOf(false)
        val visibilityChanges = mutableListOf<Boolean>()
        composeRule.setContent {
            FloatingToolbar(
                tabState = ChannelTabUiState(),
                composePagerState = rememberPagerState { 0 },
                showAppBar = true,
                isFullscreen = false,
                isLoggedIn = true,
                currentStream = null,
                isAudioOnly = false,
                streamHeightDp = 0.dp,
                totalMentionCount = 0,
                hasActivePinnedMessage = false,
                isPinnedMessageShown = false,
                channelNotificationsEnabled = true,
                onAction = {},
                onAudioOnly = {},
                onStreamClose = {},
                menuMaxHeightDp = 600.dp,
                isChatMenuOpen = isChatMenuOpen,
                onMenuVisibleChange = { visibilityChanges += it },
            )
        }

        composeRule.onNodeWithContentDescription("More").performTouchInput { click() }
        composeRule.onNodeWithText("Login again").assertExists()

        isChatMenuOpen = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Login again").assertDoesNotExist()
        assertEquals(expected = listOf(false, true, false), actual = visibilityChanges)
    }
}
