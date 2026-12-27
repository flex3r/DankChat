package com.flxrs.dankchat.data.twitch.pubsub

import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName

sealed class PubSubTopic(
    val topic: String,
) {
    abstract val channelName: UserName

    data class PointRedemptions(
        val channelId: UserId,
        override val channelName: UserName,
    ) : PubSubTopic(topic = "community-points-channel-v1.$channelId")

    data class PinnedChatUpdates(
        val channelId: UserId,
        override val channelName: UserName,
    ) : PubSubTopic(topic = "pinned-chat-updates-v1.$channelId")
}
