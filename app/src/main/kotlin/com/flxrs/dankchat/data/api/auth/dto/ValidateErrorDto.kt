package com.flxrs.dankchat.data.api.auth.dto

import kotlinx.serialization.Serializable

@Serializable
data class ValidateErrorDto(
    val status: Int,
    val message: String,
)
