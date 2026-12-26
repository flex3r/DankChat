package com.flxrs.dankchat.ui.chat.history

import androidx.compose.runtime.Immutable
import com.flxrs.dankchat.ui.chat.ChatMessageUiState
import kotlinx.collections.immutable.ImmutableList

@Immutable
sealed interface MessageHistoryUiState {
    data object Loading : MessageHistoryUiState

    data class Loaded(
        val channel: HistoryChannel,
        val messages: ImmutableList<ChatMessageUiState>,
    ) : MessageHistoryUiState
}
