package com.flxrs.dankchat.ui.main.sheet

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewModelScope
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.chat.ChatChannelProvider
import com.flxrs.dankchat.data.repo.chat.ChatNotificationRepository
import com.flxrs.dankchat.ui.chat.history.HistoryChannel
import com.flxrs.dankchat.utils.AppLifecycleListener
import com.flxrs.dankchat.utils.AppLifecycleListener.AppLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class SheetNavigationViewModel(
    private val savedStateHandle: SavedStateHandle,
    chatChannelProvider: ChatChannelProvider,
    chatNotificationRepository: ChatNotificationRepository,
    appLifecycleListener: AppLifecycleListener,
) : ViewModel() {
    private val _fullScreenSheetState = MutableStateFlow<FullScreenSheetState>(FullScreenSheetState.Closed)
    val fullScreenSheetState: StateFlow<FullScreenSheetState> = _fullScreenSheetState.asStateFlow()

    // Saved sheet UI states are matched by open id, so the ids continue after the process is recreated
    private var openCount: Long
        get() = savedStateHandle[OPEN_COUNT_KEY] ?: 0L
        set(value) {
            savedStateHandle[OPEN_COUNT_KEY] = value
        }

    init {
        // The active channel is read while the app is in the foreground and no full screen sheet covers the chat
        viewModelScope.launch {
            combine(appLifecycleListener.appState, chatChannelProvider.activeChannel, _fullScreenSheetState) { appState, channel, sheet ->
                channel.takeIf { appState == AppLifecycle.Foreground && sheet == FullScreenSheetState.Closed }
            }.filterNotNull()
                .collect(chatNotificationRepository::markChannelRead)
        }
    }

    // Holds the view models of the replies sheet, opening another thread releases the previous one
    val repliesViewModelStoreOwner: ViewModelStoreOwner =
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }

    val historyViewModelStoreOwner: ViewModelStoreOwner =
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }

    private val _inputSheetState = MutableStateFlow<InputSheetState>(InputSheetState.Closed)

    val sheetState: StateFlow<SheetNavigationState> =
        combine(
            _fullScreenSheetState,
            _inputSheetState,
        ) { fullScreen, input ->
            SheetNavigationState(fullScreenSheet = fullScreen, inputSheet = input)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SheetNavigationState())

    fun openReplies(
        rootMessageId: String,
        replyName: UserName,
    ) {
        repliesViewModelStoreOwner.viewModelStore.clear()
        _fullScreenSheetState.value = FullScreenSheetState.Replies(rootMessageId, replyName, openId = ++openCount)
    }

    fun openMentions() {
        _fullScreenSheetState.value = FullScreenSheetState.Mention(openId = ++openCount)
    }

    fun openWhispers() {
        _fullScreenSheetState.value = FullScreenSheetState.Whisper(openId = ++openCount)
    }

    fun openHistory(
        channel: HistoryChannel,
        initialFilter: String = "",
    ) {
        historyViewModelStoreOwner.viewModelStore.clear()
        _fullScreenSheetState.value = FullScreenSheetState.History(channel, initialFilter, openId = ++openCount)
    }

    fun closeFullScreenSheet() {
        _fullScreenSheetState.value = FullScreenSheetState.Closed
    }

    fun openDebugInfo() {
        _inputSheetState.value = InputSheetState.DebugInfo
    }

    fun closeInputSheet() {
        _inputSheetState.value = InputSheetState.Closed
    }

    override fun onCleared() {
        repliesViewModelStoreOwner.viewModelStore.clear()
        historyViewModelStoreOwner.viewModelStore.clear()
    }

    companion object {
        private const val OPEN_COUNT_KEY = "openCount"
    }
}
