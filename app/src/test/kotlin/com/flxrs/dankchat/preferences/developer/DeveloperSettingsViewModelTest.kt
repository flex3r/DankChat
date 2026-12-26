package com.flxrs.dankchat.preferences.developer

import com.flxrs.dankchat.data.api.auth.AuthApiClient
import com.flxrs.dankchat.data.auth.AuthDataStore
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class DeveloperSettingsViewModelTest {
    private val authApiClient: AuthApiClient = mockk()
    private val authDataStore: AuthDataStore =
        mockk {
            every { oAuthKey } returns "oauth:token"
            every { clientId } returns "client"
        }
    private val developerSettingsDataStore: DeveloperSettingsDataStore =
        mockk {
            every { current() } returns DeveloperSettings()
            every { settings } returns flowOf(DeveloperSettings())
        }

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterEach
    fun cleanup() {
        Dispatchers.resetMain()
    }

    @Test
    fun `revoked token restarts the app`() = runTest {
        assertEquals(DeveloperSettingsEvent.ImmediateRestart, eventAfterRevoke(Result.success(Unit)))
    }

    @Test
    fun `failed revoke is reported without a restart`() = runTest {
        assertEquals(DeveloperSettingsEvent.RevokeTokenFailed, eventAfterRevoke(Result.failure(IOException())))
    }

    private suspend fun eventAfterRevoke(result: Result<Unit>): DeveloperSettingsEvent = coroutineScope {
        coEvery { authApiClient.revokeToken("token", "client") } returns result
        val viewModel = DeveloperSettingsViewModel(developerSettingsDataStore, mockk(), authApiClient, authDataStore)
        val event = async(start = CoroutineStart.UNDISPATCHED) { viewModel.events.first() }
        viewModel.onInteraction(DeveloperSettingsInteraction.RevokeToken)
        event.await()
    }
}
