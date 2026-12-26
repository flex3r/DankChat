package com.flxrs.dankchat.utils.compose

import android.app.Application
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class InputBottomSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `error keeps its text while closing`() {
        composeRule.setContent {
            InputBottomSheet(
                title = "title",
                hint = "hint",
                defaultValue = "a",
                validate = { input -> "too short".takeIf { input.length < 2 } },
                onConfirm = {},
                onDismiss = {},
            )
        }
        composeRule.onNodeWithText("too short").assertExists()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNode(hasSetTextAction()).performTextInput("b")
        composeRule.mainClock.advanceTimeBy(MID_ANIMATION_MILLIS)

        composeRule.onNodeWithText("too short").assertExists()

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("too short").assertDoesNotExist()
    }

    private companion object {
        const val MID_ANIMATION_MILLIS = 64L
    }
}
