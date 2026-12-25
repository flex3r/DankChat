package com.flxrs.dankchat.data.twitch.pubsub

import com.flxrs.dankchat.data.MockWebSocketServer
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import io.ktor.client.plugins.websocket.WebSockets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.seconds

internal class PubSubConnectionTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val server =
        MockWebSocketServer { socket, connectionNumber ->
            if (connectionNumber < LAST_CONNECTION) {
                socket.close(1000, null)
            }
        }

    @AfterEach
    fun cleanup() {
        scope.cancel()
        server.close()
    }

    @Test
    fun `connection that is closed while topics are sent is reconnected`() = runBlocking {
        val topics =
            List(PubSubConnection.MAX_TOPICS) {
                PubSubTopic.PointRedemptions(channelId = "$it".toUserId(), channelName = "channel$it".toUserName())
            }.toSet()
        val connection =
            PubSubConnection(
                tag = "#0",
                client = server.httpClient.config { install(WebSockets) },
                scope = scope,
                oAuth = "",
                jsonFormat = Json,
                serviceActive = MutableStateFlow(true),
            )

        connection.connect(topics)

        withTimeout(15.seconds) { server.connections.first { it == LAST_CONNECTION } }
        connection.close()
    }

    private companion object {
        const val LAST_CONNECTION = 4
    }
}
