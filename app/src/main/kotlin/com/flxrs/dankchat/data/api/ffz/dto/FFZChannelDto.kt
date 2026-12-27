package com.flxrs.dankchat.data.api.ffz.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FFZChannelDto(
    @SerialName(value = "room") val room: FFZRoomDto,
    @SerialName(value = "sets") val sets: Map<String, FFZEmoteSetDto>,
)
