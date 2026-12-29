package com.flxrs.dankchat.data.api.helix

import com.flxrs.dankchat.data.api.helix.dto.SendChatMessageRequestDto
import com.flxrs.dankchat.data.api.helix.dto.ShieldModeRequestDto
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.auth.StartupValidationHolder
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.di.NetworkModule
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Protocol
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class HelixApiClientTest {
    private val server = MockWebServer()
    private val json = NetworkModule().provideJson()
    private val userId = "1".toUserId()
    private val authDataStore: AuthDataStore = mockk { every { oAuthKey } returns "test" }
    private val startupValidationHolder: StartupValidationHolder = mockk { every { isAuthAvailable } returns true }

    private lateinit var httpClient: HttpClient
    private lateinit var client: HelixApiClient

    @BeforeEach
    fun setup() {
        // HTTP/2 responses have no reason phrase
        server.protocols = listOf(Protocol.H2_PRIOR_KNOWLEDGE)
        server.start()
        httpClient =
            HttpClient(OkHttp) {
                engine { config { protocols(server.protocols) } }
                install(ContentNegotiation) { json(json) }
                defaultRequest { url(server.url("/helix/").toString()) }
            }
        client = HelixApiClient(HelixApi(httpClient, httpClient, authDataStore, startupValidationHolder), json)
    }

    @AfterEach
    fun tearDown() {
        httpClient.close()
        server.close()
    }

    @Test
    fun `shield mode can be turned off when it was never activated`() = runBlocking {
        enqueue(
            code = 200,
            body = """{"data":[{"is_active":false,"moderator_id":"","moderator_login":"","moderator_name":"","last_activated_at":""}]}""",
        )

        val result = client.putShieldMode(userId, userId, ShieldModeRequestDto(isActive = false))

        assertEquals(expected = false, actual = result.getOrThrow().isActive)
    }

    @Test
    fun `errors with an empty message contain the status`() = runBlocking {
        enqueue(code = 500, body = """{"error":"Internal Server Error","status":500,"message":""}""")

        assertEquals(expected = "500 Internal Server Error", actual = sendError()?.message)
    }

    @Test
    fun `errors without a JSON body contain the status`() = runBlocking {
        enqueue(code = 503, body = "<html></html>", contentType = "text/html")

        assertEquals(expected = "503 Service Unavailable", actual = sendError()?.message)
    }

    @Test
    fun `followed streams are loaded from all pages`() = runBlocking {
        enqueue(code = 200, body = """{"data":[${stream("forsen")}],"pagination":{"cursor":"next"}}""")
        enqueue(code = 200, body = """{"data":[${stream("nymn")}],"pagination":{}}""")

        val streams = client.getFollowedStreams(userId).getOrThrow()

        assertEquals(expected = listOf("forsen", "nymn"), actual = streams.map { it.userLogin.value })
        assertEquals(expected = "/helix/streams/followed?user_id=1&first=100", actual = server.takeRequest().target)
        assertEquals(expected = "/helix/streams/followed?user_id=1&first=100&after=next", actual = server.takeRequest().target)
    }

    private fun stream(name: String) = """{"user_login":"$name","user_name":"$name","viewer_count":1,"started_at":"","game_name":""}"""

    private suspend fun sendError(): Throwable? = client
        .postChatMessage(SendChatMessageRequestDto(broadcasterId = userId, senderId = userId, message = "test"))
        .exceptionOrNull()

    private fun enqueue(
        code: Int,
        body: String,
        contentType: String = "application/json",
    ) {
        server.enqueue(
            MockResponse
                .Builder()
                .code(code)
                .setHeader("Content-Type", contentType)
                .body(body)
                .build(),
        )
    }
}
