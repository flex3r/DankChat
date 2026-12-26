package com.flxrs.dankchat.data.notification

import android.app.Application
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.chat.ChatItem
import com.flxrs.dankchat.data.repo.chat.ChatChannelProvider
import com.flxrs.dankchat.data.repo.chat.ChatNotificationRepository
import com.flxrs.dankchat.data.repo.chat.UsersRepository
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.data.twitch.emote.ChatMessageEmote
import com.flxrs.dankchat.data.twitch.emote.ChatMessageEmoteType
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.chat.ChatSettingsDataStore
import com.flxrs.dankchat.preferences.tools.TTSMessageFormat
import com.flxrs.dankchat.preferences.tools.ToolsSettings
import com.flxrs.dankchat.preferences.tools.ToolsSettingsDataStore
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowTextToSpeech
import org.robolectric.shadows.ShadowToast
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ChatTTSPlayerTest {
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)
    private val context = RuntimeEnvironment.getApplication()
    private val settings = MutableStateFlow(ToolsSettings(ttsEnabled = true))
    private val messageUpdates = MutableSharedFlow<List<ChatItem>>(extraBufferCapacity = 1)
    private val activeChannel = MutableStateFlow<UserName?>(null)

    private val chatNotificationRepository: ChatNotificationRepository = mockk()
    private val chatChannelProvider: ChatChannelProvider = mockk()
    private val toolsSettingsDataStore: ToolsSettingsDataStore = mockk()
    private val chatSettingsDataStore: ChatSettingsDataStore = mockk()
    private val usersRepository: UsersRepository = mockk()
    private val dispatchersProvider: DispatchersProvider = mockk()

    private lateinit var player: ChatTTSPlayer

    @Before
    fun setup() {
        every { chatNotificationRepository.messageUpdates } returns messageUpdates
        every { chatChannelProvider.activeChannel } returns activeChannel
        every { toolsSettingsDataStore.settings } returns settings
        every { toolsSettingsDataStore.current() } answers { settings.value }
        coEvery { toolsSettingsDataStore.update(any()) } coAnswers {
            val transform = firstArg<suspend (ToolsSettings) -> ToolsSettings>()
            settings.value = transform(settings.value)
            Result.success(settings.value)
        }
        every { dispatchersProvider.io } returns dispatcher
        every { dispatchersProvider.main } returns dispatcher

        player = ChatTTSPlayer(context, chatNotificationRepository, chatChannelProvider, toolsSettingsDataStore, chatSettingsDataStore, usersRepository, dispatchersProvider)
    }

    @Test
    fun `engine that fails to start turns TTS off with a message`() {
        val engine = startEngine()

        engine.reportInit(TextToSpeech.ERROR)

        assertFalse(settings.value.ttsEnabled)
        assertTrue(shadowOf(engine).isShutdown)
        assertEquals(expected = context.getString(R.string.tts_start_failed), actual = ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `engine without a usable voice turns TTS off with a message`() {
        val engine = startEngine()

        engine.reportInit(TextToSpeech.SUCCESS)

        assertFalse(settings.value.ttsEnabled)
        assertEquals(expected = context.getString(R.string.tts_start_failed), actual = ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `report of a replaced engine is ignored`() {
        val firstEngine = startEngine()
        settings.update { it.copy(ttsEnabled = false) }
        scheduler.advanceUntilIdle()
        settings.update { it.copy(ttsEnabled = true) }
        scheduler.advanceUntilIdle()
        val secondEngine = ShadowTextToSpeech.getLastTextToSpeechInstance()
        assertNotSame(illegal = firstEngine, actual = secondEngine)

        firstEngine.reportInit(TextToSpeech.ERROR)

        assertTrue(settings.value.ttsEnabled)
        assertFalse(shadowOf(secondEngine).isShutdown)
        assertNull(ShadowToast.getLatestToast())
    }

    @Test
    fun `voice is applied again when force English changes`() {
        ShadowTextToSpeech.addVoice(ENGLISH_VOICE)
        settings.value = ToolsSettings(ttsEnabled = true, ttsForceEnglish = true)
        val engine = startEngine()
        engine.reportInit(TextToSpeech.SUCCESS)
        assertEquals(expected = ENGLISH_VOICE, actual = shadowOf(engine).currentVoice)

        // The test engine has no default voice, so the English fallback switches the setting back on
        settings.update { it.copy(ttsForceEnglish = false) }
        scheduler.advanceUntilIdle()

        assertTrue(settings.value.ttsForceEnglish)
        assertTrue(settings.value.ttsEnabled)
    }

    @Test
    fun `ignored urls are not spoken`() {
        val engine = startSpeakingEngine(ToolsSettings(ttsEnabled = true, ttsForceEnglish = true, ttsIgnoreUrls = true, ttsMessageFormat = TTSMessageFormat.Message))

        receive("check https://www.example.com/path?page=1 out")

        assertEquals(expected = "check  out", actual = shadowOf(engine).lastSpokenText)
    }

    @Test
    fun `ignored emotes drop unicode symbols but keep text`() {
        val engine = startSpeakingEngine(ToolsSettings(ttsEnabled = true, ttsForceEnglish = true, ttsIgnoreEmotes = true, ttsMessageFormat = TTSMessageFormat.Message))

        receive("nice \u2665 \u20AC5 \u00B1 ok")

        assertEquals(expected = "nice  5  ok", actual = shadowOf(engine).lastSpokenText)
    }

    @Test
    fun `ignored emotes are only removed as whole words`() {
        val engine = startSpeakingEngine(ToolsSettings(ttsEnabled = true, ttsForceEnglish = true, ttsIgnoreEmotes = true, ttsMessageFormat = TTSMessageFormat.Message))
        val emote = ChatMessageEmote(position = 0..2, url = "", id = "1", code = "ok", scale = 1, type = ChatMessageEmoteType.GlobalSevenTVEmote(null, null))

        receive("ok look, that book is OK", emotes = listOf(emote))

        assertEquals(expected = "look, that book is OK", actual = shadowOf(engine).lastSpokenText)
    }

    private fun startEngine(): TextToSpeech {
        player.start()
        scheduler.advanceUntilIdle()
        return ShadowTextToSpeech.getLastTextToSpeechInstance()
    }

    private fun TextToSpeech.reportInit(status: Int) {
        shadowOf(this).onInitListener.onInit(status)
        scheduler.advanceUntilIdle()
    }

    private fun startSpeakingEngine(toolsSettings: ToolsSettings): TextToSpeech {
        // Muted output is skipped, the test device starts with the music stream at zero
        context.getSystemService(AudioManager::class.java).setStreamVolume(AudioManager.STREAM_MUSIC, 5, 0)
        ShadowTextToSpeech.addVoice(ENGLISH_VOICE)
        settings.value = toolsSettings
        activeChannel.value = CHANNEL
        val engine = startEngine()
        engine.reportInit(TextToSpeech.SUCCESS)
        return engine
    }

    private fun receive(
        text: String,
        emotes: List<ChatMessageEmote> = emptyList(),
    ) {
        val message = PrivMessage(channel = CHANNEL, sourceChannel = null, name = "chatter".toUserName(), displayName = "Chatter".toDisplayName(), message = text, tags = emptyMap(), emotes = emotes)
        messageUpdates.tryEmit(listOf(ChatItem(message)))
        scheduler.advanceUntilIdle()
    }

    private companion object {
        val CHANNEL = "forsen".toUserName()
        val ENGLISH_VOICE = Voice("en-us", Locale.US, Voice.QUALITY_NORMAL, Voice.LATENCY_NORMAL, false, emptySet())
    }
}
