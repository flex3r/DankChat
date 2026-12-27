package com.flxrs.dankchat.data.api.seventv.dto

import kotlinx.serialization.Serializable

@Serializable
data class SevenTVEmoteSetDto(
    val id: String,
    val name: String,
    val emotes: List<SevenTVEmoteDto>?,
)
