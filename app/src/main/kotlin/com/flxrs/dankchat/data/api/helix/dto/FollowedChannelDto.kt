package com.flxrs.dankchat.data.api.helix.dto

import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FollowedChannelDto(
    @SerialName(value = "broadcaster_id") val broadcasterId: UserId,
    @SerialName(value = "broadcaster_login") val broadcasterLogin: UserName,
    @SerialName(value = "broadcaster_name") val broadcasterName: DisplayName,
    @SerialName(value = "followed_at") val followedAt: String,
)
