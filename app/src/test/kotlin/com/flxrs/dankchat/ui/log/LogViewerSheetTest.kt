package com.flxrs.dankchat.ui.log

import android.app.Application
import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.flxrs.dankchat.data.repo.log.LogLevel
import com.flxrs.dankchat.data.repo.log.LogLine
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

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LogViewerSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun tearDown() = stopKoin()

    @Test
    fun `back swipe that clears the selection leaves the sheet in place`() {
        val selection = MutableStateFlow(setOf(0))
        val line = LogLine(index = 0, raw = "raw", timestamp = "2026-04-04 20:15:30.123", level = LogLevel.DEBUG, thread = "main", logger = "Test", message = "log message")
        val viewModel: LogViewerViewModel = mockk(relaxed = true) {
            every { state } returns MutableStateFlow(LogViewerState(lines = persistentListOf(line)))
            every { selectedIndices } returns selection
            every { searchFieldState } returns TextFieldState()
            every { clearSelection() } answers { selection.value = emptySet() }
        }
        startKoin { modules(module { viewModel { viewModel } }) }
        lateinit var backDispatcher: OnBackPressedDispatcher
        var dismissed = false
        composeRule.setContent {
            backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            LogViewerSheet(onDismiss = { dismissed = true })
        }
        val expected = lineWidthOnScreen()

        composeRule.runOnIdle {
            backDispatcher.dispatchOnBackStarted(BackEventCompat(touchX = 0f, touchY = 300f, progress = 0f, swipeEdge = BackEventCompat.EDGE_LEFT))
            backDispatcher.dispatchOnBackProgressed(BackEventCompat(touchX = 100f, touchY = 300f, progress = 0.9f, swipeEdge = BackEventCompat.EDGE_LEFT))
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { backDispatcher.onBackPressed() }

        assertEquals(expected, lineWidthOnScreen())
        assertEquals(emptySet(), selection.value)
        assertEquals(expected = false, actual = dismissed)
    }

    // Semantics bounds ignore graphicsLayer scale
    private fun lineWidthOnScreen(): Float {
        val coordinates = composeRule
            .onNodeWithText("log message", substring = true)
            .fetchSemanticsNode()
            .layoutInfo.coordinates
        return coordinates.localToWindow(Offset(coordinates.size.width.toFloat(), 0f)).x - coordinates.localToWindow(Offset.Zero).x
    }
}
