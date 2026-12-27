package com.flxrs.dankchat.data.api.helix.dto

import com.flxrs.dankchat.data.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CommercialRequestDto(
    @SerialName("broadcaster_id") val broadcastUserId: UserId,
    val length: Int,
)
