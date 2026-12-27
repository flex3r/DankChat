package com.flxrs.dankchat.data.twitch.pubsub.dto.redemption

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PointRedemptionImages(
    @SerialName("url_1x") val imageSmall: String,
    @SerialName("url_2x") val imageMedium: String,
    @SerialName("url_4x") val imageLarge: String,
)
