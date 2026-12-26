package com.flxrs.dankchat.data.repo.crash

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.flxrs.dankchat.preferences.developer.DeveloperSettings
import com.flxrs.dankchat.preferences.developer.DeveloperSettingsDataStore
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CrashHandlerTest {
    private val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    private val crash = IllegalStateException("crash")

    private lateinit var handler: CrashHandler

    @Before
    fun setup() {
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> }
        val developerSettingsDataStore: DeveloperSettingsDataStore = mockk {
            every { current() } returns DeveloperSettings(debugMode = true)
        }
        handler = CrashHandler(ApplicationProvider.getApplicationContext(), developerSettingsDataStore)
    }

    @After
    fun tearDown() {
        Thread.setDefaultUncaughtExceptionHandler(previousHandler)
    }

    @Test
    fun `repeated crash stays unshown until it was shown`() = runBlocking {
        handler.uncaughtException(Thread.currentThread(), crash)
        handler.uncaughtException(Thread.currentThread(), crash)
        assertTrue(
            handler.dataStore.data
                .first()
                .hasUnshownCrash,
        )

        handler.dataStore.updateData { it.copy(hasUnshownCrash = false) }
        handler.uncaughtException(Thread.currentThread(), crash)
        assertFalse(
            handler.dataStore.data
                .first()
                .hasUnshownCrash,
        )
    }
}
