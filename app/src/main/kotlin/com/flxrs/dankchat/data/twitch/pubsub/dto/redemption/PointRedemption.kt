package com.flxrs.dankchat.data.twitch.pubsub.dto.redemption

import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class PointRedemption(
    val redemption: PointRedemptionData,
    val timestamp: Instant,
)
