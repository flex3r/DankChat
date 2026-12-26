package com.flxrs.dankchat.ui.main.dialog

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.flxrs.dankchat.data.twitch.emote.ChatMessageEmoteType
import com.flxrs.dankchat.data.twitch.emote.EmoteType
import com.flxrs.dankchat.data.twitch.emote.GenericEmote
import com.flxrs.dankchat.ui.chat.emote.EmoteSheetData
import com.flxrs.dankchat.ui.chat.emote.toBasicEmoteInfoItem
import com.flxrs.dankchat.ui.chat.emote.toEmoteSheetData
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class EmoteInfoDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val openedLinks = mutableListOf<String>()

    @Test
    fun `cheermote has its own label and no link`() {
        showEmote(EmoteSheetData(id = "Cheer_100", code = "Cheer100", url = "", type = ChatMessageEmoteType.Cheermote))

        composeRule.onNodeWithText("Cheermote").assertIsDisplayed()
        composeRule.onNodeWithText("Copy").assertIsDisplayed()
        composeRule.onNodeWithText("Open emote link").assertDoesNotExist()
    }

    @Test
    fun `Twitch emote opens its link`() {
        showEmote(EmoteSheetData(id = "25", code = "Kappa", url = "", type = ChatMessageEmoteType.TwitchEmote))

        composeRule.onNodeWithText("Twitch Emote").assertIsDisplayed()
        composeRule.onNodeWithText("Open emote link").performClick()

        assertEquals(listOf("https://chatvau.lt/emote/twitch/25"), openedLinks)
    }

    @Test
    fun `zero width emote is labeled`() {
        val emote = GenericEmote(code = "SoSnowy", url = "", lowResUrl = "", id = "1", scale = 1, emoteType = EmoteType.GlobalSevenTVEmote(null, null), isOverlayEmote = true)

        showEmote(emote.toEmoteSheetData())

        composeRule.onNodeWithText("(Zero Width)").assertIsDisplayed()
    }

    private fun showEmote(emote: EmoteSheetData) {
        composeRule.setContent {
            EmoteInfoDialog(
                items = persistentListOf(emote.toBasicEmoteInfoItem()),
                isLoggedIn = true,
                onUseEmote = {},
                onCopyEmote = {},
                onOpenLink = { openedLinks += it },
                onDismiss = {},
            )
        }
        composeRule.waitForIdle()
    }
}
