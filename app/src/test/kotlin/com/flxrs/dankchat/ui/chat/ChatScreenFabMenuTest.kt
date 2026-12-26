package com.flxrs.dankchat.ui.chat

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.flxrs.dankchat.ui.main.input.InputActionsState
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class ChatScreenFabMenuTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val scrollState = ChatScrollState()

    @Test
    fun `floating menu keeps its entries while closing`() {
        var isAudioOnly by mutableStateOf(true)
        var expanded by mutableStateOf(true)
        composeRule.setContent {
            ChatScreen(
                messages = persistentListOf(),
                fontSize = 14f,
                callbacks = ChatScreenCallbacks(
                    onUserClick = { _, _, _, _, _, _ -> },
                    onMessageLongClick = { _, _, _ -> },
                ),
                scrollState = scrollState,
                showInput = false,
                fabMenuCallbacks = FabMenuCallbacks(
                    onAction = {},
                    onAudioOnly = { isAudioOnly = false },
                    actionState = actionState(isAudioOnly),
                    pinnedActions = persistentListOf(),
                    menuExpanded = expanded,
                    onMenuExpandedChange = { expanded = it },
                ),
            )
        }
        composeRule.onNodeWithText("Theater mode").assertDoesNotExist()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithText("Exit audio only").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(MID_ANIMATION_MILLIS)

        assertFalse(isAudioOnly)
        composeRule.onNodeWithText("Exit audio only").assertExists()
        composeRule.onNodeWithText("Theater mode").assertDoesNotExist()

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Exit audio only").assertDoesNotExist()

        expanded = true
        composeRule.onNodeWithText("Audio only").assertExists()
        composeRule.onNodeWithText("Theater mode").assertExists()
    }

    private fun actionState(isAudioOnly: Boolean) = InputActionsState(
        isInputShown = false,
        enabled = true,
        hasLastMessage = false,
        isStreamActive = true,
        isAudioOnly = isAudioOnly,
        hasStreamData = true,
        isFullscreen = false,
        isTTSEnabled = false,
        isTheaterMode = false,
        isModerator = false,
        debugMode = false,
    )

    private companion object {
        const val MID_ANIMATION_MILLIS = 100L
    }
}
