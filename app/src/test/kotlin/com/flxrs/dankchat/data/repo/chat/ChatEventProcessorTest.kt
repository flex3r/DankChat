package com.flxrs.dankchat.data.repo.chat

import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.irc.IrcMessage
import com.flxrs.dankchat.data.twitch.chat.ChatEvent
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import com.flxrs.dankchat.di.DispatchersProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChatEventProcessorTest {
    private val channel = UserName("forsen")
    private val readEvents = MutableSharedFlow<ChatEvent>(extraBufferCapacity = 16)
    private val userStateRepository = UserStateRepository(preferenceStore = mockk(relaxed = true))
    private val sendWaitRepository: SendWaitRepository = mockk(relaxed = true)
    private val chatConnector: ChatConnector = mockk()
    private val messageProcessor: MessageProcessor = mockk()
    private val authDataStore: AuthDataStore = mockk()
    private val dispatchersProvider: DispatchersProvider = mockk()

    @BeforeEach
    fun setup() {
        every { chatConnector.readEvents } returns readEvents
        every { chatConnector.writeEvents } returns MutableSharedFlow()
        every { chatConnector.pubSubEvents } returns MutableSharedFlow()
        every { chatConnector.eventSubEvents } returns MutableSharedFlow()
        every { messageProcessor.isUserBlocked(any()) } returns false
        coEvery { messageProcessor.processIrcMessage(any(), any()) } answers { PrivMessage.parsePrivMessage(firstArg()) { null } }
        every { authDataStore.userName } returns UserName("flex3rs")
        every { dispatchersProvider.default } returns UnconfinedTestDispatcher()
        ChatEventProcessor(
            messageProcessor = messageProcessor,
            chatMessageRepository = mockk(relaxed = true),
            chatConnector = chatConnector,
            chatNotificationRepository = mockk(relaxed = true),
            chatChannelProvider = mockk(relaxed = true),
            recentMessagesHandler = mockk(relaxed = true),
            sharedChatDeduplicator = SharedChatDeduplicator(),
            userStateRepository = userStateRepository,
            usersRepository = mockk(relaxed = true),
            pinnedMessageRepository = mockk(relaxed = true),
            authDataStore = authDataStore,
            channelRepository = mockk(relaxed = true),
            chatSettingsDataStore = mockk(relaxed = true),
            messageRateTracker = mockk(relaxed = true),
            sendWaitRepository = sendWaitRepository,
            dispatchersProvider = dispatchersProvider,
        )
    }

    @Test
    fun `own message updates the moderator status`() {
        receive(badges = "subscriber/12,moderator/1")
        assertEquals(setOf(channel), userStateRepository.userState.value.moderationChannels)

        receive(badges = "subscriber/12")
        assertEquals(emptySet(), userStateRepository.userState.value.moderationChannels)
    }

    @Test
    fun `lead moderator and broadcaster count as moderator`() {
        listOf("lead_moderator/1", "broadcaster/1").forEach { badges ->
            userStateRepository.clear()
            receive(badges = badges)
            assertEquals(setOf(channel), userStateRepository.userState.value.moderationChannels, badges)
        }
    }

    @Test
    fun `own message updates the VIP status`() {
        receive(badges = "vip/1")
        assertEquals(setOf(channel), userStateRepository.userState.value.vipChannels)

        receive(badges = "")
        assertEquals(emptySet(), userStateRepository.userState.value.vipChannels)
    }

    @Test
    fun `own message without a badge tag keeps the status`() {
        receive(badges = "moderator/1")

        receive(badges = null)

        assertEquals(setOf(channel), userStateRepository.userState.value.moderationChannels)
    }

    @Test
    fun `message of another user does not change the status`() {
        receive(badges = "moderator/1", user = "someone")

        assertEquals(emptySet(), userStateRepository.userState.value.moderationChannels)
    }

    @Test
    fun `first message as moderator starts no slow mode timer`() {
        receive(badges = "moderator/1")

        verify { sendWaitRepository.onOwnMessage(channel, any(), hasHighRateLimit = true) }
    }

    private fun receive(
        badges: String?,
        user: String = "flex3rs",
    ) {
        val badgeTag = badges?.let { "badges=$it;" }.orEmpty()
        val message = IrcMessage.parse("@${badgeTag}display-name=$user;user-id=1 :$user!$user@$user.tmi.twitch.tv PRIVMSG #forsen :test")
        readEvents.tryEmit(ChatEvent.Message(message))
    }
}
