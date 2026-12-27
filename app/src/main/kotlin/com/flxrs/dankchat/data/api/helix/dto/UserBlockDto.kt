package com.flxrs.dankchat.data.api.helix.dto

import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserBlockDto(
    @SerialName(value = "user_id") val id: UserId,
    @SerialName(value = "user_login") val name: UserName,
)
