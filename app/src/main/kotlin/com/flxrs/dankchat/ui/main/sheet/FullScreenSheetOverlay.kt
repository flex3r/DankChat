package com.flxrs.dankchat.ui.main.sheet

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.ui.chat.ChatScrollState
import com.flxrs.dankchat.ui.chat.MessageTapContext
import com.flxrs.dankchat.ui.chat.history.HistoryChannel
import com.flxrs.dankchat.ui.chat.history.MessageHistoryViewModel
import com.flxrs.dankchat.ui.chat.mention.MentionViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Suppress("ViewModelForwarding")
@Composable
fun FullScreenSheetOverlay(
    sheetState: FullScreenSheetState,
    mentionViewModel: MentionViewModel,
    uiStates: FullScreenSheetUiStates,
    onDismiss: () -> Unit,
    onDismissReplies: () -> Unit,
    modifier: Modifier = Modifier,
    onWhisperReply: (UserName) -> Unit = {},
    onReplyToMessage: (MessageTapContext) -> Unit = {},
    bottomContentPadding: Dp = 0.dp,
) {
    // Open states share one content key, so switching sheets updates in place and a closing sheet keeps its content while it exits
    AnimatedContent(
        targetState = sheetState,
        transitionSpec = {
            (fadeIn() + expandVertically(expandFrom = Alignment.Top)) togetherWith (fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top))
        },
        contentKey = { it !is FullScreenSheetState.Closed },
        label = "FullScreenSheet",
        modifier = modifier.fillMaxSize(),
    ) { state ->
        // A closing sheet keeps its content while it exits, but back presses belong to what is behind it
        val backEnabled = sheetState !is FullScreenSheetState.Closed
        Box(modifier = Modifier.fillMaxSize()) {
            when (state) {
                is FullScreenSheetState.Closed -> Unit

                is FullScreenSheetState.Mention -> {
                    MentionSheet(
                        mentionViewModel = mentionViewModel,
                        initialTab = uiStates.mentionTab(state.openId, initialTab = 0),
                        onTabChange = { tab -> uiStates.setMentionTab(state.openId, tab) },
                        scrollStateFor = { isWhisperTab -> uiStates.mentionScrollState(state.openId, isWhisperTab) },
                        onDismiss = onDismiss,
                        backEnabled = backEnabled,
                        onWhisperReply = onWhisperReply,
                        onReplyToMessage = onReplyToMessage,
                        bottomContentPadding = bottomContentPadding,
                    )
                }

                is FullScreenSheetState.Whisper -> {
                    MentionSheet(
                        mentionViewModel = mentionViewModel,
                        initialTab = uiStates.mentionTab(state.openId, initialTab = 1),
                        onTabChange = { tab -> uiStates.setMentionTab(state.openId, tab) },
                        scrollStateFor = { isWhisperTab -> uiStates.mentionScrollState(state.openId, isWhisperTab) },
                        onDismiss = onDismiss,
                        backEnabled = backEnabled,
                        onWhisperReply = onWhisperReply,
                        onReplyToMessage = onReplyToMessage,
                        bottomContentPadding = bottomContentPadding,
                    )
                }

                is FullScreenSheetState.Replies -> {
                    RepliesSheet(
                        rootMessageId = state.replyMessageId,
                        scrollState = uiStates.repliesScrollState(state.openId),
                        onDismiss = onDismissReplies,
                        backEnabled = backEnabled,
                        bottomContentPadding = bottomContentPadding,
                    )
                }

                is FullScreenSheetState.History -> {
                    HistorySheetContent(
                        historyChannel = state.channel,
                        initialFilter = state.initialFilter,
                        openId = state.openId,
                        scrollStateFor = { channel -> uiStates.historyScrollState(state.openId, channel) },
                        onDismiss = onDismiss,
                        backEnabled = backEnabled,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistorySheetContent(
    historyChannel: HistoryChannel,
    initialFilter: String,
    openId: Long,
    scrollStateFor: (HistoryChannel) -> ChatScrollState,
    onDismiss: () -> Unit,
    backEnabled: Boolean,
) {
    val sheetNavigationViewModel: SheetNavigationViewModel = koinViewModel()
    val viewModel: MessageHistoryViewModel =
        koinViewModel(
            key = openId.toString(),
            viewModelStoreOwner = sheetNavigationViewModel.historyViewModelStoreOwner,
            parameters = { parametersOf(historyChannel, initialFilter) },
        )
    MessageHistorySheet(
        viewModel = viewModel,
        scrollStateFor = scrollStateFor,
        onDismiss = onDismiss,
        backEnabled = backEnabled,
    )
}
