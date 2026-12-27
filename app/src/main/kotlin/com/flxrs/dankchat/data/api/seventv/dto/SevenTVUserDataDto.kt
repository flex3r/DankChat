package com.flxrs.dankchat.data.api.seventv.dto

import kotlinx.serialization.Serializable

@Serializable
data class SevenTVUserDataDto(
    val id: String,
    val connections: List<SevenTVUserConnection>,
)
