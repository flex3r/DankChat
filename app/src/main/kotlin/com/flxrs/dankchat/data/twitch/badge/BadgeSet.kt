package com.flxrs.dankchat.data.twitch.badge

import com.flxrs.dankchat.data.api.helix.dto.BadgeSetDto

data class BadgeSet(
    val versions: Map<String, BadgeVersion>,
)

data class BadgeVersion(
    val title: String,
    val imageUrlHigh: String,
)

fun List<BadgeSetDto>.toBadgeSets(): Map<String, BadgeSet> = associate { (id, versions) ->
    id to
        BadgeSet(
            versions =
                versions.associate { badge ->
                    badge.id to
                        BadgeVersion(
                            title = badge.title,
                            imageUrlHigh = badge.imageUrlHigh,
                        )
                },
        )
}
