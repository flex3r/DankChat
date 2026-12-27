package com.flxrs.dankchat.data.api.dankchat.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DankChatBadgeDto(
    @SerialName(value = "id") val id: String,
    @SerialName(value = "title") val title: String,
    @SerialName(value = "url") val url: String,
)
