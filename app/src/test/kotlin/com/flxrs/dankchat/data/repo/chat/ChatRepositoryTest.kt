package com.flxrs.dankchat.data.repo.chat

import com.flxrs.dankchat.data.api.helix.HelixApiClient
import com.flxrs.dankchat.data.api.helix.dto.UserEmoteDto
import com.flxrs.dankchat.data.chat.ChatItem
import com.flxrs.dankchat.data.repo.emote.EmoteRepository
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.message.WhisperMessage
import com.flxrs.dankchat.di.DispatchersProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class ChatRepositoryTest {
    private val helixApiClient: HelixApiClient =
        mockk {
            every { getUserEmotesFlow(any()) } returns flowOf(listOf(UserEmoteDto(id = "25", name = "Kappa", emoteType = "globals", emoteSetId = "0", ownerId = "0")))
        }
    private val dispatchersProvider: DispatchersProvider =
        mockk {
            every { default } returns Dispatchers.Unconfined
            every { io } returns Dispatchers.Unconfined
        }
    private val emoteRepository = EmoteRepository(helixApiClient, mockk(), mockk(), mockk(relaxed = true) { coEvery { read(any()) } returns null }, dispatchersProvider)
    private val sentWhisper = slot<ChatItem>()
    private val repository =
        ChatRepository(
            chatChannelProvider = mockk { every { channels } returns MutableStateFlow(null) },
            chatMessageRepository = mockk(relaxed = true),
            chatConnector = mockk(),
            chatNotificationRepository = mockk { every { addWhisper(capture(sentWhisper)) } returns Unit },
            chatEventProcessor = mockk(),
            userStateRepository = mockk { every { userState } returns MutableStateFlow(UserState(userId = "1".toUserId(), displayName = "forsen".toDisplayName())) },
            usersRepository = mockk(relaxed = true),
            pinnedMessageRepository = mockk(),
            emoteRepository = emoteRepository,
            channelRepository = mockk(),
            messageProcessor = mockk(),
            chatMessageSender = mockk(),
            authDataStore = mockk { every { userName } returns "forsen".toUserName() },
            chatSettingsDataStore = mockk(),
            messageRateTracker = mockk(),
            recentMessagesHandler = mockk(),
        )

    @Test
    fun `sent whisper keeps its Twitch emotes when emotes are loaded again`() = runTest {
        emoteRepository.loadUserEmotes("1".toUserId()).getOrThrow()

        repository.fakeWhisperIfNecessary("/w nymn 😂😂 Kappa hi Kappa")

        val whisper = assertIs<WhisperMessage>(sentWhisper.captured.message)
        val reloaded = assertIs<WhisperMessage>(emoteRepository.parseEmotesAndBadges(whisper))
        listOf(whisper, reloaded).forEach { message ->
            assertEquals(listOf("Kappa", "Kappa"), message.emotes.map { message.message.substring(it.position.first, it.position.last) })
        }
    }
}
