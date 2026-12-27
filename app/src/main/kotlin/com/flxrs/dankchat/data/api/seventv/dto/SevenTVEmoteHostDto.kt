package com.flxrs.dankchat.data.api.seventv.dto

import kotlinx.serialization.Serializable

@Serializable
data class SevenTVEmoteHostDto(
    val url: String,
    val files: List<SevenTVEmoteFileDto>,
)
