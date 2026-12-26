package com.flxrs.dankchat.ui.chat.search

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class ChatSearchFilterParserTest {
    @Test
    fun `negation without a term is ignored`() {
        assertEquals(emptyList(), ChatSearchFilterParser.parse("-"))
        assertEquals(emptyList(), ChatSearchFilterParser.parse("! "))
        assertEquals(
            listOf<ChatSearchFilter>(ChatSearchFilter.Text(query = "a", negate = false), ChatSearchFilter.Text(query = "b", negate = false)),
            ChatSearchFilterParser.parse("a - b"),
        )
    }

    @Test
    fun `negated term is parsed`() {
        assertEquals(listOf<ChatSearchFilter>(ChatSearchFilter.Text(query = "a", negate = true)), ChatSearchFilterParser.parse("-a"))
    }
}
