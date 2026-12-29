package com.flxrs.dankchat.data.api.helix.dto

import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChannelSearchDto(
    @SerialName(value = "broadcaster_login") val broadcasterLogin: UserName,
    @SerialName(value = "display_name") val displayName: DisplayName,
    @SerialName(value = "is_live") val isLive: Boolean,
    @SerialName(value = "game_name") val category: String? = null,
    @SerialName(value = "thumbnail_url") val avatarUrl: String? = null,
)
