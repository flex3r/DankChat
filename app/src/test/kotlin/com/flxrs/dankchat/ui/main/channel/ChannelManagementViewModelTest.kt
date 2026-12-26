package com.flxrs.dankchat.ui.main.channel

import com.flxrs.dankchat.data.repo.chat.ChatConnector
import com.flxrs.dankchat.data.repo.data.DataRepository
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChannelManagementViewModelTest {
    private val chatConnector: ChatConnector = mockk(relaxed = true)
    private val dataRepository: DataRepository = mockk(relaxed = true)

    @BeforeEach
    fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `reconnect includes the 7TV connection`() {
        val viewModel =
            ChannelManagementViewModel(
                preferenceStore = mockk(relaxed = true),
                channelDataCoordinator = mockk(relaxed = true),
                chatRepository = mockk(relaxed = true),
                chatChannelProvider = mockk(relaxed = true),
                chatConnector = chatConnector,
                dataRepository = dataRepository,
                chatNotificationRepository = mockk(relaxed = true),
                ignoresRepository = mockk(relaxed = true),
                channelRepository = mockk(relaxed = true),
                notificationsSettingsDataStore = mockk(relaxed = true),
                channelSelectionDataStore = mockk(relaxed = true),
            )

        viewModel.reconnect()

        verify { chatConnector.reconnect() }
        coVerify { dataRepository.reconnect() }
    }
}
