package com.flxrs.dankchat.data.notification

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.widget.Toast
import androidx.core.content.getSystemService
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.chat.ChatChannelProvider
import com.flxrs.dankchat.data.repo.chat.ChatNotificationRepository
import com.flxrs.dankchat.data.repo.chat.UsersRepository
import com.flxrs.dankchat.data.twitch.emote.ChatMessageEmote
import com.flxrs.dankchat.data.twitch.emote.ChatMessageEmoteType
import com.flxrs.dankchat.data.twitch.message.Message
import com.flxrs.dankchat.data.twitch.message.NoticeMessage
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import com.flxrs.dankchat.data.twitch.message.UserNoticeMessage
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.chat.ChatSettingsDataStore
import com.flxrs.dankchat.preferences.tools.TTSMessageFormat
import com.flxrs.dankchat.preferences.tools.TTSPlayMode
import com.flxrs.dankchat.preferences.tools.ToolsSettings
import com.flxrs.dankchat.preferences.tools.ToolsSettingsDataStore
import com.flxrs.dankchat.ui.chat.findUsernameMentions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

@Single
class ChatTTSPlayer(
    private val context: Context,
    private val chatNotificationRepository: ChatNotificationRepository,
    private val chatChannelProvider: ChatChannelProvider,
    private val toolsSettingsDataStore: ToolsSettingsDataStore,
    private val chatSettingsDataStore: ChatSettingsDataStore,
    private val usersRepository: UsersRepository,
    private val dispatchersProvider: DispatchersProvider,
) {
    // Single parallelism serializes the settings and message collectors around the shared engine state
    private val scope = CoroutineScope(dispatchersProvider.io.limitedParallelism(1) + SupervisorJob())

    private var tts: TextToSpeech? = null
    private var audioManager: AudioManager? = null
    private var previousTTSUser: UserName? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var utteranceId = 0
    private var engineGeneration = 0
    private var appliedForceEnglish: Boolean? = null
    private var collectJob: Job? = null
    private val pendingUtterances = AtomicInteger(0)

    private val audioAttributes: AudioAttributes = AudioAttributes
        .Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    fun start() {
        // Every Activity onCreate calls this, keep a single collector across recreations
        if (collectJob?.isActive == true) {
            return
        }

        collectJob = scope.launch {
            launch {
                toolsSettingsDataStore.settings.collect(::ensureTTSState)
            }
            // Message updates are events, so read settings at processing time instead of combining and conflating them
            chatNotificationRepository.messageUpdates.collect { items ->
                val settings = toolsSettingsDataStore.current()
                val activeChannel = chatChannelProvider.activeChannel.value
                ensureTTSState(settings)
                items.forEach { (message) ->
                    processMessage(message, settings, activeChannel)
                }
            }
        }
    }

    private fun ensureTTSState(settings: ToolsSettings) {
        val voiceSetting = appliedForceEnglish
        when {
            settings.ttsEnabled && tts == null -> {
                audioManager = context.getSystemService()
                val generation = ++engineGeneration
                // The engine reports on the main thread, the engine state belongs to this scope
                tts = TextToSpeech(context) { status ->
                    scope.launch { onEngineInitialized(generation, status) }
                }
            }

            !settings.ttsEnabled && tts != null -> {
                shutdownTTS()
            }

            settings.ttsEnabled && voiceSetting != null && voiceSetting != settings.ttsForceEnglish -> {
                applyVoice(settings.ttsForceEnglish)
            }
        }
    }

    private fun onEngineInitialized(
        generation: Int,
        status: Int,
    ) {
        // An engine that was shut down in the meantime can still report
        if (generation != engineGeneration) {
            return
        }

        when (status) {
            TextToSpeech.SUCCESS -> {
                applyVoice(toolsSettingsDataStore.current().ttsForceEnglish)
                tts?.setAudioAttributes(audioAttributes)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) = onUtteranceFinished()

                    @Suppress("OVERRIDE_DEPRECATION")
                    override fun onError(utteranceId: String?) = onUtteranceFinished()

                    override fun onError(
                        utteranceId: String?,
                        errorCode: Int,
                    ) = onUtteranceFinished()

                    override fun onStop(
                        utteranceId: String?,
                        interrupted: Boolean,
                    ) = onUtteranceFinished()
                })
            }

            else -> {
                disableAfterFailure()
            }
        }
    }

    private fun disableAfterFailure() {
        shutdownTTS()
        scope.launch {
            toolsSettingsDataStore.update { it.copy(ttsEnabled = false) }
            withContext(dispatchersProvider.main) {
                Toast.makeText(context, R.string.tts_start_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun applyVoice(forceEnglish: Boolean) {
        val voice = when {
            forceEnglish -> findEnglishVoice()
            else -> tts?.defaultVoice
        }

        if (voice != null && tts?.setVoice(voice) != TextToSpeech.ERROR) {
            appliedForceEnglish = forceEnglish
            return
        }

        // The engine may not support the system language, fall back to English
        val fallbackVoice = when {
            forceEnglish -> null
            else -> findEnglishVoice()
        }
        if (fallbackVoice != null && tts?.setVoice(fallbackVoice) != TextToSpeech.ERROR) {
            appliedForceEnglish = forceEnglish
            scope.launch {
                toolsSettingsDataStore.update { it.copy(ttsForceEnglish = true) }
            }
            return
        }

        disableAfterFailure()
    }

    private fun findEnglishVoice(): Voice? = tts?.voices?.find { it.locale == Locale.US && !it.isNetworkConnectionRequired }

    private fun shutdownTTS() {
        pendingUtterances.set(0)
        abandonAudioFocus()
        tts?.shutdown()
        tts = null
        engineGeneration++
        appliedForceEnglish = null
        previousTTSUser = null
        audioManager = null
    }

    // isSpeaking can lag behind the engine, so track pending utterances instead of querying it
    private fun onUtteranceFinished() {
        if (pendingUtterances.updateAndGet { (it - 1).coerceAtLeast(0) } == 0) {
            abandonAudioFocus()
        }
    }

    private fun processMessage(
        message: Message,
        settings: ToolsSettings,
        activeChannel: UserName?,
    ) {
        val channel = when (message) {
            is PrivMessage -> message.channel
            is UserNoticeMessage -> message.channel
            is NoticeMessage -> message.channel
            else -> return
        }

        if (!settings.ttsEnabled || tts == null || channel != activeChannel) {
            return
        }

        if ((audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0) <= 0) {
            return
        }

        if (message is PrivMessage && settings.ttsUserNameIgnores.any { it.matches(message.name) || it.matches(message.displayName) }) {
            return
        }

        if (message is PrivMessage && settings.ttsIgnoreCommands && message.message.firstOrNull() in TTS_COMMAND_PREFIXES) {
            return
        }

        playTTSMessage(message, settings)
    }

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        if (audioFocusRequest != null) return

        val request = AudioFocusRequest
            .Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(audioAttributes)
            .build()

        if (manager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            audioFocusRequest = request
        }
    }

    private fun abandonAudioFocus() {
        val request = audioFocusRequest ?: return
        audioManager?.abandonAudioFocusRequest(request)
        audioFocusRequest = null
    }

    private fun playTTSMessage(
        message: Message,
        settings: ToolsSettings,
    ) {
        val text = when (message) {
            is UserNoticeMessage -> {
                message.message
            }

            is NoticeMessage -> {
                message.message
            }

            is PrivMessage -> {
                val filtered = message.message
                    .withSpokenCheermotes(message.emotes)
                    .let { text ->
                        when {
                            settings.ttsIgnoreEmotes -> text.withoutEmotes(message.emotes)
                            else -> text
                        }
                    }.let { text ->
                        when {
                            settings.ttsIgnoreEmotes -> text.replace(UNICODE_SYMBOL_REGEX, replacement = "")
                            else -> text
                        }
                    }.let { text ->
                        when {
                            settings.ttsIgnoreUrls -> text.replace(URL_REGEX, replacement = "")
                            else -> text
                        }
                    }.let { text ->
                        when {
                            settings.ttsIgnoreUserNameNumbers -> text.withSpokenUsernameMentions { message.isMentionedChatter(it) }
                            else -> text
                        }
                    }

                if (filtered.isBlank()) return

                val spokenName = when {
                    settings.ttsIgnoreUserNameNumbers -> message.name.value.withoutNumbers()
                    else -> message.name.value
                }
                when {
                    settings.ttsMessageFormat == TTSMessageFormat.Message || message.name == previousTTSUser -> filtered
                    tts?.voice?.locale?.language == Locale.ENGLISH.language -> "$spokenName said $filtered"
                    else -> "$spokenName. $filtered"
                }.also { previousTTSUser = message.name }
            }

            else -> {
                return
            }
        }

        val queueMode = when (settings.ttsPlayMode) {
            TTSPlayMode.Queue -> TextToSpeech.QUEUE_ADD
            TTSPlayMode.Newest -> TextToSpeech.QUEUE_FLUSH
        }

        if (settings.ttsAudioDucking) {
            requestAudioFocus()
        }

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, settings.ttsVolume)
        }
        pendingUtterances.incrementAndGet()
        val result = tts?.speak(text, queueMode, params, "tts_${utteranceId++}")
        if (result != TextToSpeech.SUCCESS) {
            onUtteranceFinished()
        }
    }

    private fun String.withoutEmotes(emotes: List<ChatMessageEmote>): String {
        val codes = emotes
            .filterNot { it.type == ChatMessageEmoteType.Cheermote }
            .map { it.code }
            .toSet()
        return split(' ').filterNot { it in codes }.joinToString(separator = " ")
    }

    // Cheermotes are spoken as their bit amount, also when emotes are ignored
    private fun String.withSpokenCheermotes(emotes: List<ChatMessageEmote>): String {
        val amounts = emotes
            .mapNotNull { emote -> emote.cheerAmount?.let { emote.code.lowercase() to it } }
            .toMap()
        return when {
            amounts.isEmpty() -> this
            else -> split(' ').joinToString(separator = " ") { word -> amounts[word.lowercase()]?.let(::spokenBits) ?: word }
        }
    }

    private fun spokenBits(amount: Int): String = when (amount) {
        1 -> "1 bit"
        else -> "$amount bits"
    }

    // Unprefixed names count as mentions only where chat styles them as mentions
    private fun PrivMessage.isMentionedChatter(userName: UserName): Boolean {
        val chatSettings = chatSettingsDataStore.current()
        val matchUnprefixedNames = chatSettings.boldUsernameMentions || chatSettings.colorUsernameMentions
        return matchUnprefixedNames && usersRepository.findDisplayName(channel, userName) != null
    }

    companion object {
        private val TTS_COMMAND_PREFIXES = setOf('!', '$', '%', '+', '-', '~')
        private val UNICODE_SYMBOL_REGEX = """\p{So}|\p{Sc}|\p{Sm}|\p{Cn}""".toRegex()
        private val URL_REGEX = """[(http(s)?):\/\/(www\.)?a-zA-Z0-9@:%._\+~#=]{2,256}\.[a-z]{2,6}\b([-a-zA-Z0-9@:%_\+.~#?&//=]*)""".toRegex(RegexOption.IGNORE_CASE)
    }
}

private val DIGITS_REGEX = "\\d+".toRegex()

// Falls back to the full name for names that consist only of numbers and underscores
private fun String.withoutNumbers(): String = replace(DIGITS_REGEX, replacement = "")
    .trim('_')
    .ifEmpty { this }

// Mentions are read like sender names, e.g. "@user123" as "user"
internal fun String.withSpokenUsernameMentions(isChatter: (UserName) -> Boolean): String {
    val mentions = findUsernameMentions(this, isChatter)
    if (mentions.isEmpty()) {
        return this
    }

    val text = this
    return buildString {
        var index = 0
        mentions.forEach { mention ->
            append(text, index, mention.start)
            append(mention.userName.value.withoutNumbers())
            index = mention.end
        }
        append(text, index, text.length)
    }
}
