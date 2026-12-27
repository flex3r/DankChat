package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RaidDto(
    @SerialName("created_at") val createdAt: String,
    @SerialName("is_mature") val isMature: Boolean,
)
