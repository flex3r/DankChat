package com.flxrs.dankchat.data.repo.chat

import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.api.helix.HelixApiClient
import com.flxrs.dankchat.data.api.helix.HelixApiException
import com.flxrs.dankchat.data.api.helix.HelixError
import com.flxrs.dankchat.data.api.helix.dto.DropReasonDto
import com.flxrs.dankchat.data.api.helix.dto.SendChatMessageRequestDto
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.repo.channel.ChannelRepository
import com.flxrs.dankchat.data.twitch.message.SystemMessageType
import com.flxrs.dankchat.preferences.developer.ChatSendProtocol
import com.flxrs.dankchat.preferences.developer.DeveloperSettingsDataStore
import com.flxrs.dankchat.utils.extensions.INVISIBLE_CHAR
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single
import java.util.concurrent.ConcurrentHashMap

private val logger = KotlinLogging.logger("ChatMessageSender")
private val LINE_BREAK_REGEX = "[\\r\\n]+".toRegex()
private const val AUTOMOD_HELD_CODE = "automod_held"

@Single
class ChatMessageSender(
    private val chatConnector: ChatConnector,
    private val helixApiClient: HelixApiClient,
    private val channelRepository: ChannelRepository,
    private val authDataStore: AuthDataStore,
    private val chatMessageRepository: ChatMessageRepository,
    private val chatEventProcessor: ChatEventProcessor,
    private val developerSettingsDataStore: DeveloperSettingsDataStore,
    private val sendWaitRepository: SendWaitRepository,
) {
    private val helixSendLocks = ConcurrentHashMap<UserName, Mutex>()

    suspend fun send(
        channel: UserName,
        message: String,
        replyId: String? = null,
        forceIrc: Boolean = false,
        isRepeated: Boolean = false,
    ) {
        // A line break ends an IRC command, so pasted multi-line text would otherwise run as raw commands
        val singleLine = message.replace(LINE_BREAK_REGEX, " ")
        if (singleLine.isBlank()) {
            return
        }

        val protocol = developerSettingsDataStore.current().chatSendProtocol
        when {
            forceIrc || protocol == ChatSendProtocol.IRC -> sendViaIrc(channel, singleLine, replyId)
            else -> sendViaHelix(channel, singleLine, replyId, isRepeated)
        }
    }

    private suspend fun sendViaIrc(
        channel: UserName,
        message: String,
        replyId: String?,
    ) {
        val trimmedMessage = message.trimEnd()
        val replyIdOrBlank = replyId?.let { "@reply-parent-msg-id=$it " }.orEmpty()
        val messageWithSuffix = bypassDuplicateIfNeeded(channel, trimmedMessage)

        chatEventProcessor.setLastMessage(channel, sent = messageWithSuffix, typed = trimmedMessage)
        val sent = chatConnector.sendRaw("${replyIdOrBlank}PRIVMSG #$channel :$messageWithSuffix")
        if (!sent) {
            postError(channel, SystemMessageType.SendNotDelivered)
            return
        }
        chatMessageRepository.incrementSentMessageCount(ChatSendProtocol.IRC)
    }

    private suspend fun sendViaHelix(
        channel: UserName,
        message: String,
        replyId: String?,
        isRepeated: Boolean,
    ) {
        val trimmedMessage = message.trimEnd()
        // The input is already cleared, a message that fails stays available in the history
        chatEventProcessor.addMessageToHistory(channel, trimmedMessage)
        when {
            // The order of identical messages doesn't matter, waiting would slow them down and pile them up
            isRepeated -> postHelixMessage(channel, trimmedMessage, replyId)

            // Requests can overtake each other, and the duplicate check needs the result of the previous message
            else -> helixSendLocks.getOrPut(channel) { Mutex() }.withLock { postHelixMessage(channel, trimmedMessage, replyId) }
        }
    }

    private suspend fun postHelixMessage(
        channel: UserName,
        trimmedMessage: String,
        replyId: String?,
    ) {
        val senderId =
            authDataStore.userIdString ?: run {
                postError(channel, SystemMessageType.SendNotLoggedIn)
                return
            }
        val broadcasterId =
            channelRepository.getChannel(channel)?.id ?: run {
                postError(channel, SystemMessageType.SendChannelNotResolved(channel))
                return
            }

        val messageWithSuffix = bypassDuplicateIfNeeded(channel, trimmedMessage)
        val request =
            SendChatMessageRequestDto(
                broadcasterId = broadcasterId,
                senderId = senderId,
                message = messageWithSuffix,
                replyParentMessageId = replyId,
            )

        helixApiClient.postChatMessage(request).fold(
            onSuccess = { response ->
                when {
                    response.isSent -> {
                        chatEventProcessor.setLastMessage(channel, sent = messageWithSuffix, typed = trimmedMessage)
                        chatMessageRepository.incrementSentMessageCount(ChatSendProtocol.Helix)
                    }

                    else -> handleDroppedMessage(channel, response.dropReason)
                }
            },
            onFailure = { throwable ->
                logger.error(throwable) { "Helix send failed" }
                postError(channel, throwable.toSendErrorType())
            },
        )
    }

    private fun handleDroppedMessage(
        channel: UserName,
        reason: DropReasonDto?,
    ) {
        if (reason == null) {
            postError(channel, SystemMessageType.SendNotDelivered)
            return
        }

        sendWaitRepository.onMessageRejected(channel, reason.code, reason.message)
        when {
            // EventSub posts its own message for held messages
            reason.code == AUTOMOD_HELD_CODE && chatConnector.connectedAndHasUserMessageTopic -> chatMessageRepository.incrementSendFailureCount()

            else -> postError(channel, SystemMessageType.SendDropped(reason.message, reason.code))
        }
    }

    private fun bypassDuplicateIfNeeded(
        channel: UserName,
        trimmedMessage: String,
    ): String {
        val previousSentMessage = chatEventProcessor.getLastMessage(channel)
        return when (previousSentMessage) {
            trimmedMessage -> applyAntiDuplicate(trimmedMessage)
            else -> trimmedMessage
        }
    }

    private fun postError(
        channel: UserName,
        type: SystemMessageType,
    ) {
        chatMessageRepository.addSystemMessage(channel, type)
        chatMessageRepository.incrementSendFailureCount()
    }

    private fun applyAntiDuplicate(message: String): String {
        val startIndex =
            when {
                message.startsWith('/') || message.startsWith('.') -> message.indexOf(' ').let { if (it == -1) 0 else it + 1 }
                else -> 0
            }
        val spaceIndex = message.indexOf(' ', startIndex)

        return when {
            spaceIndex != -1 -> message.replaceRange(spaceIndex, spaceIndex + 1, "  ")
            else -> "$message $INVISIBLE_CHAR"
        }
    }

    private fun Throwable.toSendErrorType(): SystemMessageType = when (this) {
        is HelixApiException -> {
            when (error) {
                HelixError.NotLoggedIn -> SystemMessageType.SendNotLoggedIn
                HelixError.MissingScopes -> SystemMessageType.SendMissingScopes
                HelixError.UserNotAuthorized -> SystemMessageType.SendNotAuthorized
                HelixError.MessageTooLarge -> SystemMessageType.SendMessageTooLarge
                HelixError.ChatMessageRateLimited -> SystemMessageType.SendRateLimited
                else -> SystemMessageType.SendFailed(message)
            }
        }

        else -> {
            SystemMessageType.SendFailed(message)
        }
    }
}
