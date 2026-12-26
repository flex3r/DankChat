package com.flxrs.dankchat.data.repo.chat

import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.chat.ChatItem
import com.flxrs.dankchat.data.irc.IrcMessage
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class SharedChatDeduplicatorTest {
    private val addedChannels = mutableMapOf<UserId, UserName>()
    private val deduplicator = SharedChatDeduplicator()

    @Test
    fun `only the original counts when its channel is added`() {
        addedChannels[SOURCE_ID.toUserId()] = "twitch".toUserName()
        val copy = message(id = "copy", channel = "twitchrivals", roomId = "197886470")
        val original = message(id = "source", channel = "twitch", roomId = SOURCE_ID)

        assertEquals(listOf(original), deduplicator.withoutDuplicates(listOf(copy, original)))
    }

    @Test
    fun `only the first copy counts when the source channel is not added`() {
        val first = message(id = "first", channel = "twitchrivals", roomId = "197886470")
        val second = message(id = "second", channel = "twitchgaming", roomId = "527115020")

        assertEquals(listOf(first), deduplicator.withoutDuplicates(listOf(first)))
        assertEquals(emptyList(), deduplicator.withoutDuplicates(listOf(second)))
    }

    @Test
    fun `the counted copy still counts when it is loaded again`() {
        val copy = message(id = "copy", channel = "twitchrivals", roomId = "197886470")

        repeat(2) {
            assertEquals(listOf(copy), deduplicator.withoutDuplicates(listOf(copy)))
        }
    }

    @Test
    fun `messages outside of shared chat all count`() {
        val live = message("@id=live;room-id=12826", channel = "twitch")
        val history = message("@id=history;room-id=12826;source-id;source-room-id", channel = "twitch")
        val laterHistory = message("@id=later;room-id=12826;source-id;source-room-id", channel = "twitch")
        val items = listOf(live, history, laterHistory)

        assertEquals(items, deduplicator.withoutDuplicates(items))
    }

    private fun message(
        id: String,
        channel: String,
        roomId: String,
    ) = message("@id=$id;room-id=$roomId;source-id=source;source-room-id=$SOURCE_ID", channel)

    private fun message(
        tags: String,
        channel: String,
    ): ChatItem {
        val message = IrcMessage.parse("$tags :twitchdev!twitchdev@twitchdev.tmi.twitch.tv PRIVMSG #$channel :Howdy!")
        return ChatItem(PrivMessage.parsePrivMessage(message, findChannel = addedChannels::get))
    }

    private companion object {
        const val SOURCE_ID = "12826"
    }
}
