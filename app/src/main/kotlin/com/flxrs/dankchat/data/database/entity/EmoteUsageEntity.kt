package com.flxrs.dankchat.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import com.flxrs.dankchat.data.twitch.emote.EmoteProvider
import com.flxrs.dankchat.data.twitch.emote.GenericEmote
import com.flxrs.dankchat.data.twitch.emote.provider
import java.time.Instant

@Entity(tableName = "emote_usage", primaryKeys = ["emote_id", "provider"])
data class EmoteUsageEntity(
    @ColumnInfo(name = "emote_id")
    val emoteId: String,
    @ColumnInfo(name = "provider", defaultValue = "Unknown")
    val provider: EmoteProvider,
    @ColumnInfo(name = "last_used")
    val lastUsed: Instant,
) {
    // A usage without a provider belongs to any emote with its id
    fun matches(emote: GenericEmote): Boolean = emoteId == emote.id && (provider == EmoteProvider.Unknown || provider == emote.emoteType.provider)
}
