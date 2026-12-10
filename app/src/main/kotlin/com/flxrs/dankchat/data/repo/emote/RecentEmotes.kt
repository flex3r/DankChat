package com.flxrs.dankchat.data.repo.emote

import com.flxrs.dankchat.data.database.entity.EmoteUsageEntity
import com.flxrs.dankchat.data.twitch.emote.EmoteProvider
import com.flxrs.dankchat.data.twitch.emote.GenericEmote
import com.flxrs.dankchat.data.twitch.emote.provider

// Lookup of the recently used emotes by id, checked for every emote while suggestions are scored
class RecentEmotes(
    usages: List<EmoteUsageEntity>,
) {
    private val providersById: Map<String, Set<EmoteProvider>> =
        usages
            .groupBy(EmoteUsageEntity::emoteId)
            .mapValues { (_, usagesOfId) -> usagesOfId.map(EmoteUsageEntity::provider).toSet() }

    // A usage without a provider belongs to any emote with its id
    operator fun contains(emote: GenericEmote): Boolean {
        val providers = providersById[emote.id] ?: return false
        return EmoteProvider.Unknown in providers || emote.emoteType.provider in providers
    }

    companion object {
        val EMPTY = RecentEmotes(emptyList())
    }
}
