package com.flxrs.dankchat.data.api.seventv

import com.flxrs.dankchat.data.MockWebSocketServer
import com.flxrs.dankchat.data.api.seventv.eventapi.SevenTVEventApiClient
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.battery.BatterySaverDelay
import com.flxrs.dankchat.preferences.battery.BatterySettings
import com.flxrs.dankchat.preferences.battery.BatterySettingsDataStore
import com.flxrs.dankchat.preferences.chat.ChatSettings
import com.flxrs.dankchat.preferences.chat.ChatSettingsDataStore
import com.flxrs.dankchat.utils.AppLifecycleListener
import com.flxrs.dankchat.utils.AppLifecycleListener.AppLifecycle
import com.flxrs.dankchat.utils.ForegroundServiceState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class SevenTVEventApiClientTest {
    private val chatSettings = MutableStateFlow(ChatSettings(sevenTVLiveEmoteUpdates = false))
    private val appState = MutableStateFlow<AppLifecycle>(AppLifecycle.Foreground)

    private lateinit var server: MockWebSocketServer
    private lateinit var client: SevenTVEventApiClient

    @AfterEach
    fun cleanup() {
        client.close()
        server.close()
    }

    @Test
    fun `subscriptions made while live updates are off are sent once they are turned on`() = runBlocking {
        connect()
        client.subscribeUser("user")
        client.subscribeEmoteSet("set")

        chatSettings.value = ChatSettings(sevenTVLiveEmoteUpdates = true)

        val frames = withTimeout(10.seconds) { server.frames.first { it.size >= 2 } }
        assertTrue(frames.any { "\"user\"" in it })
        assertTrue(frames.any { "\"set\"" in it })
    }

    @Test
    fun `background delay does not close the connection after the app returned`() = runBlocking {
        connect()
        chatSettings.value = ChatSettings(sevenTVLiveEmoteUpdates = true)
        awaitConnected()

        appState.value = AppLifecycle.Background
        delay(BACKGROUND_DELAY + 1.seconds)
        appState.value = AppLifecycle.Foreground
        client.reconnectIfNecessary()
        delay(BACKGROUND_DELAY + 2.seconds)

        assertTrue(client.status().connected)
    }

    @Test
    fun `connection that is closed while subscriptions are sent is reconnected`() = runBlocking {
        connect { connectionNumber -> connectionNumber < LAST_CONNECTION }
        repeat(SUBSCRIPTIONS) { client.subscribeEmoteSet("set-$it") }

        chatSettings.value = ChatSettings(sevenTVLiveEmoteUpdates = true)

        withTimeout(15.seconds) { server.connections.first { it == LAST_CONNECTION } }
        awaitConnected()
    }

    private suspend fun awaitConnected() = withTimeout(10.seconds) {
        while (!client.status().connected) {
            delay(20.milliseconds)
        }
    }

    private fun connect(closeAfterHello: (connectionNumber: Int) -> Boolean = { false }) {
        server =
            MockWebSocketServer { socket, connectionNumber ->
                socket.send("""{"op":1,"d":{"heartbeat_interval":45000,"session_id":"id"}}""")
                if (closeAfterHello(connectionNumber)) {
                    socket.close(1000, null)
                }
            }
        val delay = mockk<BatterySaverDelay> { every { duration } returns BACKGROUND_DELAY }
        client =
            SevenTVEventApiClient(
                httpClient = server.httpClient,
                chatSettingsDataStore =
                    mockk<ChatSettingsDataStore> {
                        every { settings } returns chatSettings
                        every { debouncedSevenTvLiveEmoteUpdates } returns chatSettings.map { it.sevenTVLiveEmoteUpdates }
                    },
                batterySettingsDataStore = mockk<BatterySettingsDataStore> { every { settings } returns flowOf(BatterySettings(backgroundDelay = delay)) },
                appLifecycleListener = mockk<AppLifecycleListener> { every { appState } returns this@SevenTVEventApiClientTest.appState },
                foregroundServiceState = ForegroundServiceState(),
                defaultJson = Json { ignoreUnknownKeys = true },
                dispatchersProvider = mockk<DispatchersProvider> { every { default } returns Dispatchers.Default },
            )
    }

    private companion object {
        val BACKGROUND_DELAY = 1.seconds
        const val SUBSCRIPTIONS = 100
        const val LAST_CONNECTION = 5
    }
}
