package com.flxrs.dankchat.data.chat

import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.notification.toNotificationData
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.message.Highlight
import com.flxrs.dankchat.data.twitch.message.HighlightType
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class SharedChatDuplicateTest {
    private val original = mention(id = "original", channel = SOURCE, sourceChannel = null)
    private val duplicate = mention(id = "duplicate", channel = CHANNEL, sourceChannel = SOURCE)

    @Test
    fun `only the source channel copy is listed as mention`() {
        val mentions = listOf(ChatItem(original), ChatItem(duplicate)).toMentionTabItems()

        assertEquals(listOf(ChatItem(original, isMentionTab = true)), mentions)
    }

    @Test
    fun `only the source channel copy creates a notification`() {
        assertNotNull(original.toNotificationData())
        assertNull(duplicate.toNotificationData())
    }

    private fun mention(
        id: String,
        channel: UserName,
        sourceChannel: UserName?,
    ) = PrivMessage(
        id = id,
        highlights = setOf(Highlight(HighlightType.Username), Highlight(HighlightType.Notification)),
        channel = channel,
        sourceChannel = sourceChannel,
        name = "sender".toUserName(),
        displayName = "Sender".toDisplayName(),
        message = "hello",
        tags = emptyMap(),
    )

    private companion object {
        val CHANNEL = "channel".toUserName()
        val SOURCE = "source".toUserName()
    }
}
