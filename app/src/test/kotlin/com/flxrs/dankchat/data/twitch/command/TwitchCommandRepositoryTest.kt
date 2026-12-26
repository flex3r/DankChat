package com.flxrs.dankchat.data.twitch.command

import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.api.helix.HelixApiClient
import com.flxrs.dankchat.data.api.helix.HelixApiException
import com.flxrs.dankchat.data.api.helix.HelixError
import com.flxrs.dankchat.data.api.helix.dto.BanRequestDataDto
import com.flxrs.dankchat.data.api.helix.dto.BanRequestDto
import com.flxrs.dankchat.data.api.helix.dto.ChatSettingsRequestDto
import com.flxrs.dankchat.data.api.helix.dto.MarkerDto
import com.flxrs.dankchat.data.api.helix.dto.ModifyChannelRequestDto
import com.flxrs.dankchat.data.api.helix.dto.StreamCategoryDto
import com.flxrs.dankchat.data.api.helix.dto.UserDto
import com.flxrs.dankchat.data.api.helix.dto.WarnRequestDataDto
import com.flxrs.dankchat.data.api.helix.dto.WarnRequestDto
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.repo.ShieldModeRepository
import com.flxrs.dankchat.data.repo.command.CommandResult
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.message.RoomState
import com.flxrs.dankchat.data.twitch.message.RoomStateTag
import com.flxrs.dankchat.utils.TextResource
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.test.assertEquals

internal class TwitchCommandRepositoryTest {
    private val helixApiClient: HelixApiClient = mockk()
    private val authDataStore: AuthDataStore = mockk {
        every { userIdString } returns "current-user".toUserId()
    }
    private val repository = TwitchCommandRepository(
        helixApiClient = helixApiClient,
        authDataStore = authDataStore,
        shieldModeRepository = mockk(),
    )

    @Test
    fun `settitle updates the channel with the full title`() = runTest {
        coEvery {
            helixApiClient.patchChannel("channel-id".toUserId(), ModifyChannelRequestDto(title = "A new title"))
        } returns Result.success(Unit)

        val result = repository.handleTwitchCommand(
            TwitchCommand.SetTitle,
            context(trigger = "/settitle", args = listOf("A", "new", "title")),
        )

        assertEquals(
            CommandResult.AcceptedTwitchCommand(
                TwitchCommand.SetTitle,
                TextResource.Res(R.string.cmd_success_set_title, persistentListOf("A new title")),
            ),
            result,
        )
    }

    @Test
    fun `setgame prefers an exact case insensitive category match`() = runTest {
        val partial = StreamCategoryDto(id = "1", name = "Just Chatting Together")
        val exact = StreamCategoryDto(id = "2", name = "Just Chatting")
        coEvery { helixApiClient.searchCategories("just chatting") } returns Result.success(listOf(partial, exact))
        coEvery {
            helixApiClient.patchChannel("channel-id".toUserId(), ModifyChannelRequestDto(gameId = exact.id))
        } returns Result.success(Unit)

        val result = repository.handleTwitchCommand(
            TwitchCommand.SetGame,
            context(trigger = "/setgame", args = listOf("just", "chatting")),
        )

        assertEquals(
            CommandResult.AcceptedTwitchCommand(
                TwitchCommand.SetGame,
                TextResource.Res(R.string.cmd_success_set_game, persistentListOf(exact.name)),
            ),
            result,
        )
        coVerify(exactly = 1) {
            helixApiClient.patchChannel("channel-id".toUserId(), ModifyChannelRequestDto(gameId = exact.id))
        }
    }

    @Test
    fun `setgame reports when no category matches`() = runTest {
        coEvery { helixApiClient.searchCategories("missing game") } returns Result.success(emptyList())

        val result = repository.handleTwitchCommand(
            TwitchCommand.SetGame,
            context(trigger = "/setgame", args = listOf("missing", "game")),
        )

        assertEquals(
            CommandResult.AcceptedTwitchCommand(
                TwitchCommand.SetGame,
                TextResource.Res(R.string.cmd_game_not_found),
            ),
            result,
        )
        coVerify(exactly = 0) { helixApiClient.patchChannel(any(), any()) }
    }

    @Test
    fun `warn requires a reason`() = runTest {
        val result = repository.handleTwitchCommand(
            TwitchCommand.Warn,
            context(trigger = "/warn", args = listOf("forsen")),
        )

        assertEquals(
            CommandResult.AcceptedTwitchCommand(
                TwitchCommand.Warn,
                TextResource.Res(R.string.cmd_usage_warn, persistentListOf("/warn")),
            ),
            result,
        )
        coVerify(exactly = 0) { helixApiClient.getUserByName(any()) }
    }

    @Test
    fun `warn sends the full reason`() = runTest {
        val target = mockk<UserDto> {
            every { id } returns "target-id".toUserId()
            every { displayName } returns "Forsen".toDisplayName()
        }
        coEvery { helixApiClient.getUserByName("forsen".toUserName()) } returns Result.success(target)
        coEvery {
            helixApiClient.postWarning(
                "channel-id".toUserId(),
                "current-user".toUserId(),
                WarnRequestDto(WarnRequestDataDto("target-id".toUserId(), "stop doing that")),
            )
        } returns Result.success(Unit)

        val result = repository.handleTwitchCommand(
            TwitchCommand.Warn,
            context(trigger = "/warn", args = listOf("forsen", "stop", "doing", "that")),
        )

        assertEquals(CommandResult.AcceptedTwitchCommand(TwitchCommand.Warn), result)
    }

