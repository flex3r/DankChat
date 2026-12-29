package com.flxrs.dankchat.ui.main

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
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
@Config(application = Application::class, qualifiers = "w411dp-h891dp-mdpi")
class InputPopupDismissTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var toolbarTaps = 0
    private var sheetTaps = 0
    private var dismissals = 0

    @Test
    fun `toolbar takes taps while an input popup is open`() {
        setLayout(isSheetOpen = false)

        tapAt(y = 20f)
        assertEquals(expected = 1, actual = toolbarTaps)

        tapAt(y = 400f)
        assertEquals(expected = 1, actual = dismissals)
    }

    @Test
    fun `tap on a sheet dismisses the input popup`() {
        setLayout(isSheetOpen = true)

        tapAt(y = 400f)

        assertEquals(expected = 1, actual = dismissals)
        assertEquals(expected = 0, actual = sheetTaps)
    }

    private fun tapAt(y: Float) {
        composeRule.onNodeWithTag("root").performTouchInput { click(Offset(x = 200f, y = y)) }
        composeRule.waitForIdle()
    }

    private fun setLayout(isSheetOpen: Boolean) {
        composeRule.setContent {
            Box(Modifier.fillMaxSize().testTag("root")) {
                NormalStackedLayout(
                    currentStream = null,
                    isAudioOnly = false,
                    isInputMultiline = false,
                    streamView = { _, _ -> },
                    hasWebViewBeenAttached = false,
                    streamState = StreamToolbarState(),
                    scaffoldContent = { _, _, _ -> },
                    floatingToolbar = { modifier, _, _, _ -> Box(modifier.height(48.dp).clickable { toolbarTaps++ }.fillMaxSize()) },
                    fullScreenSheetOverlay = {
                        if (isSheetOpen) {
                            Box(Modifier.fillMaxSize().clickable { sheetTaps++ })
                        }
                    },
                    bottomBar = {},
                    emoteMenuLayer = {},
                    snackbarHostState = SnackbarHostState(),
                    scaffoldBottomInsets = WindowInsets(0),
                    scaffoldBottomTargetDp = 0.dp,
                    inputHeightDp = 0.dp,
                    singleLineInputHeightDp = 0.dp,
                    isFullscreen = false,
                    gestureToolbarHidden = false,
                    isKeyboardVisible = false,
                    isEmoteMenuOpen = false,
                    isSheetOpen = isSheetOpen,
                    isInPipMode = false,
                    containerWidthPx = 411,
                    containerHeightPx = 891,
                    fontSize = 14,
                    keepStreamWhileTyping = true,
                    showInput = true,
                    inputPopupExpanded = true,
                    forceOverflowOpen = false,
                    swipeDownThresholdPx = 100f,
                    suggestionDropdown = {},
                    onHideInput = {},
                    onDismissInputPopup = { dismissals++ },
                )
            }
        }
    }
}
