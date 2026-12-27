package com.flxrs.dankchat.data.api.seventv.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SevenTVEmoteFileDto(
    val name: String,
    val format: String,
    @SerialName("static_name") val staticName: String? = null,
)
