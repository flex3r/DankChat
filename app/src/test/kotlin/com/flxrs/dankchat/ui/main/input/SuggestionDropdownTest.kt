package com.flxrs.dankchat.ui.main.input

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.flxrs.dankchat.ui.chat.suggestion.Suggestion
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class SuggestionDropdownTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `picked suggestion stays in the closing list without taking another click`() {
        var suggestions by mutableStateOf<ImmutableList<Suggestion>>(persistentListOf(Suggestion.CommandSuggestion("/ban")))
        var clicks = 0
        composeRule.setContent {
            SuggestionDropdown(
                suggestions = suggestions,
                animateEmotes = false,
                onSuggestionClick = {
                    clicks++
                    suggestions = persistentListOf()
                },
            )
        }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithText("/ban").performClick()
        composeRule.mainClock.advanceTimeBy(MID_ANIMATION_MILLIS)
        composeRule.onNodeWithText("/ban").assertExists().performClick()
        composeRule.mainClock.advanceTimeByFrame()

        assertEquals(expected = 1, actual = clicks)

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("/ban").assertDoesNotExist()
    }

    private companion object {
        const val MID_ANIMATION_MILLIS = 64L
    }
}
