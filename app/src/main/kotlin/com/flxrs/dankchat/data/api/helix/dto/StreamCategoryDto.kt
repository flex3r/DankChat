package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.Serializable

@Serializable
data class StreamCategoryDto(
    val id: String,
    val name: String,
)
