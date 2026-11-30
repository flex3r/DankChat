package com.flxrs.dankchat.data.repo.stream

import com.flxrs.dankchat.data.UserName

data class StreamData(
    val channel: UserName,
    val formattedData: String,
    val formattedDataShort: String,
    val compactData: CompactStreamData,
    val viewerCount: Int = 0,
    val startedAt: String = "",
    val category: String? = null,
    val title: String? = null,
)

data class CompactStreamData(
    val viewerCount: Int,
    val category: String?,
    val uptime: String,
)
