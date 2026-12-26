package com.flxrs.dankchat.ui.chat.messages.common

import android.app.Application
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LinkificationTest {
    @Test
    fun `link without a scheme gets one`() = assertUrl(text = "example.com/a", expected = "https://example.com/a")

    @Test
    fun `link with a scheme is kept`() {
        assertUrl(text = "http://example.com/a", expected = "http://example.com/a")
        assertUrl(text = "HTTPS://example.com/a", expected = "HTTPS://example.com/a")
    }

    @Test
    fun `link that contains another link gets a scheme`() {
        assertUrl(text = "web.archive.org/web/2020/https://example.com", expected = "https://web.archive.org/web/2020/https://example.com")
        assertUrl(text = "example.com/login?next=https://example.org", expected = "https://example.com/login?next=https://example.org")
    }

    private fun assertUrl(
        text: String,
        expected: String,
    ) {
        assertEquals(listOf(expected), findLinks(text).map { it.url })
        assertEquals(listOf(expected), extractUrls(text))
    }
}
