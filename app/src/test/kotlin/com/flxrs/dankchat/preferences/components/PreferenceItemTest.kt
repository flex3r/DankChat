package com.flxrs.dankchat.preferences.components

import android.app.Application
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PreferenceItemTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `slider rows are not clickable`() {
        composeRule.setContent {
            SliderPreferenceItem(title = "Font size", value = 14f, range = 10f..40f, onDrag = {}, onDragFinish = {})
        }

        composeRule.onNodeWithText("Font size").assertHasNoClickAction()
    }
}
