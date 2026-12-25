package com.flxrs.dankchat.data.api.seventv

data class SevenTVUserDetails(
    val id: String,
    // null while the channel has a 7TV account but no active emote set
    val activeEmoteSetId: String?,
    val connectionIndex: Int,
)
