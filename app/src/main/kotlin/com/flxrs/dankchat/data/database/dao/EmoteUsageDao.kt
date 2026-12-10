package com.flxrs.dankchat.data.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.flxrs.dankchat.data.database.entity.EmoteUsageEntity
import com.flxrs.dankchat.data.twitch.emote.EmoteProvider
import kotlinx.coroutines.flow.Flow

@Dao
interface EmoteUsageDao {
    @Query("SELECT * FROM emote_usage ORDER BY last_used DESC LIMIT $RECENT_EMOTE_USAGE_LIMIT")
    fun getRecentUsages(): Flow<List<EmoteUsageEntity>>

    @Upsert
    suspend fun addUsage(usage: EmoteUsageEntity)

    @Query("DELETE FROM emote_usage WHERE emote_id = :emoteId AND provider = :provider")
    suspend fun deleteUsage(
        emoteId: String,
        provider: EmoteProvider,
    )

    // The usage that was stored without a provider would show the emote a second time
    @Transaction
    suspend fun addUsageWithProvider(usage: EmoteUsageEntity) {
        deleteUsage(usage.emoteId, EmoteProvider.Unknown)
        addUsage(usage)
    }

    @Query("DELETE FROM emote_usage")
    suspend fun clearUsages()

    @Query("DELETE FROM emote_usage WHERE rowid NOT IN (SELECT rowid FROM emote_usage ORDER BY last_used DESC LIMIT $RECENT_EMOTE_USAGE_LIMIT)")
    suspend fun deleteOldUsages()

    companion object {
        private const val RECENT_EMOTE_USAGE_LIMIT = 60
    }
}
