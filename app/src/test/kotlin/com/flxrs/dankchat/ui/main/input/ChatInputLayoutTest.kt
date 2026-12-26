package com.flxrs.dankchat.ui.main.input

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.flxrs.dankchat.data.repo.chat.ChatChannelProvider
import com.flxrs.dankchat.data.repo.chat.SendWaitRepository
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.preferences.appearance.InputAction
import com.flxrs.dankchat.utils.TextResource
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChatInputLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun tearDown() = stopKoin()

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

    @Test
    fun `overflow menu keeps its entries while closing`() {
        var isAudioOnly by mutableStateOf(true)
        var expanded by mutableStateOf(true)
        val callbacks: ChatInputCallbacks = mockk(relaxed = true) { every { onAudioOnly } returns { isAudioOnly = false } }
        composeRule.setContent {
            InputLayout(isAudioOnly = isAudioOnly, callbacks = callbacks, inputActions = persistentListOf(), overflowExpanded = expanded, onOverflowExpandedChange = { expanded = it })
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

    @Test
    fun `reply header and helper text keep their text while closing`() {
        val reply = InputOverlay.Reply(name = "forsen".toUserName(), message = "replied message")
        val helperText = HelperText(roomStateParts = persistentListOf(TextResource.Plain("helper text")))
        var uiState by mutableStateOf(ChatInputUiState(enabled = true, overlay = reply, helperText = helperText))
        composeRule.setContent { InputLayout(uiState = uiState) }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        uiState = ChatInputUiState(enabled = true)
        // Applies the state change
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(MID_ANIMATION_MILLIS)

        composeRule.onNodeWithText("replied message").assertExists()
        composeRule.onNodeWithText("helper text").assertExists()

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("replied message").assertDoesNotExist()
        composeRule.onNodeWithText("helper text").assertDoesNotExist()
    }

    @Test
    fun `recent messages do not change while closing`() {
        var uiState by mutableStateOf(ChatInputUiState(enabled = true, recentMessages = persistentListOf("old")))
        var expanded by mutableStateOf(true)
        composeRule.setContent { InputLayout(uiState = uiState, recentMessagesExpanded = expanded) }
        composeRule.onNodeWithText("old").assertExists()
        composeRule.mainClock.autoAdvance = false

        uiState = uiState.copy(recentMessages = persistentListOf("new", "old"))
        expanded = false
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(MID_ANIMATION_MILLIS)

        composeRule.onNodeWithText("old").assertExists()
        composeRule.onNodeWithText("new").assertDoesNotExist()
    }

    @Test
    fun `send wait timer never squeezes the buttons`() {
        val sendWaitRepository = SendWaitRepository()
        val chatChannelProvider: ChatChannelProvider = mockk { every { activeChannel } returns MutableStateFlow(CHANNEL) }
        startKoin { modules(module { viewModel { SendWaitTimerViewModel(chatChannelProvider, sendWaitRepository) } }) }
        var width by mutableStateOf(411.dp)
        var actions by mutableStateOf(FOUR_ACTIONS)
        var showTimer by mutableStateOf(false)
        composeRule.setContent {
            Box(modifier = Modifier.width(width)) {
                InputLayout(uiState = ChatInputUiState(enabled = true, isCompactMode = actions.isEmpty(), showSendWaitTimer = showTimer), inputActions = actions)
            }
        }

        listOf(FOUR_ACTIONS, persistentListOf()).forEach { shownActions ->
            listOf(411, 360, 320, 280).forEach { windowWidth ->
                actions = shownActions
                width = windowWidth.dp
                showTimer = false
                composeRule.waitForIdle()
                val expected = buttonBounds()

                showTimer = true
                listOf(30, 3_599, 1_209_599).forEach { seconds ->
                    sendWaitRepository.startTimeout(CHANNEL, seconds)
                    composeRule.waitForIdle()
                    assertEquals(expected, buttonBounds(), "$windowWidth dp, $seconds s, ${shownActions.size} actions")
                }
            }
        }
    }

    @Test
    fun `send wait timer is only shown when it fits`() {
        val sendWaitRepository = SendWaitRepository()
        val chatChannelProvider: ChatChannelProvider = mockk { every { activeChannel } returns MutableStateFlow(CHANNEL) }
        startKoin { modules(module { viewModel { SendWaitTimerViewModel(chatChannelProvider, sendWaitRepository) } }) }
        sendWaitRepository.startTimeout(CHANNEL, durationSeconds = 3_599)
        var width by mutableStateOf(411.dp)
        composeRule.setContent {
            Box(modifier = Modifier.width(width)) {
                InputLayout(uiState = ChatInputUiState(enabled = true, showSendWaitTimer = true), inputActions = FOUR_ACTIONS)
            }
        }

        composeRule.onNodeWithText("59m", substring = true).assertIsDisplayed()

        width = 320.dp
        composeRule.waitForIdle()
        composeRule.onNodeWithText("59m", substring = true).assertIsNotDisplayed()
    }

    private fun buttonBounds(): List<DpRect> = listOf("Send a message", "More", "Open the emote menu").map { composeRule.onNodeWithContentDescription(it).getUnclippedBoundsInRoot() }

    private fun setContent(isAudioOnly: Boolean) {
        composeRule.setContent {
            InputLayout(isAudioOnly = isAudioOnly, callbacks = mockk(relaxed = true), inputActions = persistentListOf(InputAction.Theater))
        }
    }

    @Composable
    private fun InputLayout(
        isAudioOnly: Boolean = false,
        uiState: ChatInputUiState = ChatInputUiState(enabled = true),
        callbacks: ChatInputCallbacks = remember { mockk(relaxed = true) },
        inputActions: ImmutableList<InputAction> = persistentListOf(),
        recentMessagesExpanded: Boolean = false,
        overflowExpanded: Boolean = false,
        onOverflowExpandedChange: (Boolean) -> Unit = {},
    ) {
        ChatInputLayout(
            textFieldState = remember { TextFieldState() },
            uiState = uiState,
            characterCounter = remember { MutableStateFlow(CharacterCounterState.Hidden) },
            callbacks = callbacks,
            focusRequester = remember { FocusRequester() },
            isSheetOpen = false,
            isUploading = false,
            isLoading = false,
            isFullscreen = false,
            isTTSEnabled = false,
            isStreamActive = true,
            isAudioOnly = isAudioOnly,
            hasStreamData = true,
            inputActions = inputActions,
            recentMessagesExpanded = recentMessagesExpanded,
            overflowExpanded = overflowExpanded,
            onOverflowExpandedChange = onOverflowExpandedChange,
            overflowMenuMaxHeightDp = 600.dp,
        )
    }

    private companion object {
        const val MID_ANIMATION_MILLIS = 100L
        val CHANNEL = "forsen".toUserName()
        val FOUR_ACTIONS: ImmutableList<InputAction> = persistentListOf(InputAction.Stream, InputAction.ModActions, InputAction.Search, InputAction.LastMessage)
    }
}
