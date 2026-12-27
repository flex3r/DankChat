package com.flxrs.dankchat.data.repo.chat

import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.irc.IrcMessage
import com.flxrs.dankchat.data.toDisplayName
import com.flxrs.dankchat.data.toUserId
import com.flxrs.dankchat.data.toUserName
import com.flxrs.dankchat.preferences.DankChatPreferenceStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Single
import kotlin.time.Duration

@Single
class UserStateRepository(
    private val preferenceStore: DankChatPreferenceStore,
) {
    private val _userState = MutableStateFlow(UserState())
    val userState = _userState.asStateFlow()

    fun isModeratorInChannel(channel: UserName?): Boolean = channel != null && channel in userState.value.moderationChannels

    fun getSendDelay(channel: UserName): Duration = userState.value.getSendDelay(channel)

    fun handleGlobalUserState(msg: IrcMessage) {
        val id = msg.tags["user-id"]?.toUserId()
        val color = msg.tags["color"]?.ifBlank { null }
        val name = msg.tags["display-name"]?.toDisplayName()
        _userState.update { current ->
            current.copy(
                userId = id ?: current.userId,
                color = color ?: current.color,
                displayName = name ?: current.displayName,
            )
        }
    }

    fun handleUserState(msg: IrcMessage) {
        val channel =
            msg.params
                .getOrNull(0)
                ?.substring(1)
                ?.toUserName() ?: return
        val id = msg.tags["user-id"]?.toUserId()
        val color = msg.tags["color"]?.ifBlank { null }
        val name = msg.tags["display-name"]?.toDisplayName()
        preferenceStore.displayName = name
        _userState.update { current ->
            current.copy(
                userId = id ?: current.userId,
                color = color ?: current.color,
                displayName = name ?: current.displayName,
                moderationChannels = current.moderationChannels.updatedModeration(channel, msg.tags),
            )
        }
    }

    // No USERSTATE for messages sent via Helix
    fun handleOwnMessage(
        channel: UserName,
        tags: Map<String, String>,
    ) {
        val badges = tags["badges"]?.split(",")
        _userState.update { current ->
            current.copy(
                moderationChannels = current.moderationChannels.updatedModeration(channel, tags),
                vipChannels =
                    when {
                        badges == null -> current.vipChannels
                        badges.any { it.startsWith("vip/") } -> current.vipChannels + channel
                        else -> current.vipChannels - channel
                    },
            )
        }
    }

    fun removeChannel(channel: UserName) {
        _userState.update {
            it.copy(
                moderationChannels = it.moderationChannels - channel,
                vipChannels = it.vipChannels - channel,
            )
        }
    }

    fun clear() {
        _userState.update { UserState() }
    }

    private fun Set<UserName>.updatedModeration(
        channel: UserName,
        tags: Map<String, String>,
    ): Set<UserName> {
        val badges = tags["badges"]?.split(",")
        val hasModeration = badges?.any { it.contains("broadcaster") || it.contains("moderator") } == true || tags["user-type"] == "mod"
        return when {
            hasModeration -> this + channel
            badges != null -> this - channel
            else -> this
        }
    }
}
