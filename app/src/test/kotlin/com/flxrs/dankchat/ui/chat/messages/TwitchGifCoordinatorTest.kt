package com.flxrs.dankchat.ui.chat.messages

import android.app.Application
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class TwitchGifCoordinatorTest {
    private val coordinator = TwitchGifCoordinator()

    @Test
    fun `trimming keeps the most recently used eighth of the cache`() {
        repeat(10) { coordinator.put("gif$it", ColorDrawable(Color.RED)) }

        coordinator.trimCache()

        // Small drawables are charged 1 MiB each, an eighth of 24 MiB holds 3 of them
        assertEquals(listOf(7, 8, 9), cachedIndices())
    }

    @Test
    fun `a drawable used again before trimming is kept`() {
        repeat(10) { coordinator.put("gif$it", ColorDrawable(Color.RED)) }
        coordinator.get("gif0")

        coordinator.trimCache()

        assertEquals(listOf(0, 8, 9), cachedIndices())
    }

    @Test
    fun `clearing removes every drawable`() {
        repeat(10) { coordinator.put("gif$it", ColorDrawable(Color.RED)) }

        coordinator.clearCache()

        assertEquals(emptyList(), cachedIndices())
    }

    private fun cachedIndices(): List<Int> = (0 until 10).filter { coordinator.get("gif$it") != null }
}
