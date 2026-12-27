package com.flxrs.dankchat.data.api.supibot.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupibotCommandsDto(
    @SerialName(value = "data") val data: List<SupibotCommandDto>,
)
