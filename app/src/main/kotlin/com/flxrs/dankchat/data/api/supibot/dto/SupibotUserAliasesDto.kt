package com.flxrs.dankchat.data.api.supibot.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupibotUserAliasesDto(
    @SerialName(value = "data") val data: List<SupibotUserAliasDto>,
)
