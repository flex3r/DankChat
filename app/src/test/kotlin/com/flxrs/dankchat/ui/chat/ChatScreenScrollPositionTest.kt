package com.flxrs.dankchat.ui.chat

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ChatScreenScrollPositionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val scrollState = ChatScrollState()
    private var isShown by mutableStateOf(true)
    private var messages by mutableStateOf(messages(count = 60))

    @Test
    fun `scroll position is kept when the chat is shown again before its messages are loaded`() {
        setContent()
        scrollTo(index = 20)

        update { isShown = false }
        update {
            messages = persistentListOf()
            isShown = true
        }
        update { messages = messages(count = 60) }

        assertEquals(expected = 20, actual = scrollState.listState.firstVisibleItemIndex)
        assertFalse(scrollState.shouldAutoScroll)
    }

    @Test
    fun `cleared chat returns to the newest messages`() {
        setContent()
        scrollTo(index = 20)

        update { messages = persistentListOf() }
        update { messages = messages(count = 60) }

        assertEquals(expected = 0, actual = scrollState.listState.firstVisibleItemIndex)
        assertTrue(scrollState.shouldAutoScroll)
    }

    private fun update(block: () -> Unit) {
        composeRule.runOnIdle(block)
        composeRule.waitForIdle()
    }

    private fun scrollTo(index: Int) = update {
        scrollState.shouldAutoScroll = false
        runBlocking { scrollState.listState.scrollToItem(index) }
    }

    private fun setContent() {
        composeRule.setContent {
            if (isShown) {
                ChatScreen(
                    messages = messages,
                    fontSize = 14f,
                    callbacks = ChatScreenCallbacks(
                        onUserClick = { _, _, _, _, _, _ -> },
                        onMessageLongClick = { _, _, _ -> },
                    ),
                    scrollState = scrollState,
                    showFabs = false,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun messages(count: Int): ImmutableList<ChatMessageUiState> = List(count) { index ->
        ChatMessageUiState.NoticeMessageUi(
            id = "message-$index",
            tag = 0,
            timestamp = "",
            lightBackgroundColor = Color.Transparent,
            darkBackgroundColor = Color.Transparent,
            textAlpha = 1f,
            message = "Notice $index",
        )
    }.toImmutableList()
}
