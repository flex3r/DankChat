package com.flxrs.dankchat.ui.main

import android.app.Application
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.flxrs.dankchat.preferences.appearance.FabAnchor
import com.flxrs.dankchat.ui.chat.ChatScreen
import com.flxrs.dankchat.ui.chat.ChatScreenCallbacks
import com.flxrs.dankchat.ui.chat.ChatScrollState
import kotlinx.collections.immutable.persistentListOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp-mdpi")
class EdgeGestureGuardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val droppedAt = mutableListOf<FabAnchor>()
    private lateinit var view: View
    private lateinit var pagerState: PagerState
    private var longPressMillis = 0L

    @Before
    fun setUp() {
        composeRule.setContent {
            view = LocalView.current
            longPressMillis = LocalViewConfiguration.current.longPressTimeoutMillis
            pagerState = rememberPagerState { 2 }
            var isFabDragged by remember { mutableStateOf(false) }
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                modifier = Modifier.fillMaxSize().edgeGestureGuard(isChildDragged = { isFabDragged }),
            ) {
                ChatScreen(
                    messages = persistentListOf(),
                    fontSize = 14f,
                    callbacks = ChatScreenCallbacks(
                        onUserClick = { _, _, _, _, _, _ -> },
                        onMessageLongClick = { _, _, _ -> },
                    ),
                    scrollState = remember { ChatScrollState() },
                    showInput = false,
                    fabAnchor = FabAnchor.BottomEnd,
                    onFabPositionChange = { anchor, _, _ -> droppedAt += anchor },
                    onFabDragChange = { isFabDragged = it },
                )
            }
        }
        composeRule.runOnIdle {
            val insets = WindowInsetsCompat
                .Builder()
                .setInsets(WindowInsetsCompat.Type.systemGestures(), Insets.of(EDGE_PX, 0, EDGE_PX, 0))
                .build()
            ViewCompat.dispatchApplyWindowInsets(view.rootView, insets)
        }
    }

    @Test
    fun `floating button can be dragged out of the edge zone`() {
        swipeLeftFromButton(holdMillis = longPressMillis + 1)

        assertEquals(listOf(FabAnchor.Free), droppedAt)
    }

    @Test
    fun `swipe from the edge zone does not change the page`() {
        swipeLeftFromButton(holdMillis = 0)

        assertEquals(emptyList(), droppedAt)
        assertEquals(0, pagerState.currentPage)
    }

    private fun swipeLeftFromButton(holdMillis: Long) {
        val button = composeRule.onNodeWithContentDescription("Show input").getBoundsInRoot()
        val root = composeRule.onRoot()
        root.performTouchInput { down(Offset((button.right - 2.dp).toPx(), ((button.top + button.bottom) / 2).toPx())) }
        composeRule.mainClock.advanceTimeBy(holdMillis)
        repeat(5) { root.performTouchInput { moveBy(Offset(-60f, 0f)) } }
        root.performTouchInput { up() }
        composeRule.waitForIdle()
    }

    private companion object {
        const val EDGE_PX = 40
    }
}
