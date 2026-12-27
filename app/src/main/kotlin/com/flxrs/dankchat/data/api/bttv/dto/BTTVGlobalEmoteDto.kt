package com.flxrs.dankchat.data.api.bttv.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BTTVGlobalEmoteDto(
    @SerialName(value = "id") val id: String,
    @SerialName(value = "code") val code: String,
)
