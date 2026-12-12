package com.flxrs.dankchat.ui.main.sheet

import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.database.entity.EmoteUsageEntity
import com.flxrs.dankchat.data.repo.chat.ChatChannelProvider
import com.flxrs.dankchat.data.repo.data.DataRepository
import com.flxrs.dankchat.data.repo.emote.EmoteUsageRepository
import com.flxrs.dankchat.data.repo.emote.Emotes
import com.flxrs.dankchat.data.twitch.emote.EmoteProvider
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
        every { emoteUsageRepository.getRecentUsages() } returns
            flowOf(listOf(usage("7tv", EmoteProvider.SevenTV), usage("25", EmoteProvider.Twitch), usage("bttv", EmoteProvider.BetterTTV)))

        val recentEmotes = recentEmotes()

        assertEquals(expected = listOf(okayge, kappa, monkaS), actual = recentEmotes)
    }

    @Test
    fun `recent emotes that are not available are left out`() = runTest(testDispatcher) {
        val kappa = emote(id = "25", code = "Kappa", type = EmoteType.GlobalTwitchEmote)
        every { dataRepository.getEmotes(channel) } returns flowOf(Emotes(twitchEmotes = listOf(kappa)))
        every { emoteUsageRepository.getRecentUsages() } returns flowOf(listOf(usage("gone", EmoteProvider.SevenTV), usage("25", EmoteProvider.Twitch)))

        val recentEmotes = recentEmotes()

        assertEquals(expected = listOf(kappa), actual = recentEmotes)
    }

    @Test
    fun `recent emote is the one of its provider when another provider has an emote with its id`() = runTest(testDispatcher) {
        val heart = emote(id = "9", code = "<3", type = EmoteType.GlobalTwitchEmote)
        val zrehplaR = emote(id = "9", code = "ZrehplaR", type = EmoteType.GlobalFFZEmote(creator = null))
        every { dataRepository.getEmotes(channel) } returns flowOf(Emotes(twitchEmotes = listOf(heart), ffzGlobalEmotes = listOf(zrehplaR)))
        every { emoteUsageRepository.getRecentUsages() } returns flowOf(listOf(usage("9", EmoteProvider.FrankerFaceZ)))

        val recentEmotes = recentEmotes()

        assertEquals(expected = listOf(zrehplaR), actual = recentEmotes)
    }

    @Test
    fun `emotes of two providers with the same id are both recent when both were used`() = runTest(testDispatcher) {
        val heart = emote(id = "9", code = "<3", type = EmoteType.GlobalTwitchEmote)
        val zrehplaR = emote(id = "9", code = "ZrehplaR", type = EmoteType.GlobalFFZEmote(creator = null))
        every { dataRepository.getEmotes(channel) } returns flowOf(Emotes(twitchEmotes = listOf(heart), ffzGlobalEmotes = listOf(zrehplaR)))
        every { emoteUsageRepository.getRecentUsages() } returns flowOf(listOf(usage("9", EmoteProvider.Twitch), usage("9", EmoteProvider.FrankerFaceZ)))

        val recentEmotes = recentEmotes()

        assertEquals(expected = listOf(heart, zrehplaR), actual = recentEmotes)
    }

    @Test
    fun `recent emote without a stored provider is found by its id`() = runTest(testDispatcher) {
        val okayge = emote(id = "7tv", code = "Okayge", type = EmoteType.GlobalSevenTVEmote(creator = null, baseName = null))
        every { dataRepository.getEmotes(channel) } returns flowOf(Emotes(sevenTvGlobalEmotes = listOf(okayge)))
        every { emoteUsageRepository.getRecentUsages() } returns flowOf(listOf(usage("7tv", EmoteProvider.Unknown)))

        val recentEmotes = recentEmotes()

        assertEquals(expected = listOf(okayge), actual = recentEmotes)
    }

    @Test
    fun `channel tab shows the emote chat renders when a provider has a code more than once`() = runTest(testDispatcher) {
        val channelEmote = emote(id = "channel", code = "pepeLaugh", type = EmoteType.ChannelBTTVEmote(DisplayName("forsen"), isShared = false))
        val sharedEmote = emote(id = "shared", code = "pepeLaugh", type = EmoteType.ChannelBTTVEmote(DisplayName("other"), isShared = true))
        val sevenTvEmote = emote(id = "7tv", code = "pepeLaugh", type = EmoteType.ChannelSevenTVEmote(creator = null, baseName = null))
        every { dataRepository.getEmotes(channel) } returns
            flowOf(Emotes(bttvChannelEmotes = listOf(channelEmote, sharedEmote), sevenTvChannelEmotes = listOf(sevenTvEmote)))
        every { emoteUsageRepository.getRecentUsages() } returns flowOf(emptyList())

        val channelEmotes = emotes(EmoteMenuTab.CHANNEL)

        assertEquals(expected = listOf(sharedEmote, sevenTvEmote), actual = channelEmotes)
    }

    private suspend fun emotes(tab: EmoteMenuTab): List<GenericEmote> {
        val viewModel = EmoteMenuViewModel(dataRepository, chatChannelProvider, emoteUsageRepository, chatSettingsDataStore, dispatchersProvider)
        val tabItem =
            viewModel.uiState
                .first { state -> state.tabItems.any { it.items.isNotEmpty() } }
                .tabItems
                .first { it.type == tab }
        return tabItem.items.filterIsInstance<EmoteItem.Emote>().map { it.emote }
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

    private fun usage(
        emoteId: String,
        provider: EmoteProvider,
    ): EmoteUsageEntity = EmoteUsageEntity(emoteId = emoteId, provider = provider, lastUsed = Instant.EPOCH)
}
