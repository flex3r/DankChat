package com.flxrs.dankchat.data.twitch.message

import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.twitch.pubsub.dto.redemption.PointRedemptionData
import java.util.UUID
import kotlin.time.Instant

data class PointRedemptionMessage(
    override val timestamp: Long = System.currentTimeMillis(),
    override val id: String = UUID.randomUUID().toString(),
    override val highlights: Set<Highlight> = emptySet(),
    val name: UserName,
    val displayName: DisplayName,
    val title: String,
    val rewardImageUrl: String,
    val cost: Int,
    val requiresUserInput: Boolean,
    val userDisplay: UserDisplay? = null,
) : Message {
    companion object {
        fun parsePointReward(
            timestamp: Instant,
            data: PointRedemptionData,
        ): PointRedemptionMessage = PointRedemptionMessage(
            timestamp = timestamp.toEpochMilliseconds(),
            id = data.id,
            name = data.user.name,
            displayName = data.user.displayName,
            title = data.reward.effectiveTitle,
            rewardImageUrl =
                data.reward.images?.imageLarge
                    ?: data.reward.defaultImages
                        ?.imageLarge
                        .orEmpty(),
            cost = data.reward.effectiveCost,
            requiresUserInput = data.reward.requiresUserInput,
        )
    }

    val aliasOrFormattedName: String
        get() = userDisplay?.alias ?: name.formatWithDisplayName(displayName)
}
