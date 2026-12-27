package com.flxrs.dankchat.data.api.dankchat.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DankChatAccountDto(
    @SerialName(value = "badges") val badges: List<DankChatBadgeDto>,
    @SerialName(value = "choice") val choice: DankChatBadgeChoiceDto,
    @SerialName(value = "shownBadgeId") val shownBadgeId: String?,
)

@Serializable
sealed interface DankChatBadgeChoiceDto {
    @Serializable
    @SerialName(value = "automatic")
    data object Automatic : DankChatBadgeChoiceDto

    @Serializable
    @SerialName(value = "hidden")
    data object Hidden : DankChatBadgeChoiceDto

    @Serializable
    @SerialName(value = "badge")
    data class Badge(
        @SerialName(value = "id") val id: String,
    ) : DankChatBadgeChoiceDto
}

@Serializable
data class DankChatLoginCodeDto(
    @SerialName(value = "url") val url: String,
)
