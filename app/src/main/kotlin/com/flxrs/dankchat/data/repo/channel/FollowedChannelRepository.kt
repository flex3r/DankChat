package com.flxrs.dankchat.data.repo.channel

import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.api.helix.HelixApiClient
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.auth.StartupValidationHolder
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single

private val logger = KotlinLogging.logger("FollowedChannelRepository")

@Single
class FollowedChannelRepository(
    private val helixApiClient: HelixApiClient,
    private val authDataStore: AuthDataStore,
    private val startupValidationHolder: StartupValidationHolder,
) {
    /** Followed channels that are live, most viewers first. */
    suspend fun loadLiveChannels(): Result<List<ChannelListing>> = withUserId(helixApiClient::getFollowedStreams)
        .map { streams ->
            streams
                // Viewer counts change between two pages, so a stream can be part of both
                .distinctBy { it.userLogin }
                .sortedByDescending { it.viewerCount }
                .map {
                    ChannelListing(
                        name = it.userLogin,
                        displayName = it.userName,
                        status = ChannelLiveStatus.Live(it.category?.ifBlank { null }, it.viewerCount),
                    )
                }
        }.onFailure { logger.error { "Failed to load followed streams: ${it.message}" } }

    /** All followed channels sorted by name, without their live status. */
    suspend fun loadFollowedChannels(): Result<List<ChannelListing>> = withUserId(helixApiClient::getFollowedChannels)
        .map { channels ->
            channels
                .distinctBy { it.broadcasterLogin }
                .sortedBy { it.broadcasterLogin.value }
                .map { ChannelListing(name = it.broadcasterLogin, displayName = it.broadcasterName) }
        }.onFailure { logger.error { "Failed to load followed channels: ${it.message}" } }

    suspend fun searchChannels(query: String): Result<List<ChannelListing>> {
        startupValidationHolder.awaitResolved()
        return helixApiClient
            .searchChannels(query)
            .map { channels ->
                channels
                    .distinctBy { it.broadcasterLogin }
                    .map {
                        ChannelListing(
                            name = it.broadcasterLogin,
                            displayName = it.displayName,
                            avatarUrl = it.avatarUrl?.ifBlank { null },
                            status = when {
                                it.isLive -> ChannelLiveStatus.Live(it.category?.ifBlank { null }, viewerCount = null)
                                else -> ChannelLiveStatus.Offline
                            },
                        )
                    }
            }.onFailure { logger.error { "Failed to search channels: ${it.message}" } }
    }

    private suspend fun <T> withUserId(request: suspend (UserId) -> Result<List<T>>): Result<List<T>> {
        startupValidationHolder.awaitResolved()
        val userId = authDataStore.userIdString ?: return Result.failure(IllegalStateException("Missing user id"))
        return request(userId)
    }
}
