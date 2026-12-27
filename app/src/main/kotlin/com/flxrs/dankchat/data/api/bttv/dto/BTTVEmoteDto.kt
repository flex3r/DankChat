package com.flxrs.dankchat.data.api.bttv.dto

import kotlinx.serialization.Serializable

@Serializable
data class BTTVEmoteDto(
    val id: String,
    val code: String,
    val user: BTTVEmoteUserDto?,
)
