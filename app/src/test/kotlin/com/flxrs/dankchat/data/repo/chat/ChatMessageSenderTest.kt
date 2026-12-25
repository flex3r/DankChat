package com.flxrs.dankchat.data.repo.chat

import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.api.helix.HelixApiClient
import com.flxrs.dankchat.data.api.helix.dto.DropReasonDto
import com.flxrs.dankchat.data.api.helix.dto.SendChatMessageRequestDto
import com.flxrs.dankchat.data.api.helix.dto.SendChatMessageResponseDto
import com.flxrs.dankchat.data.repo.channel.Channel
import com.flxrs.dankchat.data.repo.channel.ChannelRepository
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.message.SystemMessageType
import com.flxrs.dankchat.preferences.developer.ChatSendProtocol
import com.flxrs.dankchat.preferences.developer.DeveloperSettings
import com.flxrs.dankchat.preferences.developer.DeveloperSettingsDataStore
import com.flxrs.dankchat.utils.extensions.INVISIBLE_CHAR
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChatMessageSenderTest {
    private val channel = "forsen".toUserName()

    @Test
    fun `repeated messages alternate without accumulating spaces`() = assertAlternating("forsenE forsenE", "forsenE  forsenE")

    @Test
    fun `single word messages alternate the invisible suffix`() = assertAlternating("forsenE", "forsenE $INVISIBLE_CHAR")

    @Test
    fun `action messages preserve the command separator`() = assertAlternating("/me forsenE forsenE", "/me forsenE  forsenE")

    @Test
    fun `intentional extra spaces are preserved`() = assertAlternating("forsenE  forsenE", "forsenE   forsenE")

    @Test
    fun `messages with multiple gaps alternate only the first gap`() = assertAlternating("forsenE forsenE forsenE", "forsenE  forsenE forsenE")

    @Test
    fun `action messages without content gaps alternate the invisible suffix`() = assertAlternating("/me forsenE", "/me forsenE $INVISIBLE_CHAR")

    @Test
    fun `line breaks are collapsed so pasted text stays one IRC command`() = runTest {
        val sentMessages = mutableListOf<String>()
        val sender = createSender(sentMessages, lastTyped = mutableMapOf())

        sender.send("forsen".toUserName(), "first line\r\nPART #forsen\nlast line")

        assertEquals(listOf("PRIVMSG #forsen :first line PART #forsen last line"), sentMessages)
    }

    @Test
    fun `undelivered messages post a not sent notice`() = runTest {
        val repository = mockk<ChatMessageRepository>(relaxed = true)
        val sender = createSender(mutableListOf(), lastTyped = mutableMapOf(), chatMessageRepository = repository, delivered = false)

        sender.send(channel, "forsenE")

        verify { repository.addSystemMessage(channel, SystemMessageType.SendNotDelivered) }
        verify(exactly = 0) { repository.incrementSentMessageCount(any()) }
    }

    @Test
    fun `failed helix messages stay in the input history`() = runTest {
        val helix = HelixSetup { Result.failure(IllegalStateException("failed")) }

        helix.sender.send(channel, "forsenE")

        verify { helix.processor.addMessageToHistory(channel, "forsenE") }
        verify(exactly = 0) { helix.processor.setLastMessage(any(), any(), any()) }
    }

    @Test
    fun `helix messages of a channel wait for the previous one`() = runTest {
        val firstResponse = CompletableDeferred<Unit>()
        val helix =
            HelixSetup { request ->
                if (request.message == "first") {
                    firstResponse.await()
                }
                SENT
            }

        launch { helix.sender.send(channel, "first") }
        launch { helix.sender.send(channel, "second") }
        launch { helix.sender.send("Iore".toUserName(), "other channel") }
        runCurrent()
        assertEquals(listOf("first", "other channel"), helix.requestedMessages)

        firstResponse.complete(Unit)
        runCurrent()
        assertEquals(listOf("first", "other channel", "second"), helix.requestedMessages)
    }

    @Test
    fun `quickly repeated helix messages bypass the duplicate check`() = runTest {
        val helix =
            HelixSetup {
                delay(100.milliseconds)
                SENT
            }

        List(2) { launch { helix.sender.send(channel, "forsenE") } }.joinAll()

        assertEquals(listOf("forsenE", "forsenE $INVISIBLE_CHAR"), helix.requestedMessages)
    }

    @Test
    fun `repeated helix messages do not wait for the previous one`() = runTest {
        val response = CompletableDeferred<Unit>()
        val helix =
            HelixSetup {
                response.await()
                SENT
            }

        repeat(3) { launch { helix.sender.send(channel, "forsenE", isRepeated = true) } }
        runCurrent()

        assertEquals(3, helix.requestedMessages.size)
        response.complete(Unit)
    }

    @Test
    fun `held messages are only reported once`() = runTest {
        val held = SystemMessageType.SendDropped("held", "automod_held")
        val helix = HelixSetup { dropped("automod_held", "held") }

        every { helix.connector.connectedAndHasUserMessageTopic } returns true
        helix.sender.send(channel, "forsenE")
        verify(exactly = 0) { helix.repository.addSystemMessage(any(), any()) }

        every { helix.connector.connectedAndHasUserMessageTopic } returns false
        helix.sender.send(channel, "forsenE")
        verify(exactly = 1) { helix.repository.addSystemMessage(channel, held) }
    }

    @Test
    fun `rejected messages are reported while held messages come from eventsub`() = runTest {
        val helix = HelixSetup { dropped("msg_rejected", "rejected") }
        every { helix.connector.connectedAndHasUserMessageTopic } returns true

        helix.sender.send(channel, "forsenE")

        verify(exactly = 1) { helix.repository.addSystemMessage(channel, SystemMessageType.SendDropped("rejected", "msg_rejected")) }
    }

    @Test
    fun `helix messages dropped by a timeout start the countdown`() = runTest {
        val helix = HelixSetup { dropped("user_timed_out", "You are timed out for 600 more seconds.") }

        helix.sender.send(channel, "forsenE")

        assertEquals(600, helix.sendWaitRepository.getRemainingSeconds(channel).first())
    }

    private class HelixSetup(
        respond: suspend (SendChatMessageRequestDto) -> Result<SendChatMessageResponseDto>,
    ) {
        val requestedMessages = mutableListOf<String>()
        val processor = mockk<ChatEventProcessor>(relaxed = true)
        val repository = mockk<ChatMessageRepository>(relaxed = true)
        val connector = mockk<ChatConnector>(relaxed = true)
        val sendWaitRepository = SendWaitRepository()
        val sender: ChatMessageSender

        init {
            val lastSent = mutableMapOf<String, String>()
            every { processor.getLastMessage(any()) } answers { lastSent[firstArg()] }
            every { processor.setLastMessage(any(), any(), any()) } answers { lastSent[firstArg()] = secondArg() }
            val channelRepository = mockk<ChannelRepository>()
            coEvery { channelRepository.getChannel(any<UserName>()) } returns
                Channel(id = UserId("2"), name = "forsen".toUserName(), displayName = DisplayName("forsen"), avatarUrl = null)
            val helixApiClient = mockk<HelixApiClient>()
            coEvery { helixApiClient.postChatMessage(any()) } coAnswers {
                val request = firstArg<SendChatMessageRequestDto>()
                requestedMessages += request.message
                respond(request)
            }
            sender =
                ChatMessageSender(
                    chatConnector = connector,
                    helixApiClient = helixApiClient,
                    channelRepository = channelRepository,
                    authDataStore = mockk { every { userIdString } returns UserId("1") },
                    chatMessageRepository = repository,
                    chatEventProcessor = processor,
                    developerSettingsDataStore = mockk { every { current() } returns DeveloperSettings(chatSendProtocol = ChatSendProtocol.Helix) },
                    sendWaitRepository = sendWaitRepository,
                )
        }
    }

    private fun assertAlternating(
        message: String,
        bypassed: String,
    ) = runTest {
        val sentMessages = mutableListOf<String>()
        val lastTyped = mutableMapOf<String, String>()
        val sender = createSender(sentMessages, lastTyped)

        repeat(6) { sender.send(channel, message) }

        assertEquals(List(6) { "PRIVMSG #forsen :${if (it % 2 == 0) message else bypassed}" }, sentMessages)
        assertEquals(message, lastTyped[channel.value])

        sender.send("Iore".toUserName(), message)
        assertEquals("PRIVMSG #Iore :$message", sentMessages.last())
        sender.send(channel, "different message")
        assertEquals("PRIVMSG #forsen :different message", sentMessages.last())
    }

    private fun createSender(
        sentMessages: MutableList<String>,
        lastTyped: MutableMap<String, String>,
        chatMessageRepository: ChatMessageRepository = mockk(relaxed = true),
        delivered: Boolean = true,
    ): ChatMessageSender {
        val connector = mockk<ChatConnector>()
        val processor = mockk<ChatEventProcessor>()
        val settings = mockk<DeveloperSettingsDataStore>()
        val lastSent = mutableMapOf<String, String>()
        every { settings.current() } returns DeveloperSettings(chatSendProtocol = ChatSendProtocol.IRC)
        every { processor.getLastMessage(any()) } answers { lastSent[firstArg()] }
        every { processor.setLastMessage(any(), any(), any()) } answers {
            lastSent[firstArg()] = secondArg()
            lastTyped[firstArg()] = thirdArg()
        }
        coEvery { connector.sendRaw(any()) } answers {
            sentMessages.add(firstArg())
            delivered
        }
        return ChatMessageSender(
            chatConnector = connector,
            helixApiClient = mockk(),
            channelRepository = mockk(),
            authDataStore = mockk(),
            chatMessageRepository = chatMessageRepository,
            chatEventProcessor = processor,
            developerSettingsDataStore = settings,
            sendWaitRepository = SendWaitRepository(),
        )
    }

    private companion object {
        val SENT = Result.success(SendChatMessageResponseDto(messageId = "id", isSent = true))

        fun dropped(
            code: String,
            message: String,
        ) = Result.success(SendChatMessageResponseDto(messageId = "", isSent = false, dropReason = DropReasonDto(code, message)))
    }
}
