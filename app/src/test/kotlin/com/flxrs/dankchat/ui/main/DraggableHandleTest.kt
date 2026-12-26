package com.flxrs.dankchat.ui.main

import android.app.Application
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class DraggableHandleTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `drag end is reported when the finger lifts`() = assertDragEndReported { up() }

    @Test
    fun `drag end is reported when the system cancels the touch`() = assertDragEndReported { cancel() }

    private fun assertDragEndReported(finish: TouchInjectionScope.() -> Unit) {
        var dragged = 0f
        var dragEnds = 0
        composeRule.setContent {
            DraggableHandle(onDrag = { dragged += it }, onDragEnd = { dragEnds++ }, modifier = Modifier.testTag("handle"))
        }

        composeRule.onNodeWithTag("handle").performTouchInput {
            down(center)
            repeat(3) { moveBy(Offset(x = 40f, y = 0f)) }
            finish()
        }

        composeRule.waitForIdle()
        assertTrue(dragged > 0f)
        assertEquals(expected = 1, actual = dragEnds)
    }
}
