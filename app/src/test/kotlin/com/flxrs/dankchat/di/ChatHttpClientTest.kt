package com.flxrs.dankchat.di

import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.chat.ChatConnection
import com.flxrs.dankchat.data.twitch.chat.ChatConnectionType
import com.flxrs.dankchat.data.twitch.chat.MockIrcServer
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

internal class ChatHttpClientTest {
    private val dispatchers =
        object : DispatchersProvider {
            override val default: CoroutineDispatcher = Dispatchers.Default
            override val io: CoroutineDispatcher = Dispatchers.IO
            override val main: CoroutineDispatcher = Dispatchers.Default
            override val immediate: CoroutineDispatcher = Dispatchers.Default
        }
    private val networkModule = NetworkModule()
    private val client = networkModule.provideChatKtorClient(networkModule.provideJson(), dispatchers)
    private val releaseIoThreads = CountDownLatch(1)

    @AfterEach
    fun cleanup() {
        releaseIoThreads.countDown()
        client.close()
    }

    @Test
    fun `irc message is sent while all shared io threads are blocked`() = runTest {
        withContext(Dispatchers.Default) {
            MockIrcServer().use { server ->
                server.start()
                val authDataStore: AuthDataStore =
                    mockk {
                        every { userName } returns "testuser".toUserName()
                        every { oAuthKey } returns "oauth:abc123"
                    }
                val connection =
                    ChatConnection(
                        ChatConnectionType.Write,
                        client,
                        authDataStore,
                        dispatchers,
                        serviceActive = MutableStateFlow(true),
                        activeChannel = MutableStateFlow(null),
                        url = server.url,
                    )
                connection.connect()
                withTimeout(15.seconds) { server.frames.first { it.startsWith("NICK") } }

                blockSharedIoThreads()

                assertTrue(connection.sendMessage("PRIVMSG #testchannel :hello"))
                withTimeout(5.seconds) { server.frames.first { it == "PRIVMSG #testchannel :hello" } }
                connection.close()
            }
        }
    }

    @Test
    fun `request completes while all shared io threads are blocked`() = runTest {
        withContext(Dispatchers.Default) {
            MockWebServer().use { server ->
                server.enqueue(MockResponse.Builder().code(200).build())
                server.start()

                blockSharedIoThreads()

                val response = withTimeout(5.seconds) { client.post(server.url("/").toString()) }
                assertEquals(HttpStatusCode.OK, response.status)
            }
        }
    }

    private suspend fun blockSharedIoThreads() {
        val threadCount = maxOf(64, Runtime.getRuntime().availableProcessors())
        val blocked = List(threadCount) { Job() }
        val scope = CoroutineScope(dispatchers.io)
        blocked.forEach { started ->
            scope.launch {
                started.complete()
                releaseIoThreads.await()
            }
        }
        withTimeout(15.seconds) { blocked.forEach { it.join() } }
    }
}
