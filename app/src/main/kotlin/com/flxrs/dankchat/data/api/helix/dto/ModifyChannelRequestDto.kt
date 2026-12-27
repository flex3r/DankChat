package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ModifyChannelRequestDto(
    @SerialName("game_id") val gameId: String? = null,
    val title: String? = null,
)
