package com.flxrs.dankchat.domain

import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.auth.AuthDataStore
import com.flxrs.dankchat.data.auth.StartupValidationHolder
import com.flxrs.dankchat.data.repo.channel.ChannelRepository
import com.flxrs.dankchat.data.repo.chat.ChatMessageRepository
import com.flxrs.dankchat.data.repo.data.DataLoadingStep
import com.flxrs.dankchat.data.repo.data.DataRepository
import com.flxrs.dankchat.data.repo.data.DataUpdateEventMessage
import com.flxrs.dankchat.data.state.ChannelLoadingState
import com.flxrs.dankchat.data.state.GlobalLoadingState
import com.flxrs.dankchat.data.twitch.message.SystemMessageType
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.DankChatPreferenceStore
import com.flxrs.dankchat.utils.extensions.launchConflated
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import java.util.concurrent.ConcurrentHashMap

@Single
class ChannelDataCoordinator(
    private val channelDataLoader: ChannelDataLoader,
    private val globalDataLoader: GlobalDataLoader,
    private val channelRepository: ChannelRepository,
    private val chatMessageRepository: ChatMessageRepository,
    private val dataRepository: DataRepository,
    private val authDataStore: AuthDataStore,
    private val preferenceStore: DankChatPreferenceStore,
    private val startupValidationHolder: StartupValidationHolder,
    private val userBlocksGate: UserBlocksGate,
    dispatchersProvider: DispatchersProvider,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchersProvider.default)

    @Volatile
    private var globalLoadJob: Job? = null

    private val userEmoteLoads = ConcurrentHashMap.newKeySet<Job>()

    // Track loading state per channel
    private val channelStates = ConcurrentHashMap<UserName, MutableStateFlow<ChannelLoadingState>>()

    // Global loading state
    private val _globalLoadingState = MutableStateFlow<GlobalLoadingState>(GlobalLoadingState.Idle)
    val globalLoadingState: StateFlow<GlobalLoadingState> = _globalLoadingState.asStateFlow()

    init {
        scope.launch {
            dataRepository.dataUpdateEvents.collect { event ->
                when (event) {
                    is DataUpdateEventMessage.ActiveEmoteSetChanged -> {
                        chatMessageRepository.addSystemMessage(event.channel, SystemMessageType.ChannelSevenTVEmoteSetChanged(event.actorName, event.emoteSetName))
                    }

                    is DataUpdateEventMessage.EmoteSetUpdated -> {
                        val (channel, update) = event
                        update.added.forEach { chatMessageRepository.addSystemMessage(channel, SystemMessageType.ChannelSevenTVEmoteAdded(update.actorName, it.name)) }
                        update.updated.forEach { chatMessageRepository.addSystemMessage(channel, SystemMessageType.ChannelSevenTVEmoteRenamed(update.actorName, it.oldName, it.name)) }
                        update.removed.forEach { chatMessageRepository.addSystemMessage(channel, SystemMessageType.ChannelSevenTVEmoteRemoved(update.actorName, it.name)) }
                    }
                }
            }
        }

        scope.launch {
            chatMessageRepository.chatLoadingFailures.collect { chatFailures ->
                if (chatFailures.isNotEmpty()) {
                    _globalLoadingState.update { current ->
                        when (current) {
                            is GlobalLoadingState.Failed -> current.copy(chatFailures = chatFailures)
                            is GlobalLoadingState.Loaded -> GlobalLoadingState.Failed(chatFailures = chatFailures)
                            else -> current
                        }
                    }
                }
            }
        }
    }

    fun getChannelLoadingState(channel: UserName): StateFlow<ChannelLoadingState> = channelStates.getOrPut(channel) {
        MutableStateFlow(ChannelLoadingState.Idle)
    }

    fun loadChannelData(
        channel: UserName,
        forceNetwork: Boolean = false,
    ) {
        scope.launch {
            loadChannelDataSuspend(channel, forceNetwork)
        }
    }

    // One user lookup for all channels instead of one per channel
    fun loadChannelsData(channels: Collection<UserName>) {
        scope.launch {
            startupValidationHolder.awaitResolved()
            val channelLookup = launch { channelRepository.getChannels(channels) }
            channels.forEach { channel ->
                launch { loadChannelDataSuspend(channel, channelLookup = channelLookup) }
            }
        }
    }

    private suspend fun loadChannelDataSuspend(
        channel: UserName,
        forceNetwork: Boolean = false,
        channelLookup: Job? = null,
    ) {
        startupValidationHolder.awaitResolved()
        val stateFlow =
            channelStates.getOrPut(channel) {
                MutableStateFlow(ChannelLoadingState.Idle)
            }
        stateFlow.value = ChannelLoadingState.Loading
        stateFlow.value = channelDataLoader.loadChannelData(channel, forceNetwork, channelLookup)
    }

    fun loadGlobalData() {
        // Close the gate synchronously so later loadChannelData calls wait for blocks.
        userBlocksGate.close()
        val previousJob = globalLoadJob
        globalLoadJob =
            scope.launch {
                // A load that is still running would write its state over the one of this load
                previousJob?.cancelAndJoin()
                _globalLoadingState.value = GlobalLoadingState.Loading
                dataRepository.clearDataLoadingFailures()

                // Blocks bypass startup validation, so they can load fully in parallel.
                launch { userBlocksGate.loadAndOpen() }

                // Messages are reparsed as each step finishes, a slow provider must not hold back the others
                val reparseRequests = launchConflated { chatMessageRepository.reparseAllEmotesAndBadges() }
                val thirdPartyLoad = launch { globalDataLoader.loadGlobalData(onDataChanged = { reparseRequests.trySend(Unit) }) }

                startupValidationHolder.awaitResolved()
                if (startupValidationHolder.isAuthAvailable && authDataStore.isLoggedIn) {
                    globalDataLoader.loadAuthGlobalData()
                    reparseRequests.trySend(Unit)

                    authDataStore.userIdString?.let { loadUserEmotes(it) }
                }

                thirdPartyLoad.join()
                reparseRequests.close()
                publishLoadingResult()
            }
    }

    // A load that is cut off would leave its state at loading and the remaining global data unloaded
    fun restartGlobalLoadingIfActive() {
        if (globalLoadJob?.isActive == true) {
            loadGlobalData()
        }
    }

    fun cleanupChannel(channel: UserName) {
        channelStates.remove(channel)
        scope.launch {
            dataRepository.removeChannels(listOf(channel))
        }
    }

    fun reloadAllChannels() {
        loadChannelsData(preferenceStore.channels)
    }

    fun reloadUserEmotes() {
        scope.launch {
            val userId = authDataStore.userIdString ?: return@launch
            loadUserEmotes(userId)
        }
    }

    fun reloadDankChatBadges() {
        scope.launch {
            globalDataLoader
                .loadDankChatBadges()
                .onSuccess { chatMessageRepository.reparseAllEmotesAndBadges() }
        }
    }

    fun reloadGlobalData() {
        loadGlobalData()
    }

    fun retryDataLoading(failedState: GlobalLoadingState.Failed) {
        scope.launch {
            _globalLoadingState.value = GlobalLoadingState.Loading
            dataRepository.clearDataLoadingFailures()
            chatMessageRepository.clearChatLoadingFailures()

            val channelsToRetry =
                failedState.failures.mapNotNull { it.step.channel }.toSet() +
                    failedState.chatFailures.mapNotNull { it.step.channel }

            val dataResults =
                failedState.failures.map { failure ->
                    async {
                        when (failure.step) {
                            is DataLoadingStep.GlobalSevenTVEmotes -> {
                                globalDataLoader.loadGlobalSevenTVEmotes()
                            }

                            is DataLoadingStep.GlobalBTTVEmotes -> {
                                globalDataLoader.loadGlobalBTTVEmotes()
                            }

                            is DataLoadingStep.GlobalFFZEmotes -> {
                                globalDataLoader.loadGlobalFFZEmotes()
                            }

                            is DataLoadingStep.GlobalBadges -> {
                                globalDataLoader.loadGlobalBadges()
                            }

                            is DataLoadingStep.DankChatBadges -> {
                                globalDataLoader.loadDankChatBadges()
                            }

                            is DataLoadingStep.TwitchEmotes -> {
                                authDataStore.userIdString?.let { loadUserEmotes(it) }
                            }

                            // Channel steps are retried below, once per channel
                            is DataLoadingStep.ChannelBadges,
                            is DataLoadingStep.ChannelSevenTVEmotes,
                            is DataLoadingStep.ChannelFFZEmotes,
                            is DataLoadingStep.ChannelBTTVEmotes,
                            is DataLoadingStep.ChannelCheermotes,
                            is DataLoadingStep.ChannelFollowerEmotes,
                            -> Unit
                        }
                    }
                }

            dataResults.awaitAll()
            // Global emotes and badges apply to the messages of every channel
            if (failedState.failures.any { it.step.channel == null }) {
                chatMessageRepository.reparseAllEmotesAndBadges()
            }

            channelsToRetry
                .map { channel ->
                    async { loadChannelDataSuspend(channel) }
                }.awaitAll()

            publishLoadingResult()
        }
    }

    // A load that keeps running would store the emotes of the account that was logged out
    suspend fun cancelUserEmoteLoads() {
        userEmoteLoads.toList().forEach { it.cancelAndJoin() }
    }

    // Returns once the first page is there, the remaining pages keep loading
    private suspend fun CoroutineScope.loadUserEmotes(userId: UserId) {
        val firstPageLoaded = CompletableDeferred<Unit>()
        val load =
            launch {
                globalDataLoader
                    .loadUserEmotes(userId) { firstPageLoaded.complete(Unit) }
                    .onSuccess { chatMessageRepository.reparseAllEmotesAndBadges() }
                    .onFailure { publishLoadingResultAfterLoading() }
            }
        userEmoteLoads += load
        // A load that failed or was cancelled never reports its first page
        load.invokeOnCompletion {
            userEmoteLoads -= load
            firstPageLoaded.complete(Unit)
        }
        firstPageLoaded.await()
        chatMessageRepository.reparseAllEmotesAndBadges()
    }

    // A later page can fail after the loading state was set, and a reload of the user emotes has no load that sets it
    private fun publishLoadingResultAfterLoading() {
        scope.launch {
            _globalLoadingState.first { it != GlobalLoadingState.Loading }
            publishLoadingResult()
        }
    }

    private fun publishLoadingResult() {
        val dataFailures = dataRepository.dataLoadingFailures.value
        val chatFailures = chatMessageRepository.chatLoadingFailures.value
        _globalLoadingState.value =
            when {
                dataFailures.isEmpty() && chatFailures.isEmpty() -> GlobalLoadingState.Loaded
                else -> GlobalLoadingState.Failed(failures = dataFailures, chatFailures = chatFailures)
            }
    }
}
