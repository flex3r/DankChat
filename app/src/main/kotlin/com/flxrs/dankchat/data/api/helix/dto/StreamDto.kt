package com.flxrs.dankchat.data.api.helix.dto

import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StreamDto(
    @SerialName(value = "viewer_count") val viewerCount: Int,
    @SerialName(value = "user_login") val userLogin: UserName,
    @SerialName(value = "user_name") val userName: DisplayName,
    @SerialName(value = "started_at") val startedAt: String,
    @SerialName(value = "game_name") val category: String? = null,
    @SerialName(value = "title") val title: String? = null,
)
