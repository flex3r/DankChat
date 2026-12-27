package com.flxrs.dankchat.data.api.ffz.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FFZEmoteSetDto(
    @SerialName(value = "emoticons") val emotes: List<FFZEmoteDto>,
)
