package com.flxrs.dankchat.data.api.supibot.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupibotCommandDto(
    @SerialName(value = "name") val name: String,
    @SerialName(value = "aliases") val aliases: List<String>,
)
