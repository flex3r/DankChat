package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserEmoteDto(
    @SerialName(value = "id") val id: String,
    @SerialName(value = "name") val name: String,
    @SerialName(value = "emote_type") val emoteType: String,
    @SerialName(value = "emote_set_id") val emoteSetId: String,
    @SerialName(value = "owner_id") val ownerId: String,
)
