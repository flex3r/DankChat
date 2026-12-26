package com.flxrs.dankchat.ui.chat.messages

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.ui.chat.ChatMessageUiState
import com.flxrs.dankchat.ui.chat.emote.LocalEmoteAnimationCoordinator
import com.flxrs.dankchat.utils.TextResource
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class AutomodMessageTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `only the ban text opens the ban dialog`() {
        val message = ChatMessageUiState.AutomodMessageUi(
            id = "1",
            tag = 0,
            timestamp = "",
            lightBackgroundColor = Color.White,
            darkBackgroundColor = Color.Black,
            textAlpha = 1f,
            heldMessageId = "held",
            channel = "forsen".toUserName(),
            badges = persistentListOf(),
            userDisplayName = "user",
            rawNameColor = 0,
            messageText = null,
            reason = TextResource.Plain("reason"),
            status = ChatMessageUiState.AutomodMessageUi.AutomodMessageStatus.Denied,
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalEmoteAnimationCoordinator provides mockk(relaxed = true)) {
                AutomodMessageComposable(message = message, fontSize = 14f, onAllow = { _, _ -> }, onDeny = { _, _ -> }, onMessageLongClick = {}, onBanUser = {})
            }
        }

        val text = composeRule
            .onNodeWithText("Denied", substring = true)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .first()
        val link = text.getStringAnnotations(start = 0, end = text.length).single { it.item == "ban" }
        assertEquals(expected = "Ban user", actual = text.text.substring(link.start, link.end))
        assertEquals(expected = "Denied  ", actual = text.text.substring(link.start - 8, link.start))
    }
}
