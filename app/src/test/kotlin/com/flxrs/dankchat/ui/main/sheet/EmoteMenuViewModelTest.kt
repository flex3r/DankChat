package com.flxrs.dankchat.ui.main.sheet

import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.database.entity.EmoteUsageEntity
import com.flxrs.dankchat.data.repo.chat.ChatChannelProvider
import com.flxrs.dankchat.data.repo.data.DataRepository
import com.flxrs.dankchat.data.repo.emote.EmoteUsageRepository
import com.flxrs.dankchat.data.repo.emote.Emotes
import com.flxrs.dankchat.data.twitch.emote.EmoteType
import com.flxrs.dankchat.data.twitch.emote.GenericEmote
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.chat.ChatSettings
import com.flxrs.dankchat.preferences.chat.ChatSettingsDataStore
import com.flxrs.dankchat.ui.chat.emotemenu.EmoteItem
import com.flxrs.dankchat.ui.chat.emotemenu.EmoteMenuTab
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class EmoteMenuViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val dispatchersProvider =
        object : DispatchersProvider {
            override val default: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val main: CoroutineDispatcher = testDispatcher
            override val immediate: CoroutineDispatcher = testDispatcher
        }
    private val channel = UserName("forsen")
    private val dataRepository: DataRepository = mockk()
    private val chatChannelProvider: ChatChannelProvider = mockk { every { activeChannel } returns MutableStateFlow(channel) }
    private val emoteUsageRepository: EmoteUsageRepository = mockk()
    private val chatSettingsDataStore: ChatSettingsDataStore =
        mockk {
            every { animateGifs } returns flowOf(true)
            every { current() } returns ChatSettings()
        }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `recent emotes keep the type of their provider in usage order`() = runTest(testDispatcher) {
        val kappa = emote(id = "25", code = "Kappa", type = EmoteType.GlobalTwitchEmote)
        val okayge = emote(id = "7tv", code = "Okayge", type = EmoteType.GlobalSevenTVEmote(creator = null, baseName = null))
        val monkaS = emote(id = "bttv", code = "monkaS", type = EmoteType.GlobalBTTVEmote)
        every { dataRepository.getEmotes(channel) } returns
            flowOf(Emotes(twitchEmotes = listOf(kappa), bttvGlobalEmotes = listOf(monkaS), sevenTvGlobalEmotes = listOf(okayge)))
        every { emoteUsageRepository.getRecentUsages() } returns flowOf(listOf(usage("7tv"), usage("25"), usage("bttv")))

        val recentEmotes = recentEmotes()

        assertEquals(expected = listOf(okayge, kappa, monkaS), actual = recentEmotes)
    }

    @Test
    fun `recent emotes that are not available are left out`() = runTest(testDispatcher) {
        val kappa = emote(id = "25", code = "Kappa", type = EmoteType.GlobalTwitchEmote)
        every { dataRepository.getEmotes(channel) } returns flowOf(Emotes(twitchEmotes = listOf(kappa)))
        every { emoteUsageRepository.getRecentUsages() } returns flowOf(listOf(usage("gone"), usage("25")))

        val recentEmotes = recentEmotes()

        assertEquals(expected = listOf(kappa), actual = recentEmotes)
    }

    private suspend fun recentEmotes(): List<GenericEmote> {
        val viewModel = EmoteMenuViewModel(dataRepository, chatChannelProvider, emoteUsageRepository, chatSettingsDataStore, dispatchersProvider)
        val recentTab =
            viewModel.uiState
                .first { state -> state.tabItems.any { it.items.isNotEmpty() } }
                .tabItems
                .first { it.type == EmoteMenuTab.RECENT }
        return recentTab.items.filterIsInstance<EmoteItem.Emote>().map { it.emote }
    }

    private fun emote(
        id: String,
        code: String,
        type: EmoteType,
    ): GenericEmote = GenericEmote(code = code, url = "", lowResUrl = "", id = id, scale = 1, emoteType = type)

    private fun usage(emoteId: String): EmoteUsageEntity = EmoteUsageEntity(emoteId = emoteId, lastUsed = Instant.EPOCH)
}
