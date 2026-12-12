package com.flxrs.dankchat.utils.extensions

import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.twitch.emote.EmoteType
import com.flxrs.dankchat.data.twitch.emote.GenericEmote
import com.flxrs.dankchat.ui.chat.emotemenu.EmoteItem
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class EmoteItemsTest {
    private val channel = UserName("channel")

    @Test
    fun `emotes of a section are ordered by code ignoring case`() {
        val emotes = listOf("OMEGALUL", "Okayge", "catJAM", "monkaS").map { emote(it, EmoteType.GlobalBTTVEmote) }

        val items = emotes.toEmoteItems()

        assertEquals(expected = listOf("catJAM", "monkaS", "Okayge", "OMEGALUL"), actual = items.codes())
    }

    @Test
    fun `bit and follower emotes come after the subscriber emotes of a channel`() {
        val emotes = listOf(
            emote("aBits", EmoteType.ChannelTwitchBitEmote(channel)),
            emote("zSub", EmoteType.ChannelTwitchEmote(channel)),
            emote("bFollower", EmoteType.ChannelTwitchFollowerEmote(channel)),
            emote("cSub", EmoteType.ChannelTwitchEmote(channel)),
        )

        val items = emotes.toEmoteItemsWithFront(channel)

        assertEquals(expected = EmoteItem.Header(channel.value), actual = items.first())
        assertEquals(expected = listOf("cSub", "zSub", "aBits", "bFollower"), actual = items.codes())
    }

    @Test
    fun `section keeps the last emote of a code`() {
        val type = EmoteType.ChannelBTTVEmote(creator = DisplayName("channel"), isShared = false)
        val shared = EmoteType.ChannelBTTVEmote(creator = DisplayName("other"), isShared = true)
        val emotes = listOf(
            emote(id = "channel", code = "pepeLaugh", type = type),
            emote(id = "sadge", code = "Sadge", type = shared),
            emote(id = "shared", code = "pepeLaugh", type = shared),
            emote(id = "seasonal", code = "pepeLaugh", type = shared),
        )

        val items = emotes.toEmoteItems()

        assertEquals(expected = listOf("seasonal", "sadge"), actual = items.ids())
    }

    @Test
    fun `emotes with codes that differ in case are both kept`() {
        val emotes = listOf("catge", "Catge").map { emote(it, EmoteType.GlobalBTTVEmote) }

        val items = emotes.toEmoteItems()

        assertEquals(expected = listOf("catge", "Catge"), actual = items.codes())
    }

    @Test
    fun `emotes of different providers with the same code are both kept`() {
        val emotes = listOf(
            emote(id = "bttv", code = "Sadge", type = EmoteType.GlobalBTTVEmote),
            emote(id = "7tv", code = "Sadge", type = EmoteType.GlobalSevenTVEmote(creator = null, baseName = null)),
        )

        val items = emotes.toEmoteItems()

        assertEquals(expected = listOf("bttv", "7tv"), actual = items.ids())
    }

    @Test
    fun `subscriber section keeps the last emote of a code`() {
        val emotes = listOf(
            emote(id = "1", code = "cSub", type = EmoteType.ChannelTwitchEmote(channel)),
            emote(id = "2", code = "cSub", type = EmoteType.ChannelTwitchEmote(channel)),
        )

        val items = emotes.toEmoteItemsWithFront(channel)

        assertEquals(expected = listOf("2"), actual = items.ids())
    }

    @Test
    fun `recent emotes stay in usage order`() {
        val emotes = listOf(
            emote("monkaS", EmoteType.GlobalBTTVEmote),
            emote("catJAM", EmoteType.GlobalSevenTVEmote(creator = null, baseName = null)),
            emote("Kappa", EmoteType.GlobalTwitchEmote),
        )

        val items = emotes.toRecentEmoteItems()

        assertEquals(expected = EmoteItem.Header(title = ""), actual = items.first())
        assertEquals(expected = listOf("monkaS", "catJAM", "Kappa"), actual = items.codes())
    }

    @Test
    fun `recent emotes of different providers with the same id are both kept`() {
        val emotes = listOf(
            GenericEmote(code = "ZrehplaR", url = "", lowResUrl = "", id = "9", scale = 1, emoteType = EmoteType.GlobalFFZEmote(creator = null)),
            GenericEmote(code = "<3", url = "", lowResUrl = "", id = "9", scale = 1, emoteType = EmoteType.GlobalTwitchEmote),
            GenericEmote(code = "<3", url = "", lowResUrl = "", id = "9", scale = 1, emoteType = EmoteType.GlobalTwitchEmote),
        )

        val items = emotes.toRecentEmoteItems()

        assertEquals(expected = listOf("ZrehplaR", "<3"), actual = items.codes())
    }

    @Test
    fun `no recent emotes produce no section`() {
        assertEquals(expected = emptyList(), actual = emptyList<GenericEmote>().toRecentEmoteItems())
    }

    private fun emote(
        code: String,
        type: EmoteType,
    ): GenericEmote = GenericEmote(code = code, url = "", lowResUrl = "", id = code, scale = 1, emoteType = type)

    private fun emote(
        id: String,
        code: String,
        type: EmoteType,
    ): GenericEmote = GenericEmote(code = code, url = "", lowResUrl = "", id = id, scale = 1, emoteType = type)

    private fun List<EmoteItem>.ids(): List<String> = filterIsInstance<EmoteItem.Emote>().map { it.emote.id }

    private fun List<EmoteItem>.codes(): List<String> = filterIsInstance<EmoteItem.Emote>().map { it.emote.code }
}
