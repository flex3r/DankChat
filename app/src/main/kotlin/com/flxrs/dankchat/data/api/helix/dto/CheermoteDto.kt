package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CheermoteSetDto(
    val prefix: String,
    val tiers: List<CheermoteTierDto>,
    val type: String,
    val order: Int,
)

@Serializable
data class CheermoteTierDto(
    @SerialName("min_bits") val minBits: Int,
    val id: String,
    val color: String,
    val images: CheermoteTierImagesDto,
)

@Serializable
data class CheermoteTierImagesDto(
    val dark: CheermoteThemeImagesDto,
    val light: CheermoteThemeImagesDto,
)

@Serializable
data class CheermoteThemeImagesDto(
    val animated: Map<String, String>,
    val static: Map<String, String>,
)
