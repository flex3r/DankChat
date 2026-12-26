package com.flxrs.dankchat.ui.main

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.flxrs.dankchat.ui.chat.emote.EmoteInfoViewModel
import com.flxrs.dankchat.ui.chat.emotemenu.EmoteMenuTab
import com.flxrs.dankchat.ui.chat.emotemenu.EmoteMenuTabItem
import com.flxrs.dankchat.ui.chat.emotemenu.EmoteMenuUiState
import com.flxrs.dankchat.ui.main.sheet.EmoteMenuViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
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
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EmoteMenuOverlayTest {
    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun tearDown() = stopKoin()

    @Test
    fun `menu keeps the size of the back swipe while it slides out`() {
        val uiState = EmoteMenuUiState(tabItems = persistentListOf(EmoteMenuTabItem(EmoteMenuTab.RECENT, emptyList())), selectedTabIndex = 0, animateEmotes = false)
        startKoin {
            modules(
                module {
                    viewModel<EmoteInfoViewModel> { mockk(relaxed = true) }
                    viewModel<EmoteMenuViewModel> { mockk(relaxed = true) { every { this@mockk.uiState } returns MutableStateFlow(uiState) } }
                },
            )
        }
        var isVisible by mutableStateOf(true)
        var backProgress by mutableFloatStateOf(0f)
        composeRule.setContent {
            EmoteMenuOverlay(
                isVisible = isVisible,
                opensBehindKeyboard = false,
                totalMenuHeight = 300.dp,
                backProgress = backProgress,
                onEmoteClick = {},
                onBackspace = {},
            )
        }
        val fullWidth = buttonWidthOnScreen()
        backProgress = 0.7f
        val swipedWidth = buttonWidthOnScreen()
        assertTrue(swipedWidth < fullWidth)

        composeRule.mainClock.autoAdvance = false
        isVisible = false
        backProgress = 0f
        repeat(5) {
            composeRule.mainClock.advanceTimeByFrame()
            assertEquals(swipedWidth, buttonWidthOnScreen())
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        isVisible = true
        assertEquals(fullWidth, buttonWidthOnScreen())
    }

    // Semantics bounds ignore graphicsLayer scale
    private fun buttonWidthOnScreen(): Float {
        val coordinates = composeRule
            .onNodeWithContentDescription("Backspace")
            .fetchSemanticsNode()
            .layoutInfo.coordinates
        return coordinates.localToWindow(Offset(coordinates.size.width.toFloat(), 0f)).x - coordinates.localToWindow(Offset.Zero).x
    }
}
