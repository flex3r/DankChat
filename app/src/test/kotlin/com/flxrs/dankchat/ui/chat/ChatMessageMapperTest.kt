package com.flxrs.dankchat.ui.chat

import androidx.compose.ui.graphics.Color
import com.flxrs.dankchat.data.chat.ChatItem
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.message.Highlight
import com.flxrs.dankchat.data.twitch.message.HighlightType
import com.flxrs.dankchat.data.twitch.message.PointRedemptionMessage
import com.flxrs.dankchat.data.twitch.message.WhisperMessage
import com.flxrs.dankchat.preferences.chat.ChatSettings
import io.mockk.mockk
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals

internal class ChatMessageMapperTest {
    @Test
    fun `sent whisper actions target recipient`() {
        val target = whisper().resolveWhisperReplyTarget("sender".toUserName())

        assertEquals("recipient".toUserName(), target.userName)
        assertEquals("recipient-id".toUserId(), target.userId)
        assertEquals("Recipient".toDisplayName(), target.displayName)
    }

    @Test
    fun `received whisper actions target sender`() {
        val target = whisper().resolveWhisperReplyTarget("recipient".toUserName())

        assertEquals("sender".toUserName(), target.userName)
        assertEquals("sender-id".toUserId(), target.userId)
        assertEquals("Sender".toDisplayName(), target.displayName)
    }

    @Test
    fun `redemption line uses the highlight setting`() {
        val customColor = 0xFF112233.toInt()

        assertEquals(Color(customColor), redemptionBackground(setOf(Highlight(HighlightType.ChannelPointRedemption, customColor))))
        assertNotEquals(Color.Transparent, redemptionBackground(setOf(Highlight(HighlightType.ChannelPointRedemption))))
        assertEquals(Color.Transparent, redemptionBackground(emptySet()))
    }

    private fun redemptionBackground(highlights: Set<Highlight>): Color {
        val message =
            PointRedemptionMessage(
                highlights = highlights,
                name = "user".toUserName(),
                displayName = "User".toDisplayName(),
                title = "title",
                rewardImageUrl = "",
                cost = 100,
                requiresUserInput = false,
            )
        val mapper = ChatMessageMapper(usersRepository = mockk(relaxed = true), userDisplayRepository = mockk(relaxed = true))
        val uiState = mapper.mapToUiState(ChatItem(message), ChatSettings(), preferenceStore = mockk(), isAlternateBackground = false)
        return assertIs<ChatMessageUiState.PointRedemptionMessageUi>(uiState).darkBackgroundColor
    }

    private fun whisper() = WhisperMessage(
        userId = "sender-id".toUserId(),
        name = "sender".toUserName(),
        displayName = "Sender".toDisplayName(),
        recipientId = "recipient-id".toUserId(),
        recipientName = "recipient".toUserName(),
        recipientDisplayName = "Recipient".toDisplayName(),
        message = "message",
        rawEmotes = "",
        rawBadges = "",
    )
}
