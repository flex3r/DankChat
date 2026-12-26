package com.flxrs.dankchat.preferences.dankchataccount

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.flxrs.dankchat.R
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DankChatAccountScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `account page opens while the save failed message is visible`() {
        val eventChannel = Channel<DankChatAccountEvent>(Channel.BUFFERED)
        val viewModel: DankChatAccountViewModel = mockk(relaxed = true) {
            every { state } returns MutableStateFlow(DankChatAccountState(badge = DankChatBadgeState.NoBadges, isOpeningAccount = false))
            every { events } returns eventChannel.receiveAsFlow()
        }
        startKoin { modules(module { viewModel { viewModel } }) }
        composeRule.setContent { DankChatAccountScreen(onNavBack = {}) }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        eventChannel.trySend(DankChatAccountEvent.SaveFailed)
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.dankchat_badge_save_failed)).assertExists()
        eventChannel.trySend(DankChatAccountEvent.OpenUrl("https://example.com"))
        composeRule.mainClock.advanceTimeBy(300)

        assertEquals(expected = "https://example.com", actual = shadowOf(composeRule.activity).nextStartedActivity?.dataString)
    }
}
