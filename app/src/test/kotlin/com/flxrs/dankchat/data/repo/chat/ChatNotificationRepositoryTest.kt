package com.flxrs.dankchat.data.repo.chat

import com.flxrs.dankchat.data.chat.ChatItem
import com.flxrs.dankchat.data.irc.IrcMessage
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import com.flxrs.dankchat.data.twitch.message.WhisperMessage
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.chat.ChatSettings
import com.flxrs.dankchat.preferences.chat.ChatSettingsDataStore
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChatNotificationRepositoryTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val dispatchersProvider =
        object : DispatchersProvider {
            override val default: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val main: CoroutineDispatcher = testDispatcher
            override val immediate: CoroutineDispatcher = testDispatcher
        }
    private val channel = "channel".toUserName()
    private val chatSettingsDataStore: ChatSettingsDataStore =
        mockk {
            every { debouncedScrollBack } returns emptyFlow()
            every { current() } returns ChatSettings(scrollbackLength = 1000)
        }
    private val chatChannelProvider: ChatChannelProvider = mockk { every { activeChannel } returns MutableStateFlow(null) }
    private val repository = ChatNotificationRepository(mockk(relaxed = true), chatSettingsDataStore, chatChannelProvider, dispatchersProvider)

    @Test
    fun `creating mention flows keeps existing counts`() {
        repository.incrementMentionCount(channel, 1)

        repository.createMentionFlows(channel)

        assertEquals(mapOf(WhisperMessage.WHISPER_CHANNEL to 0, channel to 1), repository.channelMentionCount.value)
    }

    @Test
    fun `clearing mention counts keeps the whisper mention count`() {
        repository.incrementMentionCount(WhisperMessage.WHISPER_CHANNEL, 2)
        repository.incrementMentionCount(channel, 1)

        repository.clearMentionCounts()

        assertEquals(mapOf(WhisperMessage.WHISPER_CHANNEL to 2, channel to 0), repository.channelMentionCount.value)
    }

    @Test
    fun `stored scrollback length applies before the debounced setting arrives`() {
        repository.addMentions(List(600) { ChatItem(mockk(relaxed = true)) })

        assertEquals(expected = 600, actual = repository.mentions.value.size)
    }

    @Test
    fun `a stalled collector does not cost other collectors their message batches`() = runTest(testDispatcher) {
        val received = mutableListOf<List<ChatItem>>()
        backgroundScope.launch { repository.messageUpdates.collect { awaitCancellation() } }
        backgroundScope.launch { repository.messageUpdates.collect { received += it } }

        repeat(20) { repository.emitMessages(listOf(ChatItem(mockk(relaxed = true)))) }

        assertEquals(expected = 20, actual = received.size)
    }

    @Test
    fun `clearing user data drops mentions, whispers and counts`() {
        repository.addMentions(listOf(ChatItem(mockk(relaxed = true))))
        repository.addWhisper(ChatItem(mockk(relaxed = true)))
        repository.incrementMentionCount(WhisperMessage.WHISPER_CHANNEL, 2)
        repository.incrementMentionCount(channel, 1)

        repository.clearUserData()

        assertTrue(repository.mentions.value.isEmpty())
        assertTrue(repository.whispers.value.isEmpty())
        assertEquals(mapOf(WhisperMessage.WHISPER_CHANNEL to 0, channel to 0), repository.channelMentionCount.value)
    }

    @Test
    fun `history lists a shared chat mention once with the copy of its source channel`() {
        val source = sharedMention(id = "source", channel = "twitch", roomId = "12826")
        val copy = sharedMention(id = "copy", channel = "twitchrivals", roomId = "197886470")

        repository.addMentionsDeduped(listOf(copy))
        repository.addMentionsDeduped(listOf(source))
        repository.addMentionsDeduped(listOf(copy))

        assertEquals(listOf(source), repository.mentions.value)
    }

    @Test
    fun `mentions outside of shared chat are all listed`() {
        val live = mention("@id=live;room-id=12826;tmi-sent-ts=1", channel = "twitch")
        val history = mention("@id=history;room-id=12826;source-id;source-room-id;tmi-sent-ts=2", channel = "twitch")
        val laterHistory = mention("@id=later;room-id=12826;source-id;source-room-id;tmi-sent-ts=3", channel = "twitch")

        repository.addMentions(listOf(live))
        repository.addMentionsDeduped(listOf(history, laterHistory))

        assertEquals(listOf(live, history, laterHistory), repository.mentions.value)
    }

    private fun sharedMention(
        id: String,
        channel: String,
        roomId: String,
    ) = mention("@id=$id;room-id=$roomId;source-id=source;source-room-id=12826;tmi-sent-ts=1725918561648", channel)

    // Room states are missing while history loads on startup, so the source channel stays unknown
    private fun mention(
        tags: String,
        channel: String,
    ): ChatItem {
        val message = IrcMessage.parse("$tags :twitchdev!twitchdev@twitchdev.tmi.twitch.tv PRIVMSG #$channel :Howdy!")
        return ChatItem(PrivMessage.parsePrivMessage(message, findChannel = { null }), isMentionTab = true)
    }
}
