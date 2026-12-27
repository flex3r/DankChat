package com.flxrs.dankchat.data.api.ffz.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FFZGlobalDto(
    @SerialName(value = "default_sets") val defaultSets: List<String>,
    @SerialName(value = "sets") val sets: Map<String, FFZEmoteSetDto>,
)
