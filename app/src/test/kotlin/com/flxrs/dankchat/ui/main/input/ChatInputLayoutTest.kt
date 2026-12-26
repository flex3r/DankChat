package com.flxrs.dankchat.ui.main.input

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.flxrs.dankchat.preferences.appearance.InputAction
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class ChatInputLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `theater button is enabled while the video is shown`() {
        setContent(isAudioOnly = false)

        composeRule.onNodeWithContentDescription("Theater mode").assertIsEnabled()
    }

    @Test
    fun `theater button is disabled in audio only mode`() {
        setContent(isAudioOnly = true)

        composeRule.onNodeWithContentDescription("Theater mode").assertIsNotEnabled()
    }

    private fun setContent(isAudioOnly: Boolean) {
        composeRule.setContent {
            ChatInputLayout(
                textFieldState = TextFieldState(),
                uiState = ChatInputUiState(enabled = true),
                characterCounter = MutableStateFlow(CharacterCounterState.Hidden),
                callbacks = mockk(relaxed = true),
                focusRequester = FocusRequester(),
                isSheetOpen = false,
                isUploading = false,
                isLoading = false,
                isFullscreen = false,
                isTTSEnabled = false,
                isStreamActive = true,
                isAudioOnly = isAudioOnly,
                hasStreamData = true,
                inputActions = persistentListOf(InputAction.Theater),
            )
        }
    }
}
