package com.flxrs.dankchat.data.api.seventv.dto

import com.flxrs.dankchat.data.DisplayName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SevenTVEmoteOwnerDto(
    @SerialName(value = "display_name") val displayName: DisplayName?,
)