    @Test
    fun `ban accepts a target typed as a mention`() = runTest {
        val target = mockk<UserDto> {
            every { id } returns "target-id".toUserId()
            every { displayName } returns "Forsen".toDisplayName()
        }
        coEvery { helixApiClient.getUserByName("forsen".toUserName()) } returns Result.success(target)
        coEvery {
            helixApiClient.postBan(
                "channel-id".toUserId(),
                "current-user".toUserId(),
                BanRequestDto(BanRequestDataDto("target-id".toUserId(), duration = null, reason = null)),
            )
        } returns Result.success(Unit)

        val result = repository.handleTwitchCommand(
            TwitchCommand.Ban,
            context(trigger = "/ban", args = listOf("@forsen,")),
        )

        assertEquals(CommandResult.AcceptedTwitchCommand(TwitchCommand.Ban), result)
    }

    @Test
    fun `failed user lookup is not reported as a missing user`() = runTest {
        val rateLimited = HelixApiException(HelixError.RateLimited, HttpStatusCode.TooManyRequests, url = null)
        coEvery { helixApiClient.getUserByName("forsen".toUserName()) } returns Result.failure(IOException()) andThen Result.failure(rateLimited)

        val responses =
            List(size = 2) {
                repository.handleTwitchCommand(TwitchCommand.Ban, context(trigger = "/ban", args = listOf("forsen")))
            }

        val expected =
            listOf(R.string.cmd_error_unknown, R.string.cmd_error_rate_limited).map {
                CommandResult.AcceptedTwitchCommand(TwitchCommand.Ban, TextResource.Res(R.string.cmd_fail_ban, persistentListOf(TextResource.Res(it))))
            }
        assertEquals(expected, responses)
    }

    @Test
    fun `missing or impossible user is reported as such`() = runTest {
        val missing = HelixApiException(HelixError.EmptyResponse, HttpStatusCode.OK, url = null)
        val impossible = HelixApiException(HelixError.Forwarded, HttpStatusCode.BadRequest, url = null)
        coEvery { helixApiClient.getUserByName("forsen".toUserName()) } returnsMany listOf(missing, impossible, missing).map { Result.failure(it) }

        repeat(times = 2) {
            assertEquals(
                CommandResult.AcceptedTwitchCommand(TwitchCommand.Ban, TextResource.Res(R.string.cmd_error_no_user_matching)),
                repository.handleTwitchCommand(TwitchCommand.Ban, context(trigger = "/ban", args = listOf("forsen"))),
            )
        }
        assertEquals(
            CommandResult.AcceptedTwitchCommand(TwitchCommand.Raid, TextResource.Res(R.string.cmd_raid_invalid_username, persistentListOf("forsen"))),
            repository.handleTwitchCommand(TwitchCommand.Raid, context(trigger = "/raid", args = listOf("forsen"))),
        )
    }

    @Test
    fun `followers takes a number without unit as minutes`() = runTest {
        val request = ChatSettingsRequestDto(followerMode = true, followerModeDuration = 10)
        coEvery { helixApiClient.patchChatSettings("channel-id".toUserId(), "current-user".toUserId(), request) } returns Result.success(mockk())

        val result = repository.handleTwitchCommand(
            TwitchCommand.Followers,
            context(trigger = "/followers", args = listOf("10")),
        )

        assertEquals(CommandResult.AcceptedTwitchCommand(TwitchCommand.Followers), result)
    }

    @Test
    fun `followers reports the current duration when it is zero`() = runTest {
        val context = context(trigger = "/followers", args = listOf("0"))
        val roomState = context.roomState.copy(tags = context.roomState.tags + (RoomStateTag.FOLLOW to 0))

        val result = repository.handleTwitchCommand(TwitchCommand.Followers, context.copy(roomState = roomState))

        assertEquals(
            CommandResult.AcceptedTwitchCommand(
                TwitchCommand.Followers,
                TextResource.Res(R.string.cmd_room_already_followers, persistentListOf("0m")),
            ),
            result,
        )
    }

    @Test
    fun `marker leaves out an empty description`() = runTest {
        val marker = MarkerDto(id = "1", description = "", createdAt = "2026-12-26T10:00:00Z", positionSeconds = 89)
        coEvery { helixApiClient.postMarker(any()) } returns Result.success(marker)

        val result = repository.handleTwitchCommand(TwitchCommand.Marker, context(trigger = "/marker", args = emptyList()))

        assertEquals(
            CommandResult.AcceptedTwitchCommand(
                TwitchCommand.Marker,
                TextResource.Res(R.string.cmd_success_marker, persistentListOf("1m 29s", "")),
            ),
            result,
        )
    }

    private fun context(
        trigger: String,
        args: List<String>,
    ): CommandContext {
        val channel = "forsen".toUserName()
        val channelId = "channel-id".toUserId()
        return CommandContext(
            trigger = trigger,
            channel = channel,
            channelId = channelId,
            roomState = RoomState(channel, channelId),
            originalMessage = (listOf(trigger) + args).joinToString(" "),
            args = args,
        )
    }
}
