package com.flxrs.dankchat.data.repo.channel

import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.api.helix.HelixApiClient
import com.flxrs.dankchat.data.api.helix.dto.ChannelSearchDto
import com.flxrs.dankchat.data.api.helix.dto.FollowedChannelDto
import com.flxrs.dankchat.data.api.helix.dto.StreamDto
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.auth.StartupValidation
import com.flxrs.dankchat.data.auth.StartupValidationHolder
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class FollowedChannelRepositoryTest {
    private val userId = UserId("1")
    private val helixApiClient: HelixApiClient = mockk()
    private val authDataStore: AuthDataStore = mockk { every { userIdString } returns userId }
    private val startupValidationHolder = StartupValidationHolder()
    private val repository = FollowedChannelRepository(helixApiClient, authDataStore, startupValidationHolder)

    @Test
    fun `live channels are unique and sorted by viewers`() = runTest {
        startupValidationHolder.update(StartupValidation.Validated)
        coEvery { helixApiClient.getFollowedStreams(userId) } returns Result.success(
            listOf(stream("forsen", viewers = 10), stream("nymn", viewers = 20), stream("forsen", viewers = 9)),
        )

        val channels = repository.loadLiveChannels().getOrThrow()

        assertEquals(listOf("nymn", "forsen"), channels.map { it.name.value })
    }

    @Test
    fun `followed channels are sorted by name`() = runTest {
        startupValidationHolder.update(StartupValidation.Validated)
        coEvery { helixApiClient.getFollowedChannels(userId) } returns Result.success(listOf(followed("xqc"), followed("forsen")))

        val channels = repository.loadFollowedChannels().getOrThrow()

        assertEquals(listOf("forsen", "xqc"), channels.map { it.name.value })
    }

    @Test
    fun `category of an offline search result is ignored`() = runTest {
        startupValidationHolder.update(StartupValidation.Validated)
        coEvery { helixApiClient.searchChannels("for") } returns Result.success(
            listOf(
                ChannelSearchDto(UserName("forsen"), DisplayName("Forsen"), isLive = true, category = "Tarkov"),
                ChannelSearchDto(UserName("fortnite"), DisplayName("Fortnite"), isLive = false, category = "Fortnite"),
            ),
        )

        val channels = repository.searchChannels("for").getOrThrow()

        assertEquals(listOf(ChannelLiveStatus.Live("Tarkov", viewerCount = null), ChannelLiveStatus.Offline), channels.map { it.status })
    }

    @Test
    fun `requests wait for the login validation`() = runTest {
        coEvery { helixApiClient.getFollowedStreams(userId) } returns Result.success(emptyList())

        val result = async { repository.loadLiveChannels() }
        runCurrent()
        coVerify(exactly = 0) { helixApiClient.getFollowedStreams(any()) }

        startupValidationHolder.update(StartupValidation.Validated)
        assertTrue(result.await().isSuccess)
    }

    private fun stream(
        name: String,
        viewers: Int,
    ) = StreamDto(viewerCount = viewers, userLogin = UserName(name), userName = DisplayName(name), startedAt = "")

    private fun followed(name: String) = FollowedChannelDto(
        broadcasterId = UserId(name),
        broadcasterLogin = UserName(name),
        broadcasterName = DisplayName(name),
        followedAt = "",
    )
}
