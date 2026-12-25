package com.flxrs.dankchat.ui.chat.mention

import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.chat.ChatNotificationRepository
import com.flxrs.dankchat.data.twitch.message.WhisperMessage
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class MentionViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val chatNotificationRepository: ChatNotificationRepository = mockk(relaxed = true)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        every { chatNotificationRepository.mentions } returns MutableStateFlow(persistentListOf())
        every { chatNotificationRepository.whispers } returns MutableStateFlow(persistentListOf())
        every { chatNotificationRepository.channelMentionCount } returns
            MutableStateFlow(mapOf(UserName("channel") to 2, WhisperMessage.WHISPER_CHANNEL to 1))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `opening mentions after whispers keeps the whisper count`() {
        val viewModel = createViewModel()
        viewModel.setCurrentTab(1)

        viewModel.onSheetOpened(initialTab = 0)

        verify(exactly = 0) { chatNotificationRepository.clearMentionCount(WhisperMessage.WHISPER_CHANNEL) }
        verify { chatNotificationRepository.clearMentionCounts() }
    }

    @Test
    fun `opening whispers after mentions keeps the channel counts`() {
        val viewModel = createViewModel()
        viewModel.setCurrentTab(0)

        viewModel.onSheetOpened(initialTab = 1)

        verify(exactly = 0) { chatNotificationRepository.clearMentionCounts() }
        verify { chatNotificationRepository.clearMentionCount(WhisperMessage.WHISPER_CHANNEL) }
    }

    private fun createViewModel() = MentionViewModel(
        chatNotificationRepository = chatNotificationRepository,
        chatMessageMapper = mockk(),
        preferenceStore = mockk(),
        appearanceSettingsDataStore = mockk(relaxed = true),
        chatSettingsDataStore = mockk(relaxed = true),
        dispatchersProvider = mockk { every { default } returns testDispatcher },
    )
}
