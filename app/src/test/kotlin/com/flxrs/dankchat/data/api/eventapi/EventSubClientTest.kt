package com.flxrs.dankchat.data.api.eventapi

import com.flxrs.dankchat.data.api.eventapi.dto.EventSubSubscriptionRequestDto
import com.flxrs.dankchat.data.api.eventapi.dto.EventSubSubscriptionResponseDto
import com.flxrs.dankchat.data.api.eventapi.dto.EventSubSubscriptionResponseListDto
import com.flxrs.dankchat.data.api.helix.HelixApiClient
import com.flxrs.dankchat.data.api.helix.HelixApiException
import com.flxrs.dankchat.data.api.helix.HelixError
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.utils.ForegroundServiceState
import com.flxrs.dankchat.utils.extensions.runCatchingCancellable
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class EventSubClientTest {
    private val server = MockWebServer()
    private val httpClient = HttpClient(OkHttp)
    private val dispatchers =
        object : DispatchersProvider {
            override val default: CoroutineDispatcher = Dispatchers.Default
            override val io: CoroutineDispatcher = Dispatchers.IO
            override val main: CoroutineDispatcher = Dispatchers.Default
            override val immediate: CoroutineDispatcher = Dispatchers.Default
        }
    private val json =
        Json {
            explicitNulls = false
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
    private val topic = EventSubTopic.ChannelModerate("channel".toUserName(), "1".toUserId(), "2".toUserId())
    private val otherTopic = EventSubTopic.ChannelModerate("other".toUserName(), "3".toUserId(), "2".toUserId())
    private val subscriptionRequests = CopyOnWriteArrayList<EventSubSubscriptionRequestDto>()
    private val sockets = CopyOnWriteArrayList<WebSocket>()
    private val closedSockets = CopyOnWriteArrayList<WebSocket>()
    private val sessionCounter = AtomicInteger()

    @Volatile
    private var keepAliveSeconds = 10

    @Volatile
    private var beforeSubscriptionResponse: suspend (EventSubSubscriptionRequestDto) -> Unit = {}

    private val helixApiClient: HelixApiClient =
        mockk {
            coEvery { postEventSubSubscription(any()) } coAnswers {
                val request = firstArg<EventSubSubscriptionRequestDto>()
                subscriptionRequests += request
                val subscription: EventSubSubscriptionResponseDto = mockk { every { id } returns "sub-${request.transport.sessionId}" }
                runCatchingCancellable {
                    beforeSubscriptionResponse(request)
                    EventSubSubscriptionResponseListDto(data = listOf(subscription), total = 1, totalCost = 0, maxTotalCost = 0)
                }
            }
        }

    private val listener =
        object : WebSocketListener() {
            override fun onOpen(
                webSocket: WebSocket,
                response: Response,
            ) {
                sockets += webSocket
                webSocket.send(welcome("session-${sessionCounter.incrementAndGet()}"))
            }

            override fun onClosing(
                webSocket: WebSocket,
                code: Int,
                reason: String,
            ) {
                closedSockets += webSocket
            }

            override fun onFailure(
                webSocket: WebSocket,
                t: Throwable,
                response: Response?,
            ) {
                closedSockets += webSocket
            }
        }

    private lateinit var client: EventSubClient

    @BeforeEach
    fun setup() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse = when (request.url.encodedPath) {
                    WS_PATH -> MockResponse.Builder().webSocketUpgrade(listener).build()
                    else -> MockResponse.Builder().code(503).build()
                }
            }
        server.start()
        client = EventSubClient(helixApiClient, json, ForegroundServiceState(), httpClient, dispatchers, defaultUrl = serverUrl(WS_PATH, scheme = "ws"), subscribeRetryDelay = 5.milliseconds)
    }

    @AfterEach
    fun cleanup() {
        sockets.forEach { runCatching { it.close(1000, null) } }
        server.close()
        httpClient.close()
    }

    @Test
    fun `server close reconnects with a fresh session and resubscribes`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                client.subscribe(topic)
                awaitSubscribed("session-1")

                sockets.last().close(4000, "internal server error")

                client.state.first { it == EventSubClientState.Connected("session-2") }
                awaitSubscribed("session-2")
            }
        }
    }

    @Test
    fun `reconnectIfNecessary without wanted topics does not connect`() = runTest {
        withContext(Dispatchers.Default) {
            client.reconnectIfNecessary()

            delay(1.seconds)
            assertEquals(0, server.requestCount)
            assertEquals(EventSubClientState.Disconnected, client.state.value)
        }
    }

    @Test
    fun `missing keepalive reconnects`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                keepAliveSeconds = 1
                client.subscribe(topic)
                awaitSubscribed("session-1")

                client.state.first { it == EventSubClientState.Connected("session-2") }
                awaitSubscribed("session-2")
            }
        }
    }

    @Test
    fun `keepalive messages keep the connection alive`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                keepAliveSeconds = 1
                client.subscribe(topic)
                awaitSubscribed("session-1")

                repeat(8) {
                    delay(500)
                    sockets.last().send(keepAlive())
                }

                assertEquals(EventSubClientState.Connected("session-1"), client.state.value)
                assertEquals(1, sessionCounter.get())
            }
        }
    }

    @Test
    fun `migration keeps subscriptions and closes the old session`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                client.subscribe(topic)
                awaitSubscribed("session-1")
                val oldSocket = sockets.last()

                // The client upgrades ws:// reconnect urls to wss://, an uppercase scheme keeps the mock server reachable without TLS
                oldSocket.send(reconnect(serverUrl(WS_PATH, scheme = "WS")))

                client.state.first { it == EventSubClientState.Connected("session-2") }
                awaitCondition { oldSocket in closedSockets }
                assertEquals(1, subscriptionRequests.size)
                assertEquals(
                    setOf("sub-session-1"),
                    client.topics.value
                        .map { it.id }
                        .toSet(),
                )
            }
        }
    }

    @Test
    fun `failed migration falls back to a fresh session and resubscribes`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                client.subscribe(topic)
                awaitSubscribed("session-1")
                val oldSocket = sockets.last()

                oldSocket.send(reconnect(serverUrl("/broken", scheme = "WS")))

                client.state.first { it == EventSubClientState.Connected("session-2") }
                awaitSubscribed("session-2")
                assertTrue(oldSocket in closedSockets)
            }
        }
    }

    @Test
    fun `subscription answered after a reconnect is made again for the new session`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                val response = holdResponse("session-1")
                launch { client.subscribe(topic) }
                awaitCondition { subscriptionRequests.isNotEmpty() }

                sockets.last().close(4000, "internal server error")
                client.state.first { it == EventSubClientState.Connected("session-2") }
                response.complete(Unit)

                awaitSubscribed("session-2")
                assertEquals(listOf("sub-session-2"), client.topics.value.map { it.id })
            }
        }
    }

    @Test
    fun `subscription answered after closing does not block a later one`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                val response = holdResponse("session-1")
                val pending = launch { client.subscribe(topic) }
                awaitCondition { subscriptionRequests.isNotEmpty() }

                client.closeAndClearTopics()
                response.complete(Unit)
                pending.join()

                assertTrue(client.topics.value.isEmpty())
                client.subscribe(topic)
                awaitSubscribed("session-2")
            }
        }
    }

    @Test
    fun `subscription answered after a migration is kept`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                val response = holdResponse("session-1")
                launch { client.subscribe(topic) }
                awaitCondition { subscriptionRequests.isNotEmpty() }

                sockets.last().send(reconnect(serverUrl(WS_PATH, scheme = "WS")))
                client.state.first { it == EventSubClientState.Connected("session-2") }
                response.complete(Unit)

                awaitSubscribed("session-1")
                assertEquals(1, subscriptionRequests.size)
            }
        }
    }

    @Test
    fun `failing subscription is retried until it succeeds`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                beforeSubscriptionResponse = {
                    if (subscriptionRequests.size <= FAILED_REQUESTS) {
                        throw HelixApiException(HelixError.Forwarded, HttpStatusCode.TooManyRequests, url = null)
                    }
                }

                client.subscribe(topic)

                awaitSubscribed("session-1")
                assertEquals(FAILED_REQUESTS + 1, subscriptionRequests.size)
            }
        }
    }

    @Test
    fun `channel removed while disconnected is not subscribed again`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                client.subscribe(topic)
                client.subscribe(otherTopic)
                sockets.last().close(4000, "internal server error")
                client.topics.first { it.isEmpty() }

                client.unsubscribe(topic.channel)

                awaitSubscribed("session-2")
                delay(500)
                assertEquals(listOf<EventSubTopic>(otherTopic), client.topics.value.map { it.topic })
            }
        }
    }

    @Test
    fun `channel removed while its subscription is pending is unsubscribed`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                coEvery { helixApiClient.deleteEventSubSubscription(any()) } returns Result.success(Unit)
                val response = holdResponse("session-1")
                launch { client.subscribe(topic) }
                awaitCondition { subscriptionRequests.isNotEmpty() }

                val removal = launch { client.unsubscribe(topic.channel) }
                delay(100)
                response.complete(Unit)
                removal.join()

                coVerify { helixApiClient.deleteEventSubSubscription("sub-session-1") }
                assertTrue(client.topics.value.isEmpty())
            }
        }
    }

    @Test
    fun `subscription is kept when unsubscribing fails`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                coEvery { helixApiClient.deleteEventSubSubscription(any()) } returns
                    Result.failure(HelixApiException(HelixError.Forwarded, HttpStatusCode.InternalServerError, url = null))
                client.subscribe(topic)
                client.unsubscribe(topic.channel)

                client.subscribe(topic)

                assertEquals(listOf<EventSubTopic>(topic), client.topics.value.map { it.topic })
                assertEquals(1, subscriptionRequests.size)
            }
        }
    }

    @Test
    fun `subscription that no longer exists on Twitch is removed`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(15.seconds) {
                coEvery { helixApiClient.deleteEventSubSubscription(any()) } returns
                    Result.failure(HelixApiException(HelixError.Forwarded, HttpStatusCode.NotFound, url = null))
                client.subscribe(topic)

                client.unsubscribe(topic.channel)

                assertTrue(client.topics.value.isEmpty())
            }
        }
    }

    private fun holdResponse(sessionId: String): CompletableDeferred<Unit> {
        val response = CompletableDeferred<Unit>()
        beforeSubscriptionResponse = { request ->
            if (request.transport.sessionId == sessionId) {
                response.await()
            }
        }
        return response
    }

    private suspend fun awaitSubscribed(sessionId: String) {
        client.topics.first { topics -> topics.any { it.id == "sub-$sessionId" } }
        assertTrue(subscriptionRequests.any { it.transport.sessionId == sessionId })
    }

    private suspend fun awaitCondition(condition: () -> Boolean) {
        while (!condition()) {
            delay(50)
        }
    }

    private fun serverUrl(
        path: String,
        scheme: String,
    ): String = server.url(path).toString().replaceFirst("http", scheme)

    private fun welcome(sessionId: String): String = """{"metadata":{"message_id":"welcome-$sessionId","message_type":"session_welcome","message_timestamp":"$TIMESTAMP"},""" +
        """"payload":{"session":{"id":"$sessionId","status":"connected","connected_at":"$TIMESTAMP","keepalive_timeout_seconds":$keepAliveSeconds,"reconnect_url":null}}}"""

    private fun keepAlive(): String = """{"metadata":{"message_id":"keepalive-${System.nanoTime()}","message_type":"session_keepalive","message_timestamp":"$TIMESTAMP"},"payload":{}}"""

    private fun reconnect(url: String): String = """{"metadata":{"message_id":"reconnect-${System.nanoTime()}","message_type":"session_reconnect","message_timestamp":"$TIMESTAMP"},""" +
        """"payload":{"session":{"id":"old","status":"reconnecting","connected_at":"$TIMESTAMP","keepalive_timeout_seconds":null,"reconnect_url":"$url"}}}"""

    private companion object {
        const val WS_PATH = "/ws"
        const val FAILED_REQUESTS = 10
        const val TIMESTAMP = "2026-10-24T12:00:00.000000000Z"
    }
}
