package com.flxrs.dankchat.ui.main.dialog

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.channel.ChannelListing
import com.flxrs.dankchat.data.repo.channel.ChannelLiveStatus
import com.flxrs.dankchat.data.repo.channel.ChannelRepository
import com.flxrs.dankchat.data.repo.channel.FollowedChannelRepository
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.DankChatPreferenceStore
import com.flxrs.dankchat.preferences.model.ChannelWithRename
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class AddChannelViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val live = listOf(live("nymn", viewers = 20), live("forsen", viewers = 10))
    private val offline = listOf(ChannelListing(UserName("fortuna"), DisplayName("fortuna")), ChannelListing(UserName("xqc"), DisplayName("xQc")))
    private val followed = offline + live.map { it.copy(status = ChannelLiveStatus.Offline) }
    private val addedChannels = MutableStateFlow(listOf(ChannelWithRename(UserName("forsen"), rename = null)))

    private val followedChannelRepository: FollowedChannelRepository = mockk()
    private val channelRepository: ChannelRepository = mockk()
    private val preferenceStore: DankChatPreferenceStore = mockk {
        every { getChannelsWithRenamesFlow() } returns addedChannels
        every { channels } answers { addedChannels.value.map { it.channel } }
    }
    private val dispatchersProvider: DispatchersProvider = mockk { every { default } returns testDispatcher }

    private lateinit var viewModel: AddChannelViewModel

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        coEvery { followedChannelRepository.loadLiveChannels() } returns Result.success(live)
        coEvery { followedChannelRepository.loadFollowedChannels() } returns Result.success(followed)
        coEvery { followedChannelRepository.searchChannels(any()) } returns Result.success(emptyList())
        coEvery { channelRepository.getChannels(any()) } returns emptyList()
        viewModel = AddChannelViewModel(followedChannelRepository, channelRepository, preferenceStore, dispatchersProvider)
    }

    @AfterEach
    fun tearDown() {
        viewModel.dismiss()
        Dispatchers.resetMain()
    }

    @Test
    fun `followed channels are split into live and offline`() = runSheetTest {
        assertEquals(
            mapOf(AddChannelSectionType.Live to listOf("nymn", "forsen"), AddChannelSectionType.Offline to listOf("fortuna", "xqc")),
            sections(),
        )
        assertEquals(AddChannelFooter.None, channels().footer)
    }

    @Test
    fun `offline channels are only listed once the live status is known`() = runTest(testDispatcher) {
        val liveResult = CompletableDeferred<Result<List<ChannelListing>>>()
        coEvery { followedChannelRepository.loadLiveChannels() } coAnswers { liveResult.await() }

        viewModel.show()
        assertEquals(AddChannelContent.Loading, viewModel.state.value?.content)

        liveResult.complete(Result.failure(IllegalStateException()))
        assertEquals(mapOf(AddChannelSectionType.Followed to followed.map { it.name.value }), sections())
    }

    @Test
    fun `live channels stay visible when the follow list fails and can be retried`() = runTest(testDispatcher) {
        coEvery { followedChannelRepository.loadFollowedChannels() } returns Result.failure(IllegalStateException())

        viewModel.show()
        assertEquals(setOf(AddChannelSectionType.Live), sections().keys)
        assertEquals(AddChannelFooter.Failed, channels().footer)

        coEvery { followedChannelRepository.loadFollowedChannels() } returns Result.success(followed)
        viewModel.retry()

        assertEquals(setOf(AddChannelSectionType.Live, AddChannelSectionType.Offline), sections().keys)
        assertEquals(AddChannelFooter.None, channels().footer)
        coVerify(exactly = 1) { followedChannelRepository.loadLiveChannels() }
    }

    @Test
    fun `typed name comes first and matches are not repeated`() = runSheetTest {
        coEvery { followedChannelRepository.searchChannels("for") } returns Result.success(
            listOf(ChannelListing(UserName("forsen"), DisplayName("forsen")), ChannelListing(UserName("fortnite"), DisplayName("Fortnite"))),
        )

        type("for")
        advanceTimeBy(301)
        runCurrent()

        assertEquals(
            mapOf(
                AddChannelSectionType.Typed to listOf("for"),
                AddChannelSectionType.Followed to listOf("forsen", "fortuna"),
                AddChannelSectionType.More to listOf("fortnite"),
            ),
            sections(),
        )
    }

    @Test
    fun `typed name shows the details of the matching channel`() = runSheetTest {
        type("NYMN")

        val typed = channels()
            .sections
            .single()
            .channels
            .single()
        assertEquals("nymn", typed.displayName)
        assertEquals(live.first().status, typed.status)
    }

    @Test
    fun `search only runs for the last input`() = runSheetTest {
        type("f")
        type("fo")
        advanceTimeBy(301)
        runCurrent()

        coVerify(exactly = 0) { followedChannelRepository.searchChannels("f") }
        coVerify(exactly = 1) { followedChannelRepository.searchChannels("fo") }
    }

    @Test
    fun `already added channels come last`() = runTest(testDispatcher) {
        addedChannels.value = listOf(ChannelWithRename(UserName("nymn"), rename = null))

        viewModel.show()

        assertEquals(listOf("forsen", "nymn"), sections()[AddChannelSectionType.Live])
    }

    @Test
    fun `names are selected once a separator follows and added ones are skipped`() = runSheetTest {
        type("forsen, xqc, unk")

        assertEquals(listOf("xQc"), selected())
        assertEquals("unk", viewModel.searchFieldState.text.toString())
        assertEquals(2, viewModel.state.value?.newChannelCount)
        assertEquals(listOf(UserName("xqc"), UserName("unk")), viewModel.channelsToAdd)
    }

    @Test
    fun `selecting a search result clears the input and keeps its name`() = runSheetTest {
        coEvery { followedChannelRepository.searchChannels(any()) } returns Result.success(listOf(ChannelListing(UserName("fortnite"), DisplayName("Fortnite"))))
        type("fort")
        advanceTimeBy(301)
        runCurrent()

        viewModel.toggleChannel(UserName("fortnite"))
        Snapshot.sendApplyNotifications()
        type("other")
        coEvery { followedChannelRepository.searchChannels(any()) } returns Result.success(emptyList())
        advanceTimeBy(301)
        runCurrent()

        assertEquals(listOf("Fortnite"), selected())
        assertEquals(listOf(UserName("fortnite"), UserName("other")), viewModel.channelsToAdd)

        viewModel.toggleChannel(UserName("fortnite"))
        assertEquals(emptyList(), selected())
    }

    @Test
    fun `reopening starts without the previous input and selection`() = runSheetTest {
        type("xqc for")

        viewModel.dismiss()
        assertNull(viewModel.state.value)
        viewModel.show()

        assertEquals(emptyList(), viewModel.channelsToAdd)
        coVerify(exactly = 2) { followedChannelRepository.loadLiveChannels() }
    }

    private fun runSheetTest(block: suspend TestScope.() -> Unit) = runTest(testDispatcher) {
        viewModel.show()
        block()
    }

    private fun type(input: String) {
        viewModel.searchFieldState.setTextAndPlaceCursorAtEnd(input)
        Snapshot.sendApplyNotifications()
    }

    private fun channels() = viewModel.state.value?.content as AddChannelContent.Channels

    private fun sections() = channels().sections.associate { section -> section.type to section.channels.map { it.name.value } }

    private fun selected() = viewModel.state.value
        ?.selectedChannels
        ?.map { it.displayName }

    private fun live(
        name: String,
        viewers: Int,
    ) = ChannelListing(UserName(name), DisplayName(name), status = ChannelLiveStatus.Live(category = "Just Chatting", viewerCount = viewers))
}
