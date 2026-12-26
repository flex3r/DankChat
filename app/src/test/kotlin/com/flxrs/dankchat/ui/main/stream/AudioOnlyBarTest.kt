package com.flxrs.dankchat.ui.main.stream

import android.app.Application
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.flxrs.dankchat.data.toUserName
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AudioOnlyBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `press effect stays inside the rounded shape`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalIndication provides FillWhilePressed) {
                AudioOnlyBar(channel = "forsen".toUserName(), onExpandVideo = {}, onClose = {}, modifier = Modifier.fillMaxWidth().testTag("bar"))
            }
        }

        composeRule.onNodeWithTag("bar").performTouchInput { down(Offset(x = 150f, y = 20f)) }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()

        val pixels = composeRule.onNodeWithTag("bar").captureToImage().toPixelMap()
        assertEquals(Color.Magenta, pixels[pixels.width / 2, pixels.height / 2])
        assertNotEquals(Color.Magenta, pixels[0, 0])
        assertNotEquals(Color.Magenta, pixels[pixels.width - 1, pixels.height - 1])
    }

    // captureToImage doesn't include ripples
    private object FillWhilePressed : IndicationNodeFactory {
        override fun create(interactionSource: InteractionSource): DelegatableNode = FillNode(interactionSource)

        override fun equals(other: Any?): Boolean = this === other

        override fun hashCode(): Int = 0
    }

    private class FillNode(
        private val interactionSource: InteractionSource,
    ) : Modifier.Node(),
        DrawModifierNode {
        private var isPressed = false

        override fun onAttach() {
            coroutineScope.launch {
                interactionSource.interactions.collect {
                    isPressed = it is PressInteraction.Press
                    invalidateDraw()
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (isPressed) {
                drawRect(Color.Magenta)
            }
        }
    }
}
