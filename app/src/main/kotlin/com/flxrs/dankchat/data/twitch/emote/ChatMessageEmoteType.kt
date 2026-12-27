package com.flxrs.dankchat.data.twitch.emote

import com.flxrs.dankchat.data.DisplayName

sealed interface ChatMessageEmoteType {
    object TwitchEmote : ChatMessageEmoteType

    data class ChannelFFZEmote(
        val creator: DisplayName?,
    ) : ChatMessageEmoteType

    data class GlobalFFZEmote(
        val creator: DisplayName?,
    ) : ChatMessageEmoteType

    data class ChannelBTTVEmote(
        val creator: DisplayName?,
        val isShared: Boolean,
    ) : ChatMessageEmoteType

    object GlobalBTTVEmote : ChatMessageEmoteType

    data class ChannelSevenTVEmote(
        val creator: DisplayName?,
        val baseName: String?,
    ) : ChatMessageEmoteType

    data class GlobalSevenTVEmote(
        val creator: DisplayName?,
        val baseName: String?,
    ) : ChatMessageEmoteType

    data object Cheermote : ChatMessageEmoteType
}

fun EmoteType.toChatMessageEmoteType(): ChatMessageEmoteType = when (this) {
    is EmoteType.ChannelBTTVEmote -> ChatMessageEmoteType.ChannelBTTVEmote(creator, isShared)

    is EmoteType.ChannelFFZEmote -> ChatMessageEmoteType.ChannelFFZEmote(creator)

    is EmoteType.ChannelSevenTVEmote -> ChatMessageEmoteType.ChannelSevenTVEmote(creator, baseName)

    EmoteType.GlobalBTTVEmote -> ChatMessageEmoteType.GlobalBTTVEmote

    is EmoteType.GlobalFFZEmote -> ChatMessageEmoteType.GlobalFFZEmote(creator)

    is EmoteType.GlobalSevenTVEmote -> ChatMessageEmoteType.GlobalSevenTVEmote(creator, baseName)

    is EmoteType.ChannelTwitchEmote,
    is EmoteType.ChannelTwitchBitEmote,
    is EmoteType.ChannelTwitchFollowerEmote,
    EmoteType.GlobalTwitchEmote,
    -> ChatMessageEmoteType.TwitchEmote
}
