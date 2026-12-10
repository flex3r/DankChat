package com.flxrs.dankchat.data.api.cache

import android.content.Context
import com.flxrs.dankchat.data.api.helix.dto.UserEmoteDto
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.di.DispatchersProvider
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
internal class UserEmoteCacheTest {
    @TempDir
    lateinit var filesDir: File

    private val testDispatcher = UnconfinedTestDispatcher()
    private val dispatchersProvider =
        object : DispatchersProvider {
            override val default: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val main: CoroutineDispatcher = testDispatcher
            override val immediate: CoroutineDispatcher = testDispatcher
        }
    private val userId = "1".toUserId()
    private val emotes = listOf(UserEmoteDto(id = "2", name = "forsenE", emoteType = "subscriptions", emoteSetId = "5", ownerId = "22"))
    private val ownerNames = mapOf("22".toUserId() to "forsen".toUserName())
    private val cacheDir get() = File(filesDir, "emote_cache")

    private lateinit var diskCache: EmoteDiskCache
    private lateinit var userEmoteCache: UserEmoteCache

    @BeforeEach
    fun setUp() {
        val context = mockk<Context>()
        every { context.filesDir } returns filesDir
        diskCache = EmoteDiskCache(context, dispatchersProvider)
        userEmoteCache = UserEmoteCache(diskCache)
    }

    @Test
    fun `written emotes are read back with their owner names`() = runTest(testDispatcher) {
        userEmoteCache.write(userId, emotes, ownerNames)

        val cached = userEmoteCache.read(userId)

        assertEquals(expected = emotes, actual = cached?.emotes)
        assertEquals(expected = ownerNames, actual = cached?.ownerNames)
    }

    @Test
    fun `emotes of another user are not returned`() = runTest(testDispatcher) {
        userEmoteCache.write(userId, emotes, ownerNames)

        assertNull(userEmoteCache.read("2".toUserId()))
    }

    @Test
    fun `entry that is almost 24 hours old is still returned`() = runTest(testDispatcher) {
        writeEntrySavedAt(System.currentTimeMillis() - 23.hours.inWholeMilliseconds)

        assertEquals(expected = emotes, actual = userEmoteCache.read(userId)?.emotes)
    }

    @Test
    fun `entry older than 24 hours is deleted and not returned`() = runTest(testDispatcher) {
        writeEntrySavedAt(System.currentTimeMillis() - 25.hours.inWholeMilliseconds)

        assertNull(userEmoteCache.read(userId))
        assertEquals(expected = emptyList(), actual = cacheDir.list().orEmpty().toList())
    }

    @Test
    fun `entry saved in the future is deleted and not returned`() = runTest(testDispatcher) {
        writeEntrySavedAt(System.currentTimeMillis() + 1.hours.inWholeMilliseconds)

        assertNull(userEmoteCache.read(userId))
        assertEquals(expected = emptyList(), actual = cacheDir.list().orEmpty().toList())
    }

    @Test
    fun `clear deletes the emotes of every user and keeps other entries`() = runTest(testDispatcher) {
        userEmoteCache.write(userId, emotes, ownerNames)
        userEmoteCache.write("2".toUserId(), emotes, ownerNames)
        diskCache.write("bttv_global", listOf("forsenE"), ListSerializer(String.serializer()))

        userEmoteCache.clear()

        assertEquals(expected = listOf("bttv_global.json"), actual = cacheDir.list().orEmpty().toList())
    }

    private suspend fun writeEntrySavedAt(savedAtMillis: Long) {
        val entry = CachedUserEmotes(savedAtMillis = savedAtMillis, emotes = emotes, ownerNames = ownerNames)
        diskCache.write("twitch_user_emotes_${userId.value}", entry, CachedUserEmotes.serializer())
    }
}
