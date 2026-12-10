package com.flxrs.dankchat.data.api.cache

import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.api.helix.dto.UserEmoteDto
import kotlinx.serialization.KSerializer
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

@Single
class UserEmoteCache(
    private val cache: EmoteDiskCache,
) {
    private val serializer: KSerializer<CachedUserEmotes> = CachedUserEmotes.serializer()

    // Twitch allows its API data to be cached for 24 hours, older entries are deleted instead of returned
    suspend fun read(userId: UserId): CachedUserEmotes? {
        val key = cacheKey(userId)
        val cached = cache.read(key, serializer) ?: return null
        val age = (System.currentTimeMillis() - cached.savedAtMillis).milliseconds
        return when {
            age.isNegative() || age > MAX_AGE -> {
                cache.delete(key)
                null
            }

            else -> {
                cached
            }
        }
    }

    suspend fun write(
        userId: UserId,
        emotes: List<UserEmoteDto>,
        ownerNames: Map<UserId, UserName>,
    ) {
        val entry = CachedUserEmotes(savedAtMillis = System.currentTimeMillis(), emotes = emotes, ownerNames = ownerNames)
        cache.write(cacheKey(userId), entry, serializer)
    }

    suspend fun clear() {
        cache.deleteAll(KEY_PREFIX)
    }

    private fun cacheKey(userId: UserId): String = "$KEY_PREFIX${userId.value}"

    companion object {
        private const val KEY_PREFIX = "twitch_user_emotes_"
        private val MAX_AGE = 24.hours
    }
}
