package com.flxrs.dankchat.data.repo.command

import androidx.annotation.StringRes
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.api.helix.HelixApiClient
import com.flxrs.dankchat.data.api.helix.HelixApiException
import com.flxrs.dankchat.data.api.helix.HelixError
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.repo.chat.UserState
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.command.TwitchCommandRepository
import com.flxrs.dankchat.data.twitch.message.RoomState
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.chat.ChatSettings
import com.flxrs.dankchat.preferences.chat.ChatSettingsDataStore
import com.flxrs.dankchat.preferences.developer.ChatSendProtocol
import com.flxrs.dankchat.preferences.developer.DeveloperSettings
import com.flxrs.dankchat.preferences.developer.DeveloperSettingsDataStore
import com.flxrs.dankchat.utils.TextResource
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
internal class CommandRepositoryTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val dispatchers =
        object : DispatchersProvider {
            override val default: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val main: CoroutineDispatcher = testDispatcher
            override val immediate: CoroutineDispatcher = testDispatcher
        }
    private val channel = "forsen".toUserName()
    private val helixApiClient: HelixApiClient = mockk()

    @Test
    fun `me and disconnect go over irc when sending via irc`() = runTest {
        val repository = createRepository(IRC)

        assertEquals(CommandResult.IrcCommand, repository.check("/me hello"))
        assertEquals(CommandResult.IrcCommand, repository.check("/disconnect"))
    }

    @Test
    fun `me is sent like a normal message when sending via helix`() = runTest {
        listOf(HELIX, HELIX_WITH_BYPASS).forEach { settings ->
            val repository = createRepository(settings)

            assertEquals(CommandResult.NotFound, repository.check("/me hello"))
            assertEquals(CommandResult.NotFound, repository.check(".me hello"))
        }
    }

    @Test
    fun `disconnect needs the irc write connection`() = runTest {
        assertEquals(CommandResult.UnknownCommand("/disconnect"), createRepository(HELIX).check("/disconnect"))
        assertEquals(CommandResult.IrcCommand, createRepository(HELIX_WITH_BYPASS).check("/disconnect"))
    }

    @Test
    fun `disconnect is only suggested while the irc write connection is used`() = runTest {
        val helixTriggers = createRepository(HELIX).getCommandTriggers(channel).first()

        assertContains(helixTriggers, "/me")
        assertFalse("/disconnect" in helixTriggers)
        assertContains(createRepository(IRC).getCommandTriggers(channel).first(), "/disconnect")
        assertContains(createRepository(HELIX_WITH_BYPASS).getCommandTriggers(channel).first(), "/disconnect")
    }

    @Test
    fun `failed request is not reported as offline or missing user`() = runTest {
        coEvery { helixApiClient.getStreams(any()) } returns Result.failure(IOException())
        coEvery { helixApiClient.getUserIdByName(any()) } returns Result.failure(IOException())
        val repository = createRepository(HELIX)

        assertEquals(response(R.string.cmd_error_unknown), repository.check("/uptime"))
        assertEquals(response(R.string.cmd_block_error, "nymn"), repository.check("/block nymn"))
        assertEquals(response(R.string.cmd_unblock_error, "nymn"), repository.check("/unblock nymn"))
    }

    @Test
    fun `offline channel and missing user are reported`() = runTest {
        coEvery { helixApiClient.getStreams(any()) } returns Result.success(emptyList())
        coEvery { helixApiClient.getUserIdByName(any()) } returns Result.failure(HelixApiException(HelixError.EmptyResponse, HttpStatusCode.OK, url = null))
        val repository = createRepository(HELIX)

        assertEquals(response(R.string.cmd_uptime_not_live), repository.check("/uptime"))
        assertEquals(response(R.string.cmd_block_not_found, "nymn"), repository.check("/block nymn"))
        assertEquals(response(R.string.cmd_unblock_not_found, "nymn"), repository.check("/unblock nymn"))
    }

    private fun response(
        @StringRes text: Int,
        vararg args: Any,
    ) = CommandResult.AcceptedWithResponse(TextResource.Res(text, args.toList().toImmutableList()))

    private suspend fun CommandRepository.check(message: String) = checkForCommands(message, channel, RoomState(channel = channel, channelId = UserId("1")), UserState())

    private fun createRepository(settings: DeveloperSettings): CommandRepository {
        val auth = mockk<AuthDataStore> { every { isLoggedIn } returns true }
        val developerSettingsDataStore =
            mockk<DeveloperSettingsDataStore> {
                every { current() } returns settings
                every { this@mockk.settings } returns flowOf(settings)
            }
        val chatSettingsDataStore =
            mockk<ChatSettingsDataStore> {
                every { commands } returns flowOf(emptyList())
                every { this@mockk.settings } returns MutableStateFlow(ChatSettings(suggestionTypes = emptyList()))
            }
        return CommandRepository(
            ignoresRepository = mockk(),
            twitchCommandRepository = TwitchCommandRepository(mockk(), auth, mockk()),
            helixApiClient = helixApiClient,
            supibotApiClient = mockk(),
            chatSettingsDataStore = chatSettingsDataStore,
            developerSettingsDataStore = developerSettingsDataStore,
            authDataStore = auth,
            backgroundDataLoader = mockk(),
            dispatchersProvider = dispatchers,
        )
    }

    private companion object {
        val IRC = DeveloperSettings(chatSendProtocol = ChatSendProtocol.IRC)
        val HELIX = DeveloperSettings(chatSendProtocol = ChatSendProtocol.Helix)
        val HELIX_WITH_BYPASS = HELIX.copy(bypassCommandHandling = true)
    }
}
