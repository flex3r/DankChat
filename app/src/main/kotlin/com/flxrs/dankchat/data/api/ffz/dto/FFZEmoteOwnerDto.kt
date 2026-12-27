package com.flxrs.dankchat.data.api.ffz.dto

import com.flxrs.dankchat.data.DisplayName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FFZEmoteOwnerDto(
    @SerialName(value = "display_name") val displayName: DisplayName?,
)
