package com.flxrs.dankchat.ui.main.sheet

import android.app.Application
import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.chat.ChatItem
import com.flxrs.dankchat.data.repo.chat.ChatMessageRepository
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.appearance.AppearanceSettings
import com.flxrs.dankchat.preferences.appearance.AppearanceSettingsDataStore
import com.flxrs.dankchat.preferences.chat.ChatSettings
import com.flxrs.dankchat.preferences.chat.ChatSettingsDataStore
import com.flxrs.dankchat.ui.chat.ChatMessageMapper
import com.flxrs.dankchat.ui.chat.emote.EmoteInfoViewModel
import com.flxrs.dankchat.ui.chat.emote.LocalEmoteAnimationCoordinator
import com.flxrs.dankchat.ui.chat.history.HistoryChannel
import com.flxrs.dankchat.ui.chat.history.MessageHistoryViewModel
import com.flxrs.dankchat.ui.chat.message.MessageOptionsViewModel
import com.flxrs.dankchat.ui.chat.user.UserPopupViewModel
import com.flxrs.dankchat.utils.AppLifecycleListener.AppLifecycle
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MessageHistorySheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var backDispatcher: OnBackPressedDispatcher
    private lateinit var navigation: SheetNavigationViewModel

    @After
    fun tearDown() = stopKoin()

    @Test
    fun `switching the channel fades from the old messages to the new ones`() {
        setContent()
        openHistory(FORSEN)
        composeRule.onNodeWithText("History: forsen").performClick()
        composeRule.waitForIdle()

        val frames = recordFrames { composeRule.onNodeWithText("nymn").performClick() }

        assertTrue(frames.any { it.old == 1 && it.new == 1 }, "never animated: $frames")
        assertTrue(frames.all { it.old <= 1 && it.new <= 1 && it.empty == 0 }, "wrong content: $frames")
        assertEquals(expected = Frame(old = 0, new = 1, empty = 0), actual = frames.last())
    }

    @Test
    fun `switching to an empty channel keeps the old messages while they fade out`() {
        setContent()
        openHistory(FORSEN)
        composeRule.onNodeWithText("History: forsen").performClick()
        composeRule.waitForIdle()

        val frames = recordFrames { composeRule.onNodeWithText("empty").performClick() }

        assertTrue(frames.any { it.old == 1 && it.empty == 1 }, "never animated: $frames")
        assertTrue(frames.all { it.empty <= 1 }, "wrong content: $frames")
        assertEquals(expected = Frame(old = 0, new = 0, empty = 1), actual = frames.last())
    }

    @Test
    fun `opening another channel shows nothing of the previous one`() {
        setContent()
        openHistory(FORSEN)
        composeRule.runOnIdle { navigation.closeFullScreenSheet() }
        composeRule.waitForIdle()

        val frames = recordFrames { navigation.openHistory(HistoryChannel.Channel(NYMN)) }

        assertTrue(frames.all { it.old == 0 && it.oldTitle == 0 && it.new <= 1 && it.empty == 0 }, "wrong content: $frames")
        assertEquals(expected = Frame(old = 0, new = 1, empty = 0), actual = frames.last())
    }

    @Test
    fun `channel dropdown opens in full size after it was closed with a back swipe`() {
        setContent()
        openHistory(FORSEN)
        composeRule.onNodeWithText("History: forsen").performClick()
        composeRule.waitForIdle()
        val expected = widthOnScreen("nymn")

        swipeBack()
        composeRule.onNodeWithText("nymn").assertDoesNotExist()
        composeRule.onNodeWithText("History: forsen").performClick()
        composeRule.waitForIdle()

        assertEquals(expected, widthOnScreen("nymn"))
    }

    private fun setContent() {
        val chatMessageRepository: ChatMessageRepository = mockk(relaxed = true) {
            every { channels } returns MutableStateFlow(listOf(FORSEN, NYMN, EMPTY))
            every { getChat(FORSEN) } returns messages(FORSEN, text = "old message")
            every { getChat(NYMN) } returns messages(NYMN, text = "new message")
            every { getChat(EMPTY) } returns MutableStateFlow(emptyList<ChatItem>().toImmutableList())
        }
        val chatSettings: ChatSettingsDataStore = mockk(relaxed = true) { every { settings } returns MutableStateFlow(ChatSettings()) }
        val appearanceSettings: AppearanceSettingsDataStore = mockk(relaxed = true) { every { settings } returns MutableStateFlow(AppearanceSettings()) }
        val dispatchers: DispatchersProvider = mockk { every { default } returns Dispatchers.Default }
        startKoin {
            modules(
                module {
                    viewModel<EmoteInfoViewModel> { mockk(relaxed = true) }
                    viewModel<UserPopupViewModel> { mockk(relaxed = true) }
                    viewModel<MessageOptionsViewModel> { mockk(relaxed = true) }
                    viewModel { navigation }
                    viewModel { params ->
                        MessageHistoryViewModel(
                            initialChannel = params[0],
                            initialQuery = params[1],
                            chatMessageRepository = chatMessageRepository,
                            usersRepository = mockk(relaxed = true),
                            chatMessageMapper = ChatMessageMapper(mockk(relaxed = true), mockk(relaxed = true)),
                            preferenceStore = mockk(relaxed = true) { every { getChannelsWithRenamesFlow() } returns flowOf(emptyList()) },
                            appearanceSettingsDataStore = appearanceSettings,
                            chatSettingsDataStore = chatSettings,
                            dispatchersProvider = dispatchers,
                        )
                    }
                },
            )
        }
        navigation = SheetNavigationViewModel(
            savedStateHandle = SavedStateHandle(),
            chatChannelProvider = mockk { every { activeChannel } returns MutableStateFlow(null) },
            chatNotificationRepository = mockk(relaxed = true),
            appLifecycleListener = mockk { every { appState } returns MutableStateFlow(AppLifecycle.Background) },
        )
        composeRule.setContent {
            backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            val state by navigation.fullScreenSheetState.collectAsState()
            CompositionLocalProvider(LocalEmoteAnimationCoordinator provides mockk(relaxed = true)) {
                FullScreenSheetOverlay(
                    sheetState = state,
                    mentionViewModel = mockk(relaxed = true),
                    uiStates = remember { FullScreenSheetUiStates() },
                    onDismiss = navigation::closeFullScreenSheet,
                    onDismissReplies = {},
                )
            }
        }
    }

    private fun openHistory(channel: UserName) {
        composeRule.runOnIdle { navigation.openHistory(HistoryChannel.Channel(channel)) }
        composeRule.waitUntil(timeoutMillis = 5_000) { count("message 0") > 0 }
        composeRule.waitForIdle()
    }

    private fun recordFrames(change: () -> Unit): List<Frame> {
        composeRule.mainClock.autoAdvance = false
        change()
        return List(FRAME_COUNT) {
            // Messages are mapped on Dispatchers.Default
            Thread.sleep(5)
            composeRule.mainClock.advanceTimeByFrame()
            Frame(old = count("old message 0"), new = count("new message 0"), empty = count("No messages match"), oldTitle = count("History: forsen"))
        }
    }

    private fun swipeBack() {
        composeRule.runOnIdle {
            backDispatcher.dispatchOnBackStarted(BackEventCompat(touchX = 0f, touchY = 300f, progress = 0f, swipeEdge = BackEventCompat.EDGE_LEFT))
            backDispatcher.dispatchOnBackProgressed(BackEventCompat(touchX = 100f, touchY = 300f, progress = 0.9f, swipeEdge = BackEventCompat.EDGE_LEFT))
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { backDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    // Semantics bounds ignore graphicsLayer scale
    private fun widthOnScreen(text: String): Float {
        val coordinates = composeRule
            .onNodeWithText(text)
            .fetchSemanticsNode()
            .layoutInfo.coordinates
        return coordinates.localToWindow(Offset(coordinates.size.width.toFloat(), 0f)).x - coordinates.localToWindow(Offset.Zero).x
    }

    private fun count(text: String) = composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().size

    private fun messages(
        channel: UserName,
        text: String,
    ) = MutableStateFlow(
        List(3) {
            ChatItem(
                PrivMessage(
                    id = "$text$it",
                    channel = channel,
                    sourceChannel = null,
                    name = "user".toUserName(),
                    displayName = "User".toDisplayName(),
                    message = "$text $it",
                    tags = emptyMap(),
                ),
            )
        }.toImmutableList(),
    )

    private data class Frame(
        val old: Int,
        val new: Int,
        val empty: Int,
        val oldTitle: Int = 0,
    )

    private companion object {
        const val FRAME_COUNT = 60
        val FORSEN = "forsen".toUserName()
        val NYMN = "nymn".toUserName()
        val EMPTY = "empty".toUserName()
    }
}
