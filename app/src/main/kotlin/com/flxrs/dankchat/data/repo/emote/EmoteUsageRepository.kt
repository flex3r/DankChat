package com.flxrs.dankchat.data.repo.emote

import com.flxrs.dankchat.data.database.dao.EmoteUsageDao
import com.flxrs.dankchat.data.database.entity.EmoteUsageEntity
import com.flxrs.dankchat.data.twitch.emote.GenericEmote
import com.flxrs.dankchat.data.twitch.emote.provider
import com.flxrs.dankchat.di.DispatchersProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import java.time.Instant

@Single
class EmoteUsageRepository(
    private val emoteUsageDao: EmoteUsageDao,
    dispatchersProvider: DispatchersProvider,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchersProvider.default)

    val recentEmotes: StateFlow<RecentEmotes> =
        emoteUsageDao
            .getRecentUsages()
            .map { usages -> RecentEmotes(usages) }
            .stateIn(scope, SharingStarted.Eagerly, RecentEmotes.EMPTY)

    init {
        scope.launch {
            runCatching {
                emoteUsageDao.deleteOldUsages()
            }
        }
    }

    suspend fun addEmoteUsage(emote: GenericEmote) {
        val entity =
            EmoteUsageEntity(
                emoteId = emote.id,
                provider = emote.emoteType.provider,
                lastUsed = Instant.now(),
            )
        emoteUsageDao.addUsageWithProvider(entity)
    }

    suspend fun clearUsages() = emoteUsageDao.clearUsages()

    fun getRecentUsages() = emoteUsageDao.getRecentUsages()
}
