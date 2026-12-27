package com.flxrs.dankchat.data.api.helix.dto

import com.flxrs.dankchat.data.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BanRequestDataDto(
    @SerialName("user_id")
    val userId: UserId,
    val duration: Int?,
    val reason: String?,
)
