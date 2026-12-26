package com.flxrs.dankchat.ui.chat

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SwipeDownToHideTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `changed threshold applies to the next swipe`() {
        var threshold by mutableFloatStateOf(24f)
        var hideCount = 0
        composeRule.setContent {
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .testTag("input")
                    .swipeDownToHide(enabled = true, thresholdPx = threshold, onHide = { hideCount++ }),
            )
        }

        swipeDown(distance = 40f)
        assertEquals(expected = 1, actual = hideCount)

        threshold = 56f
        composeRule.waitForIdle()
        swipeDown(distance = 40f)
        assertEquals(expected = 1, actual = hideCount)
        swipeDown(distance = 60f)
        assertEquals(expected = 2, actual = hideCount)
    }

    private fun swipeDown(distance: Float) {
        composeRule.onNodeWithTag("input").performTouchInput {
            down(Offset(x = 50f, y = 50f))
            moveBy(Offset(x = 0f, y = distance))
            up()
        }
        composeRule.waitForIdle()
    }
}
