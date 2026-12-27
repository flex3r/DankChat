package com.flxrs.dankchat.data.api.bttv.dto

import com.flxrs.dankchat.data.DisplayName
import kotlinx.serialization.Serializable

@Serializable
data class BTTVEmoteUserDto(
    val displayName: DisplayName?,
)
