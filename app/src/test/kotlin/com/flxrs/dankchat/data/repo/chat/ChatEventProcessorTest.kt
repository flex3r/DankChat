package com.flxrs.dankchat.data.repo.chat

import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.api.eventapi.EventSubMessage
import com.flxrs.dankchat.data.api.eventapi.UserMessageUpdated
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.irc.IrcMessage
import com.flxrs.dankchat.data.twitch.chat.ChatEvent
import com.flxrs.dankchat.data.twitch.message.AutomodMessage
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import com.flxrs.dankchat.di.DispatchersProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChatEventProcessorTest {
    private val channel = UserName("forsen")
    private val readEvents = MutableSharedFlow<ChatEvent>(extraBufferCapacity = 16)
    private val userStateRepository = UserStateRepository(preferenceStore = mockk(relaxed = true))
    private val sendWaitRepository: SendWaitRepository = mockk(relaxed = true)
    private val chatMessageRepository: ChatMessageRepository = mockk(relaxed = true)
    private val eventSubEvents = MutableSharedFlow<EventSubMessage>(extraBufferCapacity = 16)
    private val chatConnector: ChatConnector = mockk()
    private val messageProcessor: MessageProcessor = mockk()
    private val authDataStore: AuthDataStore = mockk()
    private val dispatchersProvider: DispatchersProvider = mockk()

    @BeforeEach
    fun setup() {
        every { chatConnector.readEvents } returns readEvents
        every { chatConnector.writeEvents } returns MutableSharedFlow()
        every { chatConnector.pubSubEvents } returns MutableSharedFlow()
        every { chatConnector.eventSubEvents } returns eventSubEvents
        every { messageProcessor.isUserBlocked(any()) } returns false
        coEvery { messageProcessor.processIrcMessage(any(), any()) } answers { PrivMessage.parsePrivMessage(firstArg()) { null } }
        every { authDataStore.userName } returns UserName("flex3rs")
        every { dispatchersProvider.default } returns UnconfinedTestDispatcher()
        ChatEventProcessor(
            messageProcessor = messageProcessor,
            chatMessageRepository = chatMessageRepository,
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

    @Test
    fun `held message that became invalid is shown as expired`() {
        val json =
            """{"broadcaster_user_id":"1","broadcaster_user_login":"forsen","broadcaster_user_name":"forsen","user_id":"2","user_login":"flex3rs","user_name":"flex3rs","status":"invalid","message_id":"held","message":{"text":"hi"}}"""

        eventSubEvents.tryEmit(UserMessageUpdated(id = "1", timestamp = Instant.fromEpochMilliseconds(0), channelName = channel, data = Json.decodeFromString(json)))

        verify { chatMessageRepository.addMessages(channel, match { (it.single().message as AutomodMessage).status == AutomodMessage.Status.Expired }) }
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
