package com.flxrs.dankchat.preferences

import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.auth.AuthSettings
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserName
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class DankChatPreferenceStoreTest {
    @Test
    fun `current user flow uses the names of the emitted settings`() = runTest {
        val authDataStore: AuthDataStore = mockk {
            every { settings } returns flowOf(AuthSettings(userName = "nymn", displayName = "NymnJP"))
            every { userName } returns "nymn".toUserName()
            every { displayName } returns null
        }
        val store = DankChatPreferenceStore(
            context = mockk(relaxed = true),
            json = mockk(),
            appearanceSettingsDataStore = mockk(relaxed = true),
            authDataStore = authDataStore,
        )

        assertEquals(
            expected = "nymn".toUserName() to "NymnJP".toDisplayName(),
            actual = store.currentUserAndDisplayFlow.first(),
        )
    }
}
