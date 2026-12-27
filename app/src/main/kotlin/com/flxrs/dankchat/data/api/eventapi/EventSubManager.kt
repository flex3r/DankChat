package com.flxrs.dankchat.data.api.eventapi

import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.repo.channel.ChannelRepository
import com.flxrs.dankchat.data.repo.chat.ChatChannelProvider
import com.flxrs.dankchat.data.repo.chat.UserStateRepository
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.developer.DeveloperSettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single

@Single
class EventSubManager(
    private val eventSubClient: EventSubClient,
    private val channelRepository: ChannelRepository,
    private val chatChannelProvider: ChatChannelProvider,
    private val userStateRepository: UserStateRepository,
    private val authDataStore: AuthDataStore,
    developerSettingsDataStore: DeveloperSettingsDataStore,
    dispatchersProvider: DispatchersProvider,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchersProvider.default)
    private var debugOutput = developerSettingsDataStore.current().eventSubDebugOutput

    val events =
        eventSubClient.events
            .filter { it !is SystemMessage || debugOutput }

    init {
        scope.launch {
            userStateRepository.userState.map { it.moderationChannels }.collect {
                subscribeModerationTopics(it)
            }
        }

        scope.launch {
            chatChannelProvider.channels.filterNotNull().collect { channels ->
                subscribeUserMessageTopics(channels)
            }
        }

        scope.launch {
            developerSettingsDataStore.settings.collect {
                debugOutput = it.eventSubDebugOutput
            }
        }
    }

    private suspend fun subscribeModerationTopics(moderationChannels: Set<UserName>) {
        val userId = authDataStore.userIdString ?: return
        val channels = channelRepository.getChannels(moderationChannels)
        channels.forEach { channel ->
            eventSubClient.subscribe(EventSubTopic.ChannelModerate(channel = channel.name, broadcasterId = channel.id, moderatorId = userId))
            eventSubClient.subscribe(EventSubTopic.AutomodMessageHold(channel = channel.name, broadcasterId = channel.id, moderatorId = userId))
            eventSubClient.subscribe(EventSubTopic.AutomodMessageUpdate(channel = channel.name, broadcasterId = channel.id, moderatorId = userId))
        }
    }

    private suspend fun subscribeUserMessageTopics(channelNames: List<UserName>) {
        val userId = authDataStore.userIdString ?: return
        val resolved = channelRepository.getChannels(channelNames)
        resolved.forEach {
            eventSubClient.subscribe(EventSubTopic.UserMessageHold(channel = it.name, broadcasterId = it.id, userId = userId))
            eventSubClient.subscribe(EventSubTopic.UserMessageUpdate(channel = it.name, broadcasterId = it.id, userId = userId))
        }
    }

    suspend fun pause() {
        eventSubClient.closeAndClearTopics()
    }

    fun resume() {
        scope.launch {
            subscribeModerationTopics(userStateRepository.userState.value.moderationChannels)
            chatChannelProvider.channels.value?.let { subscribeUserMessageTopics(it) }
        }
    }

    fun connectedAndHasModerateTopic(channel: UserName): Boolean {
        val topics = eventSubClient.topics.value
        return eventSubClient.connected && topics.isNotEmpty() &&
            topics.any {
                it.topic is EventSubTopic.ChannelModerate && it.topic.channel == channel
            }
    }

    val connectedAndHasUserMessageTopic: Boolean
        get() {
            val topics = eventSubClient.topics.value
            return eventSubClient.connected && topics.any { it.topic is EventSubTopic.UserMessageHold }
        }

    fun removeChannel(channel: UserName) {
        scope.launch {
            eventSubClient.unsubscribe(channel)
        }
    }

    fun reconnect() {
        eventSubClient.reconnect()
    }

    fun reconnectIfNecessary() {
        eventSubClient.reconnectIfNecessary()
    }

    suspend fun close() {
        eventSubClient.closeAndClearTopics()
    }
}
