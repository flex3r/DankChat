package com.flxrs.dankchat.ui.main.dialog

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.channel.ChannelListing
import com.flxrs.dankchat.data.repo.channel.ChannelRepository
import com.flxrs.dankchat.data.repo.channel.FollowedChannelRepository
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.preferences.DankChatPreferenceStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Duration.Companion.milliseconds

@KoinViewModel
class AddChannelViewModel(
    private val followedChannelRepository: FollowedChannelRepository,
    private val channelRepository: ChannelRepository,
    private val preferenceStore: DankChatPreferenceStore,
    private val dispatchersProvider: DispatchersProvider,
) : ViewModel() {
    private val _state = MutableStateFlow<AddChannelUiState?>(null)
    val state: StateFlow<AddChannelUiState?> = _state.asStateFlow()

    val searchFieldState = TextFieldState()
    val channelsToAdd: List<UserName>
        get() = sources.value.namesToAdd(searchFieldState.text.toString())

    private val input = snapshotFlow { searchFieldState.text.toString() }
    private val sources = MutableStateFlow(AddChannelSources())
    private val retryRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var showJob: Job? = null

    fun show() {
        if (_state.value != null) {
            return
        }

        searchFieldState.clearText()
        sources.value = AddChannelSources()
        _state.value = AddChannelUiState()
        showJob = viewModelScope.launch {
            launch { loadLiveChannels() }
            launch { loadFollowedChannels() }
            launch { searchTypedChannel() }
            launch { selectCompletedNames() }
            launch { retryRequests.collect { reloadFailed() } }

            val addedChannels = preferenceStore.getChannelsWithRenamesFlow().map { channels ->
                channels.map { it.channel.lowercase() }.toSet()
            }
            combine(sources, input, addedChannels) { sources, input, addedChannels ->
                sources.toUiState(input, addedChannels)
            }.flowOn(dispatchersProvider.default)
                .collect { _state.value = it }
        }
    }

    fun toggleChannel(name: UserName) {
        when {
            sources.value.selected.any { it.name == name } -> sources.update { it.deselect(name) }

            else -> {
                sources.update { it.select(listOf(name)) }
                searchFieldState.clearText()
            }
        }
    }

    fun toggleSection(type: AddChannelSectionType) {
        sources.update { it.toggleSection(type) }
    }

    fun retry() {
        retryRequests.tryEmit(Unit)
    }

    fun dismiss() {
        showJob?.cancel()
        showJob = null
        _state.value = null
    }

    private fun CoroutineScope.reloadFailed() {
        val current = sources.value
        if (current.live is LoadState.Failed) {
            sources.update { it.copy(live = LoadState.Loading) }
            launch { loadLiveChannels() }
        }
        if (current.followed is LoadState.Failed) {
            sources.update { it.copy(followed = LoadState.Loading) }
            launch { loadFollowedChannels() }
        }
    }

    private suspend fun loadLiveChannels() {
        val result = followedChannelRepository.loadLiveChannels()
        sources.update { it.copy(live = result.toLoadState()) }
        loadAvatars(result.getOrDefault(emptyList()))
    }

    private suspend fun loadFollowedChannels() {
        val result = followedChannelRepository.loadFollowedChannels()
        sources.update { it.copy(followed = result.toLoadState()) }
        loadAvatars(result.getOrDefault(emptyList()))
    }

    private suspend fun loadAvatars(channels: List<ChannelListing>) {
        channels.chunked(AVATAR_CHUNK_SIZE).forEach { chunk ->
            val avatars = channelRepository
                .getChannels(chunk.map { it.name })
                .mapNotNull { channel -> channel.avatarUrl?.let { channel.name to it } }
            sources.update { it.copy(avatars = it.avatars + avatars) }
        }
    }

    // A name is complete once a separator follows it, the rest of the input is still being typed
    private suspend fun selectCompletedNames() {
        input.collect { text ->
            val completed = text.throughLastSeparator() ?: return@collect
            val names = parseChannelNames(completed).filterNot { preferenceStore.channels.any(it::matches) }
            sources.update { it.select(names) }
            searchFieldState.setTextAndPlaceCursorAtEnd(text.drop(completed.length))
        }
    }

    private suspend fun searchTypedChannel() {
        input
            .map { parseChannelNames(it).singleOrNull()?.value }
            .distinctUntilChanged()
            .debounce(SEARCH_DEBOUNCE)
            .collectLatest { query ->
                if (query != null) {
                    followedChannelRepository.searchChannels(query).onSuccess { channels ->
                        sources.update { it.copy(search = ChannelSearchResult(query, channels)) }
                    }
                }
            }
    }

    private fun Result<List<ChannelListing>>.toLoadState(): LoadState<List<ChannelListing>> = fold(
        onSuccess = { LoadState.Loaded(it) },
        onFailure = { LoadState.Failed },
    )

    private companion object {
        const val AVATAR_CHUNK_SIZE = 100
        val SEARCH_DEBOUNCE = 300.milliseconds
    }
}
