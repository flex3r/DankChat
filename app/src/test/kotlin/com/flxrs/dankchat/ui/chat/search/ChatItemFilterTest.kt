package com.flxrs.dankchat.ui.chat.search

import android.app.Application
import com.flxrs.dankchat.data.chat.ChatItem
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ChatItemFilterTest {
    @Test
    fun `link filter matches links with and without a scheme`() {
        assertTrue(hasLink("look https://youtube.com/watch?v=x"))
        assertTrue(hasLink("look (https://youtube.com)"))
        assertTrue(hasLink("look youtube.com/watch?v=x"))
    }

    @Test
    fun `link filter ignores messages without a link`() {
        assertFalse(hasLink("forsenE"))
        assertFalse(hasLink("wait... what. ok"))
    }

    private fun hasLink(text: String): Boolean {
        val message =
            PrivMessage(
                channel = "forsen".toUserName(),
                sourceChannel = null,
                name = "forsen".toUserName(),
                displayName = "forsen".toDisplayName(),
                message = text,
                tags = emptyMap(),
            )
        return ChatItemFilter.matches(ChatItem(message), listOf(ChatSearchFilter.HasLink(negate = false)))
    }
}
