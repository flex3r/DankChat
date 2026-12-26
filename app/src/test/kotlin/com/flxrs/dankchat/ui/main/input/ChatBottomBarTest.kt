package com.flxrs.dankchat.ui.main.input

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.flxrs.dankchat.preferences.appearance.InputAction
import com.flxrs.dankchat.ui.main.InputState
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChatBottomBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `input of a closing sheet keeps its content while it slides out`() {
        val whisperCallbacks: ChatInputCallbacks = mockk(relaxed = true) { every { onNewWhisper } returns {} }
        val chatCallbacks: ChatInputCallbacks = mockk(relaxed = true) { every { onNewWhisper } returns null }
        var isSheetOpen by mutableStateOf(true)
        composeRule.setContent {
            ChatBottomBar(
                showInput = isSheetOpen,
                textFieldState = remember { TextFieldState() },
                uiState = ChatInputUiState(enabled = true, inputState = if (isSheetOpen) InputState.Whispering else InputState.Default),
                characterCounter = remember { MutableStateFlow(CharacterCounterState.Hidden) },
                callbacks = if (isSheetOpen) whisperCallbacks else chatCallbacks,
                inputFocusRequester = remember { FocusRequester() },
                isUploading = false,
                isLoading = false,
                isFullscreen = false,
                isTTSEnabled = false,
                isStreamActive = false,
                isAudioOnly = false,
                hasStreamData = false,
                isSheetOpen = isSheetOpen,
                inputActions = if (isSheetOpen) persistentListOf() else persistentListOf(InputAction.Search),
                onInputHeightChange = {},
            )
        }
        assertWhisperInputShown()

        composeRule.mainClock.autoAdvance = false
        isSheetOpen = false
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(MID_ANIMATION_MILLIS)

        assertWhisperInputShown()

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Send a whisper").assertDoesNotExist()
    }

    private fun assertWhisperInputShown() {
        composeRule.onNodeWithText("Send a whisper").assertExists()
        composeRule.onNodeWithContentDescription("New whisper").assertExists()
        composeRule.onNodeWithContentDescription("Search messages").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("More").assertDoesNotExist()
    }

    private companion object {
        const val MID_ANIMATION_MILLIS = 100L
    }
}
