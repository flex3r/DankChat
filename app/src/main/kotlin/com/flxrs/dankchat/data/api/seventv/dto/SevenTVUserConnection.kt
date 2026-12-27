package com.flxrs.dankchat.data.api.seventv.dto

import kotlinx.serialization.Serializable

@Serializable
data class SevenTVUserConnection(
    val platform: String,
) {
    companion object {
        const val twitch = "TWITCH"
    }
}
