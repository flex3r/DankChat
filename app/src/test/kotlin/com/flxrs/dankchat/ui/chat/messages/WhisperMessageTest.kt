package com.flxrs.dankchat.ui.chat.messages

import android.app.Application
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.ripple
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.TextUnit
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.ui.chat.ChatMessageUiState
import com.flxrs.dankchat.ui.chat.emote.EmoteAnimationCoordinator
import com.flxrs.dankchat.ui.chat.emote.LocalEmoteAnimationCoordinator
import com.flxrs.dankchat.ui.chat.messages.common.timestampSpanStyle
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WhisperMessageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val coordinator: EmoteAnimationCoordinator = mockk(relaxed = true)
    private var fontSize by mutableFloatStateOf(14f)

    @Test
    fun `timestamp follows the font size`() {
        setContent()
        assertEquals(timestampSpanStyle(14f, Color.Black).fontSize, timestampFontSize())

        fontSize = 24f
        composeRule.waitForIdle()

        assertEquals(timestampSpanStyle(24f, Color.Black).fontSize, timestampFontSize())
    }

    @Test
    fun `pressing the text shows the ripple`() {
        val ripple = PressCounter()
        mockkStatic("androidx.compose.material3.RippleKt")
        try {
            every { ripple(any<Boolean>(), any(), any<Color>()) } returns ripple
            setContent()

            composeRule.onNodeWithText(TEXT, substring = true).performTouchInput { click(center) }
            composeRule.waitForIdle()

            assertEquals(expected = 1, actual = ripple.presses)
        } finally {
            unmockkStatic("androidx.compose.material3.RippleKt")
        }
    }

    private fun setContent() = composeRule.setContent {
        CompositionLocalProvider(LocalEmoteAnimationCoordinator provides coordinator) {
            WhisperMessageComposable(
                message = MESSAGE,
                fontSize = fontSize,
                onUserClick = { _, _, _, _, _ -> },
                onMessageLongClick = { _, _ -> },
                onEmoteClick = {},
                onTap = {},
            )
        }
    }

    private fun timestampFontSize(): TextUnit {
        val config = composeRule.onNodeWithText(TEXT, substring = true).fetchSemanticsNode().config
        val text = config.getOrNull(SemanticsProperties.Text).orEmpty().first()
        return text.spanStyles
            .first { it.start == 0 }
            .item.fontSize
    }

    private class PressCounter : IndicationNodeFactory {
        var presses = 0

        override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node() {
            override fun onAttach() {
                coroutineScope.launch {
                    interactionSource.interactions.collect {
                        if (it is PressInteraction.Press) {
                            presses++
                        }
                    }
                }
            }
        }

        override fun equals(other: Any?): Boolean = this === other

        override fun hashCode(): Int = System.identityHashCode(this)
    }

    private companion object {
        const val TEXT = "some whisper text"
        val MESSAGE = ChatMessageUiState.WhisperMessageUi(
            id = "1",
            tag = 0,
            timestamp = "12:34",
            lightBackgroundColor = Color.White,
            darkBackgroundColor = Color.Black,
            textAlpha = 1f,
            enableRipple = true,
            userId = "1".toUserId(),
            userName = "sender".toUserName(),
            displayName = "sender".toDisplayName(),
            recipientId = "2".toUserId(),
            recipientUserName = "me".toUserName(),
            recipientDisplayName = "me".toDisplayName(),
            badges = persistentListOf(),
            rawSenderColor = 0,
            rawRecipientColor = 0,
            senderName = "sender",
            recipientName = "me",
            message = TEXT,
            links = persistentListOf(),
            emotes = persistentListOf(),
            fullMessage = TEXT,
            replyTargetName = "sender".toUserName(),
            replyTargetUserId = "1".toUserId(),
            replyTargetDisplayName = "sender".toDisplayName(),
            replyTargetBadges = persistentListOf(),
        )
    }
}
