package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserFollowsDataDto(
    @SerialName(value = "followed_at") val followedAt: String,
)
