package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShieldModeRequestDto(
    @SerialName("is_active") val isActive: Boolean,
)
