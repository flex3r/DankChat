package com.flxrs.dankchat.ui.main.channel

import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.chat.ChatChannelProvider
import com.flxrs.dankchat.data.repo.chat.ChatConnector
import com.flxrs.dankchat.data.repo.data.DataRepository
import com.flxrs.dankchat.preferences.DankChatPreferenceStore
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

internal class ChannelManagementViewModelTest {
    private val chatConnector: ChatConnector = mockk(relaxed = true)
    private val dataRepository: DataRepository = mockk(relaxed = true)
    private val forsen = UserName("forsen")
    private val preferenceStore: DankChatPreferenceStore = mockk(relaxed = true) { every { channels } returns listOf(forsen) }
    private val chatChannelProvider: ChatChannelProvider = mockk(relaxed = true) { every { activeChannel } returns MutableStateFlow(null) }

    @BeforeEach
    fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `reconnect includes the 7TV connection`() {
        createViewModel().reconnect()

        verify { chatConnector.reconnect() }
        coVerify { dataRepository.reconnect() }
    }

    @Test
    fun `opening an added channel only switches to it`() {
        createViewModel().openChannels(listOf(UserName("Forsen")))

        verify { chatChannelProvider.setActiveChannel(forsen) }
        verify(exactly = 0) { preferenceStore.channels = any() }
    }

    private fun createViewModel() = ChannelManagementViewModel(
        preferenceStore = preferenceStore,
        channelDataCoordinator = mockk(relaxed = true),
        chatRepository = mockk(relaxed = true),
        chatChannelProvider = chatChannelProvider,
        chatConnector = chatConnector,
        dataRepository = dataRepository,
        chatNotificationRepository = mockk(relaxed = true),
        ignoresRepository = mockk(relaxed = true),
        channelRepository = mockk(relaxed = true),
        notificationsSettingsDataStore = mockk(relaxed = true),
        channelSelectionDataStore = mockk(relaxed = true),
    )
}
