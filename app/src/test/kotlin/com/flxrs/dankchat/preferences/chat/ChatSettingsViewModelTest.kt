package com.flxrs.dankchat.preferences.chat

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChatSettingsViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `same visible emotes in another order require no restart`() = runTest(dispatcher) {
        val stored = listOf(VisibleThirdPartyEmotes.BTTV, VisibleThirdPartyEmotes.SevenTV, VisibleThirdPartyEmotes.FFZ)

        assertEquals(expected = emptyList(), actual = eventsAfterChange(stored, VisibleThirdPartyEmotes.entries))
    }

    @Test
    fun `changed visible emotes require a restart`() = runTest(dispatcher) {
        val changed = listOf(VisibleThirdPartyEmotes.FFZ)

        assertEquals(
            expected = listOf<ChatSettingsEvent>(ChatSettingsEvent.RestartRequired),
            actual = eventsAfterChange(VisibleThirdPartyEmotes.entries, changed),
        )
    }

    private fun TestScope.eventsAfterChange(
        stored: List<VisibleThirdPartyEmotes>,
        selected: List<VisibleThirdPartyEmotes>,
    ): List<ChatSettingsEvent> {
        val chatSettings = ChatSettings(visibleEmotes = stored)
        val dataStore: ChatSettingsDataStore = mockk(relaxed = true) {
            every { current() } returns chatSettings
            every { settings } returns flowOf(chatSettings)
        }
        val viewModel = ChatSettingsViewModel(dataStore)
        val events = mutableListOf<ChatSettingsEvent>()
        backgroundScope.launch { viewModel.events.toList(events) }

        viewModel.onInteraction(ChatSettingsInteraction.Emotes(selected))

        return events
    }
}
