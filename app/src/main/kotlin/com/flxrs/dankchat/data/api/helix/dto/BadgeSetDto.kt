package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BadgeSetDto(
    @SerialName("set_id") val id: String,
    val versions: List<BadgeDto>,
)
