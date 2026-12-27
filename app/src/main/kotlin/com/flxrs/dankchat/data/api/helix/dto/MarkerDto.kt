package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MarkerDto(
    val id: String,
    val description: String?,
    @SerialName("created_at") val createdAt: String,
    @SerialName("position_seconds") val positionSeconds: Int,
)
