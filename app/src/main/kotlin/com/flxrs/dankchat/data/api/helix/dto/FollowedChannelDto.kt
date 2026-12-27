package com.flxrs.dankchat.data.api.helix.dto

import com.flxrs.dankchat.data.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FollowedChannelDto(
    @SerialName(value = "broadcaster_id") val broadcasterId: UserId,
    @SerialName(value = "followed_at") val followedAt: String,
)
