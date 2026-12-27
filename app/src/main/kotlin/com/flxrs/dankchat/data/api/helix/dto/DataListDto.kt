package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.Serializable

@Serializable
class DataListDto<T>(
    val data: List<T>,
)
