package com.flxrs.dankchat.data.api.ffz.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FFZRoomDto(
    @SerialName(value = "mod_urls") val modBadgeUrls: Map<String, String?>?,
    @SerialName(value = "vip_badge") val vipBadgeUrls: Map<String, String?>?,
)
