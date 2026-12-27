package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.Serializable

@Serializable
data class AnnouncementRequestDto(
    val message: String,
    val color: AnnouncementColor = AnnouncementColor.Primary,
)
