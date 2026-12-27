package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.Serializable

@Serializable
data class BanRequestDto(
    val data: BanRequestDataDto,
)
