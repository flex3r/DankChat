package com.flxrs.dankchat.data.api.auth

import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.di.NetworkModule
import io.ktor.client.plugins.defaultRequest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class AuthApiClientTest {
    private val dispatchers =
        object : DispatchersProvider {
            override val default: CoroutineDispatcher = Dispatchers.Default
            override val io: CoroutineDispatcher = Dispatchers.IO
            override val main: CoroutineDispatcher = Dispatchers.Default
            override val immediate: CoroutineDispatcher = Dispatchers.Default
        }
    private val server = MockWebServer()
    private val networkModule = NetworkModule()
    private val json = networkModule.provideJson()
    private val httpClient = networkModule.provideKtorClient(json, dispatchers)

    @BeforeEach
    fun setup() {
        server.start()
    }

    @AfterEach
    fun cleanup() {
        httpClient.close()
        server.close()
    }

    @Test
    fun `revoking succeeds when the token is revoked or already invalid`() = runTest {
        assertTrue(revokeToken(MockResponse(code = 200)).isSuccess)
        assertTrue(revokeToken(MockResponse(code = 400, body = """{"status":400,"message":"Invalid token"}""")).isSuccess)
    }

    @Test
    fun `revoking fails when the token may still be valid`() = runTest {
        assertFalse(revokeToken(MockResponse(code = 404, body = """{"status":404,"message":"client does not exist"}""")).isSuccess)
        assertFalse(revokeToken(MockResponse(code = 503)).isSuccess)
    }

    private suspend fun revokeToken(response: MockResponse): Result<Unit> {
        server.enqueue(response)
        val baseUrl = server.url("/").toString()
        val client = AuthApiClient(AuthApi(httpClient.config { defaultRequest { url(baseUrl) } }), json)
        return client.revokeToken(token = "token", clientId = "client")
    }
}
