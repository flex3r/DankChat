package com.flxrs.dankchat.ui.main.dialog

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.channel.ChannelListing
import com.flxrs.dankchat.data.repo.channel.ChannelLiveStatus
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class AddChannelSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened = mutableListOf<List<UserName>>()
    private var dismissals = 0

    private val live = (1..34).map { ChannelListing(UserName("live$it"), DisplayName("live$it"), status = ChannelLiveStatus.Live("Just Chatting", viewerCount = 100 - it)) }
    private val offline = (1..20).map { ChannelListing(UserName("offline$it"), DisplayName("offline$it")) }
    private var sources by mutableStateOf(AddChannelSources(LoadState.Loaded(live), LoadState.Loaded(offline)))

    private val channels = AddChannelContent.Channels(
        query = "",
        sections = persistentListOf(
            AddChannelSection(
                AddChannelSectionType.Live,
                persistentListOf(
                    item("summit1g", status = ChannelLiveStatus.Live("Grand Theft Auto V", viewerCount = 14_800)),
                    item("forsen", status = ChannelLiveStatus.Live(null, viewerCount = 5602), selection = AddChannelSelection.Added),
                ),
            ),
        ),
    )

    @Test
    fun `row opens the channel and closes the sheet`() {
        showSheet(channels)

        composeRule.onNodeWithText("summit1g").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(listOf(UserName("summit1g"))), opened)
        assertEquals(1, dismissals)
    }

    @Test
    fun `long section closes after scrolling through it`() {
        showLongSheet()

        composeRule.onNodeWithText("Live").performClick()
        composeRule.onNode(hasScrollToKeyAction()).performScrollToKey("Live-live20")
        composeRule.onNodeWithText("Live").assertIsDisplayed()
        composeRule.onNodeWithText("Live").performClick()

        composeRule.onNodeWithText("Live").assertIsDisplayed()
        composeRule.onNodeWithText("live1").assertIsDisplayed()
        composeRule.onNodeWithText("live6").assertDoesNotExist()
        composeRule.onNodeWithText("Offline").assertExists()
    }

    @Test
    fun `selected channels are added with the button at half height`() {
        showLongSheet()

        composeRule.onNodeWithContentDescription("Add live1").performClick()
        // Rows select instead of opening once something is selected
        composeRule.onNodeWithText("live2").performClick()
        assertEquals(emptyList(), opened)

        composeRule.onNodeWithText("Add 2 channels").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(listOf(UserName("live1"), UserName("live2"))), opened)
        assertEquals(1, dismissals)
    }

    @Test
    fun `swiping down from full height closes the sheet`() {
        showLongSheet()
        composeRule.onNode(hasSetTextAction()).performClick()

        composeRule.onNode(hasScrollToKeyAction()).performTouchInput {
            swipe(start = center, end = center + Offset(x = 0f, y = 200f), durationMillis = 400)
        }
        composeRule.waitForIdle()

        assertEquals(1, dismissals)
    }

    @Test
    fun `sections still open after swiping to full height`() {
        showLongSheet()
        composeRule.onNodeWithText("live1").performTouchInput { swipe(start = center, end = center - Offset(x = 0f, y = 250f), durationMillis = 250) }

        composeRule.onNodeWithText("Live").performClick()

        assertEquals(setOf(AddChannelSectionType.Live), sources.expandedSections)
    }

    @Test
    fun `field is not focused when the sheet opens`() {
        showSheet(channels)

        composeRule.onNode(hasSetTextAction()).assertIsNotFocused()
        composeRule.onNodeWithText("Grand Theft Auto V").assertIsDisplayed()
    }

    @Test
    fun `empty follow list is visible at half height`() {
        showSheet(AddChannelContent.NoFollowedChannels)

        composeRule.onNodeWithText("No followed channels").assertIsDisplayed()
    }

    private fun showLongSheet() = showSheet(
        state = { sources.toUiState(input = "", addedChannels = emptySet()) },
        onToggleChannel = { name ->
            sources = when {
                sources.selected.any { it.name == name } -> sources.deselect(name)
                else -> sources.select(listOf(name))
            }
        },
        onToggleSection = { sources = sources.toggleSection(it) },
    )

    private fun showSheet(content: AddChannelContent) = showSheet(state = { AddChannelUiState(content) })

    private fun showSheet(
        state: () -> AddChannelUiState,
        onToggleChannel: (UserName) -> Unit = {},
        onToggleSection: (AddChannelSectionType) -> Unit = {},
    ) {
        val searchFieldState = TextFieldState()
        composeRule.setContent {
            AddChannelSheet(
                state = state(),
                searchFieldState = searchFieldState,
                channelsToAdd = { sources.namesToAdd(input = "") },
                onOpenChannels = { opened += it },
                onToggleChannel = onToggleChannel,
                onToggleSection = onToggleSection,
                onRetry = {},
                onDismiss = { dismissals++ },
            )
        }
        composeRule.waitForIdle()
    }

    private fun item(
        name: String,
        status: ChannelLiveStatus = ChannelLiveStatus.Offline,
        selection: AddChannelSelection = AddChannelSelection.None,
    ) = AddChannelItem(UserName(name), displayName = name, avatarUrl = null, status = status, selection = selection)
}
