package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.Serializable

@Serializable
data class HelixErrorDto(
    val status: Int,
    val message: String,
)
