package com.flxrs.dankchat.ui.main.stream

import android.app.Application
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

// An 800x360 pane leaves room for a 640x360 player with 80 wide bars on both sides
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w891dp-h411dp-land-mdpi")
class TheaterStreamModifiersTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var player: View
    private var dockedChatInset by mutableFloatStateOf(0f)
    private val playerSizes = mutableSetOf<Pair<Int, Int>>()
    private val playerTouches = mutableListOf<Offset>()
    private var barTaps = 0
    private var barDoubleTaps = 0
    private var chatDrag = 0f
    private var chatDragEnds = 0

    @Before
    fun setUp() {
        composeRule.setContent {
            val context = LocalContext.current
            player = remember {
                View(context).apply {
                    addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ -> playerSizes += (right - left) to (bottom - top) }
                    setOnTouchListener { _, event ->
                        if (event.action == MotionEvent.ACTION_DOWN) playerTouches += Offset(event.x, event.y)
                        true
                    }
                }
            }
            Box(
                Modifier
                    .testTag("pane")
                    .pointerInput(Unit) {
                        detectTheaterBarGestures(
                            onTap = { barTaps++ },
                            onDoubleTap = { barDoubleTaps++ },
                            onChatDrag = { chatDrag += it },
                            onChatDragEnd = { chatDragEnds++ },
                        )
                    }.size(width = 800.dp, height = 360.dp),
            ) {
                AndroidView(factory = { player }, modifier = Modifier.fitTheaterStream(player) { dockedChatInset })
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `docked chat scales the player without resizing it`() {
        assertEquals(expected = 1f, actual = player.scaleX)

        dockedChatInset = 160f
        composeRule.waitForIdle()
        assertEquals(expected = 1f, actual = player.scaleX)

        dockedChatInset = 480f
        composeRule.waitForIdle()
        assertEquals(expected = 320f, actual = player.width * player.scaleX)
        assertEquals(expected = 180f, actual = player.height * player.scaleY)
        assertEquals(expected = setOf(640 to 360), actual = playerSizes)
    }

    @Test
    fun `touches reach the matching spot of a scaled player`() {
        dockedChatInset = 480f
        composeRule.waitForIdle()

        // The scaled player covers 240..560 x 90..270
        tapPane(x = 250f, y = 100f)

        assertEquals(expected = listOf(Offset(20f, 20f)), actual = playerTouches)
        assertEquals(expected = 0, actual = barTaps)
    }

    @Test
    fun `bars around a scaled player report taps`() {
        dockedChatInset = 480f
        composeRule.waitForIdle()

        tapPane(x = 400f, y = 40f)

        assertEquals(expected = 1, actual = barTaps)
        assertEquals(expected = 0, actual = barDoubleTaps)
        assertEquals(expected = emptyList(), actual = playerTouches)
    }

    @Test
    fun `double tap on a bar is reported`() {
        composeRule.onNodeWithTag("pane").performTouchInput {
            click(Offset(780f, 100f))
            advanceEventTime(100)
            click(Offset(780f, 100f))
        }

        composeRule.waitForIdle()
        assertEquals(expected = 1, actual = barDoubleTaps)
    }

    @Test
    fun `drag on the end bar moves the chat`() {
        dragFrom(x = 780f)

        assertEquals(expected = 1, actual = chatDragEnds)
        assertEquals(expected = -80f, actual = chatDrag)
        assertEquals(expected = 0, actual = barTaps)
    }

    @Test
    fun `drag on the start bar is ignored`() {
        dragFrom(x = 79f)

        assertEquals(expected = 0, actual = chatDragEnds)
        assertEquals(expected = 0f, actual = chatDrag)
        assertEquals(expected = 0, actual = barTaps)
    }

    private fun tapPane(
        x: Float,
        y: Float,
    ) {
        composeRule.onNodeWithTag("pane").performTouchInput { click(Offset(x, y)) }
        composeRule.waitForIdle()
    }

    private fun dragFrom(x: Float) {
        composeRule.onNodeWithTag("pane").performTouchInput {
            down(Offset(x, 100f))
            // The first move only crosses the touch slop
            repeat(3) { moveBy(Offset(x = -40f, y = 0f)) }
            up()
        }
        composeRule.waitForIdle()
    }
}
