package com.flxrs.dankchat.preferences.model

import com.flxrs.dankchat.data.UserName

data class ChannelWithRename(
    val channel: UserName,
    val rename: UserName?,
)
