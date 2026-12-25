package com.flxrs.dankchat.domain

import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.api.helix.HelixApiClient
import com.flxrs.dankchat.data.api.helix.dto.UserDto
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.irc.IrcMessage
import com.flxrs.dankchat.data.repo.channel.ChannelRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class GetChannelsUseCaseTest {
    private val channel = UserName("forsen")
    private val userDto =
        UserDto(
            id = UserId("22484632"),
            name = channel,
            displayName = DisplayName("Forsen"),
            type = "",
            broadcasterType = "partner",
            description = "",
            avatarUrl = "https://example.com/avatar.png",
            offlineImageUrl = "",
            viewCount = 0,
            createdAt = "",
        )
    private val helixApiClient: HelixApiClient = mockk { coEvery { getUserByName(channel) } returns Result.success(userDto) }
    private val authDataStore: AuthDataStore = mockk()
    private val channelRepository = ChannelRepository(mockk(), helixApiClient, authDataStore, mockk { every { io } returns Dispatchers.Unconfined })
    private val getChannels = GetChannelsUseCase(channelRepository)

    @Test
    fun `channel resolved while logged out gets its avatar and name after the login`() = runTest {
        every { authDataStore.isLoggedIn } returns false
        channelRepository.initRoomState(channel)
        channelRepository.handleRoomState(IrcMessage.parse("@room-id=22484632 :tmi.twitch.tv ROOMSTATE #forsen"))

        assertEquals(listOf(userDto.id), getChannels(listOf(channel)).map { it.id })

        every { authDataStore.isLoggedIn } returns true
        val resolved = channelRepository.getChannel(channel)
        assertEquals(expected = userDto.avatarUrl, actual = resolved?.avatarUrl)
        assertEquals(expected = userDto.displayName, actual = resolved?.displayName)
    }
}
