package com.flxrs.dankchat.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/** Accepts websocket connections of clients with a fixed url, [httpClient] sends all of their requests here. */
class MockWebSocketServer(
    maxConnections: Int = 5,
    private val onFrame: (socket: WebSocket, text: String) -> Unit = { _, _ -> },
    private val onOpen: (socket: WebSocket, connectionNumber: Int) -> Unit = { _, _ -> },
) : AutoCloseable {
    private val server = MockWebServer()
    private val _connections = MutableStateFlow(0)
    private val _frames = MutableStateFlow(emptyList<String>())

    val connections: StateFlow<Int> = _connections.asStateFlow()
    val frames: StateFlow<List<String>> = _frames.asStateFlow()

    private val listener =
        object : WebSocketListener() {
            override fun onOpen(
                webSocket: WebSocket,
                response: Response,
            ) {
                onOpen(webSocket, _connections.updateAndGet { it + 1 })
            }

            override fun onMessage(
                webSocket: WebSocket,
                text: String,
            ) {
                _frames.updateAndGet { it + text }
                onFrame(webSocket, text)
            }
        }

    init {
        repeat(maxConnections) { server.enqueue(MockResponse.Builder().webSocketUpgrade(listener).build()) }
        server.start()
    }

    val httpClient =
        HttpClient(OkHttp) {
            engine {
                config {
                    addInterceptor { chain ->
                        chain.proceed(
                            chain
                                .request()
                                .newBuilder()
                                .url(server.url("/"))
                                .build(),
                        )
                    }
                }
            }
        }

    override fun close() {
        httpClient.close()
        // Sockets the client left open make the server report an error on shutdown
        runCatching { server.close() }
    }
}
