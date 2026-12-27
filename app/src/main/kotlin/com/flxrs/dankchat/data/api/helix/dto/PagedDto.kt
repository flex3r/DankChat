package com.flxrs.dankchat.data.api.helix.dto

import kotlinx.serialization.Serializable

@Serializable
data class PagedDto<T>(
    val data: List<T>,
    val pagination: PaginationDto,
)
