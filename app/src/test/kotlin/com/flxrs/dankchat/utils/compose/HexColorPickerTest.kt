package com.flxrs.dankchat.utils.compose

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HexColorPickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `wheel is as wide as the picker on phones in portrait`() {
        val (pickerWidth, wheelHeight) = measurePicker()

        assertEquals(expected = 411.dp, actual = pickerWidth)
        assertEquals(expected = pickerWidth, actual = wheelHeight)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `wheel is limited on phones in landscape`() {
        val (_, wheelHeight) = measurePicker()

        assertEquals(expected = 280.dp, actual = wheelHeight)
    }

    private fun measurePicker(): Pair<Dp, Dp> {
        composeRule.setContent {
            ModalBottomSheet(onDismissRequest = {}, sheetState = rememberModalSheetState()) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    HexColorPicker(color = 0xFF00FF, showAlpha = false, onColorChange = {}, modifier = Modifier.testTag("picker"))
                }
            }
        }
        composeRule.waitForIdle()
        val picker = composeRule.onNodeWithTag("picker").getUnclippedBoundsInRoot()
        val label = composeRule.onNodeWithText("Brightness").getUnclippedBoundsInRoot()
        return picker.width to label.top - picker.top - SPACE_BELOW_WHEEL
    }

    private companion object {
        val SPACE_BELOW_WHEEL = 16.dp
    }
}
