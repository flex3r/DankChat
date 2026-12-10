package com.flxrs.dankchat.data.twitch.emote

// Emote ids are only unique within a provider, the names are stored with the emote usages
enum class EmoteProvider {
    Twitch,
    FrankerFaceZ,
    BetterTTV,
    SevenTV,

    // Usages that were stored without their provider
    Unknown,
}

val EmoteType.provider: EmoteProvider
    get() =
        when (this) {
            is EmoteType.ChannelTwitchEmote,
            is EmoteType.ChannelTwitchBitEmote,
            is EmoteType.ChannelTwitchFollowerEmote,
            EmoteType.GlobalTwitchEmote,
            -> EmoteProvider.Twitch

            is EmoteType.ChannelFFZEmote,
            is EmoteType.GlobalFFZEmote,
            -> EmoteProvider.FrankerFaceZ

            is EmoteType.ChannelBTTVEmote,
            EmoteType.GlobalBTTVEmote,
            -> EmoteProvider.BetterTTV

            is EmoteType.ChannelSevenTVEmote,
            is EmoteType.GlobalSevenTVEmote,
            -> EmoteProvider.SevenTV
        }
