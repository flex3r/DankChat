package com.flxrs.dankchat.ui.main.dialog

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.ui.chat.history.HistoryChannel
import com.flxrs.dankchat.ui.chat.user.UserPopupState
import com.flxrs.dankchat.ui.chat.user.UserPopupUiState
import com.flxrs.dankchat.ui.chat.user.UserPopupViewModel
import com.flxrs.dankchat.ui.main.input.ChatInputViewModel
import com.flxrs.dankchat.ui.main.sheet.FullScreenSheetState
import com.flxrs.dankchat.ui.main.sheet.SheetNavigationViewModel
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class UserPopupSheetContainerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun tearDown() = stopKoin()

    @Test
    fun `message history opens the channel of the message`() = assertHistory(channel = UserName("channel"), expected = HistoryChannel.Channel(UserName("channel")))

    @Test
    fun `message history of a whisper opens the global history`() = assertHistory(channel = null, expected = HistoryChannel.Global)

    private fun assertHistory(
        channel: UserName?,
        expected: HistoryChannel,
    ) {
        val state =
            UserPopupUiState(
                popupState = UserPopupState.Success("1".toUserId(), "user".toUserName(), "User".toDisplayName(), created = "", avatarUrl = ""),
                channel = channel,
                badges = emptyList(),
                isOwnUser = false,
                ignoresHighlights = false,
            )
        val userPopupViewModel: UserPopupViewModel = mockk(relaxed = true) { every { this@mockk.state } returns MutableStateFlow(state) }
        val sheetNavigationViewModel: SheetNavigationViewModel =
            mockk(relaxed = true) { every { fullScreenSheetState } returns MutableStateFlow(FullScreenSheetState.Closed) }
        startKoin {
            modules(
                module {
                    viewModel { userPopupViewModel }
                    viewModel { sheetNavigationViewModel }
                    viewModel { mockk<ChatInputViewModel>(relaxed = true) }
                },
            )
        }
        composeRule.setContent { UserPopupSheetContainer(onOpenUrl = {}) }

        composeRule.onNodeWithText("Message history").performScrollTo().performClick()

        verify { sheetNavigationViewModel.openHistory(expected, "from:user") }
    }
}
