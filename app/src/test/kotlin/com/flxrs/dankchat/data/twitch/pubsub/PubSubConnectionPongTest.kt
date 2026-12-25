package com.flxrs.dankchat.data.twitch.pubsub

import android.app.Application
import com.flxrs.dankchat.data.MockWebSocketServer
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import io.ktor.client.plugins.websocket.WebSockets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// org.json needs Robolectric
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PubSubConnectionPongTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val server =
        MockWebSocketServer(
            onFrame = { socket, text ->
                if ("PING" in text) {
                    socket.send("""{"type":"PONG"}""")
                }
            },
        )

    @After
    fun cleanup() {
        scope.cancel()
        server.close()
    }

    @Test
    fun `connection with a pong on resume is kept`() {
        runBlocking {
            val connection =
                PubSubConnection(
                    tag = "#0",
                    client = server.httpClient.config { install(WebSockets) },
                    scope = scope,
                    oAuth = "",
                    jsonFormat = Json,
                    serviceActive = MutableStateFlow(true),
                    pongTimeout = 500.milliseconds,
                )
            connection.connect(setOf(PubSubTopic.PointRedemptions(channelId = "1".toUserId(), channelName = "channel".toUserName())))
            awaitPings(1)

            connection.reconnectIfNecessary()
            awaitPings(2)
            delay(1.seconds)

            assertEquals(expected = 1, actual = server.connections.value)
            connection.close()
        }
    }

    private suspend fun awaitPings(count: Int) {
        withTimeout(10.seconds) { server.frames.first { frames -> frames.count { "PING" in it } >= count } }
    }
}
