package com.flxrs.dankchat.data.api.supibot.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupibotChannelsDto(
    @SerialName(value = "data") val data: List<SupibotChannelDto>,
)
