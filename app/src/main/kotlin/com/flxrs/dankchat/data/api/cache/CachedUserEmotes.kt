package com.flxrs.dankchat.data.api.cache

import androidx.annotation.Keep
import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.api.helix.dto.UserEmoteDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Keep
@Serializable
data class CachedUserEmotes(
    @SerialName(value = "saved_at_millis") val savedAtMillis: Long,
    @SerialName(value = "emotes") val emotes: List<UserEmoteDto>,
    @SerialName(value = "owner_names") val ownerNames: Map<UserId, UserName>,
)
