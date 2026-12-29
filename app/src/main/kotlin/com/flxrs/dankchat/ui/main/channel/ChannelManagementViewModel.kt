package com.flxrs.dankchat.ui.main.channel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.IgnoresRepository
import com.flxrs.dankchat.data.repo.channel.ChannelRepository
import com.flxrs.dankchat.data.repo.chat.ChannelSelectionDataStore
import com.flxrs.dankchat.data.repo.chat.ChatChannelProvider
import com.flxrs.dankchat.data.repo.chat.ChatConnector
import com.flxrs.dankchat.data.repo.chat.ChatNotificationRepository
import com.flxrs.dankchat.data.repo.chat.ChatRepository
import com.flxrs.dankchat.data.repo.data.DataRepository
import com.flxrs.dankchat.domain.ChannelDataCoordinator
import com.flxrs.dankchat.preferences.DankChatPreferenceStore
import com.flxrs.dankchat.preferences.model.ChannelWithRename
import com.flxrs.dankchat.preferences.notifications.NotificationsSettingsDataStore
import com.flxrs.dankchat.utils.TextResource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class ChannelManagementViewModel(
    private val preferenceStore: DankChatPreferenceStore,
    private val channelDataCoordinator: ChannelDataCoordinator,
    private val chatRepository: ChatRepository,
    private val chatChannelProvider: ChatChannelProvider,
    private val chatConnector: ChatConnector,
    private val dataRepository: DataRepository,
    private val chatNotificationRepository: ChatNotificationRepository,
    private val ignoresRepository: IgnoresRepository,
    private val channelRepository: ChannelRepository,
    private val notificationsSettingsDataStore: NotificationsSettingsDataStore,
    channelSelectionDataStore: ChannelSelectionDataStore,
) : ViewModel() {
    val channels: StateFlow<ImmutableList<ChannelWithRename>> =
        preferenceStore
            .getChannelsWithRenamesFlow()
            .map { it.toImmutableList() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), persistentListOf())

    val mutedNotificationChannels: StateFlow<ImmutableSet<UserName>> =
        combine(channels, notificationsSettingsDataStore.settings) { channels, settings ->
            channels
                .map { it.channel }
                .filterNot { settings.areChannelNotificationsEnabled(it) }
                .toImmutableSet()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), persistentSetOf())

    val activeChannelNotificationsEnabled: StateFlow<Boolean> =
        combine(chatChannelProvider.activeChannel, notificationsSettingsDataStore.settings) { channel, settings ->
            channel == null || settings.areChannelNotificationsEnabled(channel)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    init {
        // Restore persisted channel selection, falling back to first channel
        viewModelScope.launch {
            if (chatChannelProvider.activeChannel.value == null) {
                val channels = preferenceStore.channels
                val persisted = channelSelectionDataStore.current().activeChannel
                val restoredChannel = channels.firstOrNull { it.value == persisted } ?: channels.firstOrNull()
                if (restoredChannel != null) {
                    chatChannelProvider.setActiveChannel(restoredChannel)
                }
            }
        }

        // Auto-load data when channels added and join if necessary
        viewModelScope.launch {
            var previousChannels = emptySet<UserName>()
            channels.collect { channelList ->
                val currentChannels = channelList.map { it.channel }.toSet()
                val newChannels = currentChannels - previousChannels

                newChannels.forEach(chatRepository::joinChannel)
                if (newChannels.isNotEmpty()) {
                    channelDataCoordinator.loadChannelsData(newChannels)
                }
                previousChannels = currentChannels
            }
        }
    }

    fun isChannelAdded(name: String): Boolean = preferenceStore.channels.any { it.value.equals(name, ignoreCase = true) }

    fun openChannels(channels: List<UserName>) {
        when {
            channels.all { isChannelAdded(it.value) } -> preferenceStore.channels.find { it.matches(channels.last()) }?.let(::selectChannel)
            else -> addChannels(channels)
        }
    }

    fun addChannels(channels: List<UserName>) {
        val current = preferenceStore.channels
        val newChannels =
            channels
                .map(UserName::lowercase)
                .distinct()
                .filterNot(current::contains)
        if (newChannels.isEmpty()) return

        preferenceStore.channels = current + newChannels
        newChannels.forEach(chatRepository::joinChannel)
        chatChannelProvider.setActiveChannel(newChannels.last())
    }

    fun removeChannel(channel: UserName) {
        val wasActive = chatChannelProvider.activeChannel.value == channel
        preferenceStore.removeChannel(channel)
        chatRepository.updateChannels(preferenceStore.channels)
        channelDataCoordinator.cleanupChannel(channel)
        removeChannelMutes(listOf(channel))

        if (wasActive) {
            chatChannelProvider.setActiveChannel(preferenceStore.channels.firstOrNull())
        }
    }

    fun reloadEmotes(channel: UserName) {
        channelDataCoordinator.loadChannelData(channel, forceNetwork = true)
        channelDataCoordinator.reloadUserEmotes()
    }

    fun reconnect() {
        chatConnector.reconnect()
        viewModelScope.launch { dataRepository.reconnect() }
    }

    fun setChannelNotificationsEnabled(
        channel: UserName,
        enabled: Boolean,
    ) {
        viewModelScope.launch {
            notificationsSettingsDataStore.setChannelNotificationsEnabled(channel, enabled)
        }
    }

    fun toggleChannelNotifications(channel: UserName) {
        viewModelScope.launch {
            notificationsSettingsDataStore.update { it.withChannelNotificationsEnabled(channel, !it.areChannelNotificationsEnabled(channel)) }
        }
    }

    fun blockChannel(channel: UserName) = viewModelScope.launch {
        if (!preferenceStore.isLoggedIn) {
            return@launch
        }

        val channelId = channelRepository.getChannel(channel)?.id ?: return@launch
        ignoresRepository.addUserBlock(channelId, channel).fold(
            onSuccess = { removeChannel(channel) },
            onFailure = {
                val response = TextResource.Res(R.string.cmd_block_error, persistentListOf(channel.toString()))
                chatRepository.makeAndPostCustomSystemMessage(response, channel)
            },
        )
    }

    fun selectChannel(channel: UserName) {
        chatChannelProvider.setActiveChannel(channel)
        chatNotificationRepository.clearUnreadMessage(channel)
        chatNotificationRepository.clearMentionCount(channel)
    }

    fun applyChanges(updatedChannels: List<ChannelWithRename>) {
        val currentChannels = preferenceStore.channels
        val newChannelNames = updatedChannels.map { it.channel }
        val removedChannels = currentChannels - newChannelNames.toSet()

        // 1. Cleanup removed channels
        if (removedChannels.isNotEmpty()) {
            chatRepository.updateChannels(newChannelNames) // This handles join/part
            removedChannels.forEach { channel ->
                channelDataCoordinator.cleanupChannel(channel)
                // Remove rename
                preferenceStore.setRenamedChannel(ChannelWithRename(channel, null))
            }
            removeChannelMutes(removedChannels)

            // 2. Update active channel if removed
            val activeChannel = chatChannelProvider.activeChannel.value
            if (activeChannel in removedChannels) {
                // Determine new active channel (try to keep index or go to first)
                // For simplicity, pick the first one, or null if empty
                val newActive = newChannelNames.firstOrNull()
                chatChannelProvider.setActiveChannel(newActive)
            }
        }

        // 3. Update order and list in preferences
        preferenceStore.channels = newChannelNames

        // 4. Apply renames
        updatedChannels.forEach {
            preferenceStore.setRenamedChannel(it)
        }
    }

    // A channel that is added again starts with notifications
    private fun removeChannelMutes(channels: Collection<UserName>) {
        viewModelScope.launch {
            notificationsSettingsDataStore.update { it.withoutMutedChannels(channels) }
        }
    }
}
