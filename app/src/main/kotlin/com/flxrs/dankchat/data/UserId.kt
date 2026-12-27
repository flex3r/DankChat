package com.flxrs.dankchat.data

import kotlinx.serialization.Serializable

@JvmInline
@Serializable
value class UserId(
    val value: String,
) {
    override fun toString() = value
}

fun String.toUserId() = UserId(this)
