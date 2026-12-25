package com.flxrs.dankchat.data.twitch.pubsub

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
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class PubSubConnectionTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var server: MockWebSocketServer

    @AfterEach
    fun cleanup() {
        scope.cancel()
        server.close()
    }

    @Test
    fun `connection that is closed while topics are sent is reconnected`() = runBlocking {
        server =
            MockWebSocketServer { socket, connectionNumber ->
                if (connectionNumber < LAST_CONNECTION) {
                    socket.close(1000, null)
                }
            }
        val connection = createConnection()

        connection.connect(topics(PubSubConnection.MAX_TOPICS))

        withTimeout(15.seconds) { server.connections.first { it == LAST_CONNECTION } }
        connection.close()
    }

    @Test
    fun `connection without a pong on resume is reconnected`() = runBlocking {
        server = MockWebSocketServer()
        val connection = createConnection(pongTimeout = 500.milliseconds)
        connection.connect(topics(1))
        awaitPing()

        connection.reconnectIfNecessary()

        withTimeout(10.seconds) { server.connections.first { it == 2 } }
        connection.close()
    }

    @Test
    fun `connection closed while waiting for a pong stays closed`() = runBlocking {
        server = MockWebSocketServer()
        val connection = createConnection(pongTimeout = 500.milliseconds)
        connection.connect(topics(1))
        awaitPing()

        connection.reconnectIfNecessary()
        connection.close()
        delay(1.seconds)

        assertEquals(expected = 1, actual = server.connections.value)
    }

    private suspend fun awaitPing() {
        withTimeout(10.seconds) { server.frames.first { frames -> frames.any { "PING" in it } } }
    }

    private fun topics(count: Int): Set<PubSubTopic> = List(count) {
        PubSubTopic.PointRedemptions(channelId = "$it".toUserId(), channelName = "channel$it".toUserName())
    }.toSet()

    private fun createConnection(pongTimeout: Duration = 10.seconds) = PubSubConnection(
        tag = "#0",
        client = server.httpClient.config { install(WebSockets) },
        scope = scope,
        oAuth = "",
        jsonFormat = Json,
        serviceActive = MutableStateFlow(true),
        pongTimeout = pongTimeout,
    )

    private companion object {
        const val LAST_CONNECTION = 4
    }
}
