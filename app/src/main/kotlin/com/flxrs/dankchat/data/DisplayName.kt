package com.flxrs.dankchat.data

import kotlinx.serialization.Serializable

@JvmInline
@Serializable
value class DisplayName(
    val value: String,
) {
    override fun toString() = value
}

fun DisplayName.toUserName() = UserName(value)

fun String.toDisplayName() = DisplayName(this)
