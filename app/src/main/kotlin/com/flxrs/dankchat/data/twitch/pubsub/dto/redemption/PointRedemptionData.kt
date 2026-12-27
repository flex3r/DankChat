package com.flxrs.dankchat.data.twitch.pubsub.dto.redemption

import kotlinx.serialization.Serializable

@Serializable
data class PointRedemptionData(
    val id: String,
    val user: PointRedemptionUser,
    val reward: PointRedemptionReward,
)
