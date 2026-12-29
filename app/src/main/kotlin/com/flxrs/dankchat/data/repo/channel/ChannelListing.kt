package com.flxrs.dankchat.data.repo.channel

import androidx.compose.runtime.Immutable
import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserName

data class ChannelListing(
    val name: UserName,
    val displayName: DisplayName,
    val avatarUrl: String? = null,
    val status: ChannelLiveStatus = ChannelLiveStatus.Offline,
)

@Immutable
sealed interface ChannelLiveStatus {
    data object Offline : ChannelLiveStatus

    /** Channel searches do not include a [viewerCount]. */
    data class Live(
        val category: String?,
        val viewerCount: Int?,
    ) : ChannelLiveStatus
}
