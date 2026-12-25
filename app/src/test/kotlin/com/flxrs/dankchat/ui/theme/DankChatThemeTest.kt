package com.flxrs.dankchat.ui.theme

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.flxrs.dankchat.preferences.appearance.AppearanceSettings
import com.flxrs.dankchat.preferences.appearance.AppearanceSettingsDataStore
import com.flxrs.dankchat.preferences.appearance.ThemePreference
import com.flxrs.dankchat.ui.chat.messages.common.rememberBackgroundColor
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DankChatThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun tearDown() = stopKoin()

    @Test
    @Config(qualifiers = "notnight")
    fun `dark app theme uses dark message colors in a light system`() = assertDark(ThemePreference.Dark, expected = true)

    @Test
    @Config(qualifiers = "night")
    fun `light app theme uses light message colors in a dark system`() = assertDark(ThemePreference.Light, expected = false)

    @Test
    @Config(qualifiers = "night")
    fun `system theme follows the system`() = assertDark(ThemePreference.System, expected = true)

    private fun assertDark(
        theme: ThemePreference,
        expected: Boolean,
    ) {
        val settings = AppearanceSettings(theme = theme)
        val dataStore: AppearanceSettingsDataStore =
            mockk {
                every { current() } returns settings
                every { themeSettings } returns MutableStateFlow(settings.themeSettings)
            }
        startKoin { modules(module { single { dataStore } }) }

        var background = Color.Unspecified
        var message = Color.Unspecified
        composeRule.setContent {
            DankChatTheme {
                background = MaterialTheme.colorScheme.background
                message = rememberBackgroundColor(lightColor = Color.White, darkColor = Color.Black)
            }
        }
        composeRule.waitForIdle()

        assertEquals(expected, background.luminance() < 0.5f)
        assertEquals(expected, message == Color.Black)
    }
}
