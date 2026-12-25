package com.flxrs.dankchat.data.repo.chat

import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.chat.ChatConnection
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.developer.ChatSendProtocol
import com.flxrs.dankchat.preferences.developer.DeveloperSettings
import com.flxrs.dankchat.preferences.developer.DeveloperSettingsDataStore
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChatConnectorTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val dispatchers =
        object : DispatchersProvider {
            override val default: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val main: CoroutineDispatcher = testDispatcher
            override val immediate: CoroutineDispatcher = testDispatcher
        }
    private val readConnection = mockk<ChatConnection>(relaxed = true) { every { connected } returns MutableStateFlow(false) }
    private val writeConnection = mockk<ChatConnection>(relaxed = true)
    private val channels = listOf("forsen".toUserName())

    @Test
    fun `irc sending opens both connections`() {
        createConnector(IRC).connectAndJoin(channels)

        verify(exactly = 1) { readConnection.connect() }
        verify(exactly = 1) { writeConnection.connect() }
    }

    @Test
    fun `helix sending opens only the read connection`() {
        val connector = createConnector(HELIX)

        connector.connectAndJoin(channels)
        connector.reconnect()
        connector.reconnectIfNecessary()
        connector.closeAndReconnect(channels)

        verify(exactly = 2) { readConnection.connect() }
        verify(exactly = 1) { readConnection.reconnect() }
        verify(exactly = 1) { readConnection.reconnectIfNecessary() }
        verify(exactly = 0) { writeConnection.connect() }
        verify(exactly = 0) { writeConnection.reconnect() }
        verify(exactly = 0) { writeConnection.reconnectIfNecessary() }
    }

    @Test
    fun `helix sending with bypassed commands keeps the write connection`() {
        createConnector(HELIX_WITH_BYPASS).connectAndJoin(channels)

        verify(exactly = 1) { writeConnection.connect() }
    }

    @Test
    fun `changing the settings opens and closes the write connection`() {
        val settings = MutableStateFlow(IRC)
        createConnector(settings).connectAndJoin(channels)
        clearMocks(writeConnection, answers = false)

        settings.value = HELIX
        verify(exactly = 1) { writeConnection.close() }

        settings.value = HELIX_WITH_BYPASS
        verify(exactly = 1) { writeConnection.connect() }

        settings.value = IRC
        verify(exactly = 1) { writeConnection.connect() }
        verify(exactly = 1) { writeConnection.close() }
    }

    @Test
    fun `changing the settings before the first connect opens nothing`() {
        val settings = MutableStateFlow(HELIX)
        createConnector(settings)

        settings.value = IRC

        verify(exactly = 0) { writeConnection.connect() }
    }

    private fun createConnector(settings: DeveloperSettings) = createConnector(MutableStateFlow(settings))

    private fun createConnector(settings: MutableStateFlow<DeveloperSettings>): ChatConnector {
        val dataStore =
            mockk<DeveloperSettingsDataStore> {
                every { currentSettings } returns settings
                every { current() } answers { settings.value }
            }
        return ChatConnector(
            readConnection = readConnection,
            writeConnection = writeConnection,
            pubSubManager = mockk(relaxed = true),
            eventSubManager = mockk(relaxed = true),
            developerSettingsDataStore = dataStore,
            dispatchersProvider = dispatchers,
        )
    }

    private companion object {
        val IRC = DeveloperSettings(chatSendProtocol = ChatSendProtocol.IRC)
        val HELIX = DeveloperSettings(chatSendProtocol = ChatSendProtocol.Helix)
        val HELIX_WITH_BYPASS = HELIX.copy(bypassCommandHandling = true)
    }
}
