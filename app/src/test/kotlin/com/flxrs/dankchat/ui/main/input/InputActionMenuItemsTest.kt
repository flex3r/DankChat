package com.flxrs.dankchat.ui.main.input

import com.flxrs.dankchat.preferences.appearance.InputAction
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class InputActionMenuItemsTest {
    @Test
    fun `theater is offered while the video is shown`() {
        val state = streamState(isAudioOnly = false)

        assertTrue(state.overflowMenuItems(emptyList()).any { it.action == InputAction.Theater })
        assertTrue(state.fabMenuItems(listOf(InputAction.Theater)).any { it.action == InputAction.Theater })
    }

    @Test
    fun `theater is not offered in audio only mode`() {
        val state = streamState(isAudioOnly = true)

        assertFalse(state.overflowMenuItems(emptyList()).any { it.action == InputAction.Theater })
        assertFalse(state.fabMenuItems(listOf(InputAction.Theater)).any { it.action == InputAction.Theater })
    }

    private fun streamState(isAudioOnly: Boolean) = InputActionsState(
        isInputShown = true,
        enabled = true,
        hasLastMessage = false,
        isStreamActive = true,
        isAudioOnly = isAudioOnly,
        hasStreamData = true,
        isFullscreen = false,
        isTTSEnabled = false,
        isTheaterMode = false,
        isModerator = false,
        debugMode = false,
    )
}
