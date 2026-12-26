package com.flxrs.dankchat.ui.main.input

import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.repo.stream.CompactStreamData
import com.flxrs.dankchat.preferences.appearance.InputAction
import com.flxrs.dankchat.ui.main.InputState
import com.flxrs.dankchat.ui.main.QuickActionsMenu
import com.flxrs.dankchat.ui.main.TheaterChatModeIcon
import com.flxrs.dankchat.ui.theme.LocalAdaptiveColors
import com.flxrs.dankchat.utils.compose.predictiveBackScale
import com.flxrs.dankchat.utils.compose.rememberWhileOpen
import com.flxrs.dankchat.utils.resolve
import com.materialkolor.ktx.blend
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import org.koin.compose.viewmodel.koinViewModel

internal val INPUT_ACTION_ICON_SIZE = 40.dp
internal val INPUT_ACTIONS_ROW_PADDING = 8.dp
internal val SEND_BUTTON_SIZE = 44.dp
private val INPUT_FIELD_MIN_HEIGHT = 48.dp
private val INPUT_MIN_BOTTOM_PADDING = 8.dp
private val COMPACT_TEXT_FIELD_MIN_WIDTH = 140.dp
internal val SEND_BUTTON_SPACING = 4.dp

@Composable
fun ChatInputLayout(
    textFieldState: TextFieldState,
    uiState: ChatInputUiState,
    characterCounter: StateFlow<CharacterCounterState>,
    callbacks: ChatInputCallbacks,
    focusRequester: FocusRequester,
    isSheetOpen: Boolean,
    isUploading: Boolean,
    isLoading: Boolean,
    isFullscreen: Boolean,
    isTTSEnabled: Boolean,
    isStreamActive: Boolean,
    isAudioOnly: Boolean,
    hasStreamData: Boolean,
    inputActions: ImmutableList<InputAction>,
    modifier: Modifier = Modifier,
    isTheaterMode: Boolean = false,
    showTheaterDockToggle: Boolean = false,
    isTheaterChatDocked: Boolean = false,
    onToggleTheaterChatMode: () -> Unit = {},
    debugMode: Boolean = false,
    overflowExpanded: Boolean = false,
    onOverflowExpandedChange: (Boolean) -> Unit = {},
    recentMessagesExpanded: Boolean = false,
    onRecentMessagesExpandedChange: (Boolean) -> Unit = {},
    tourState: TourOverlayState = TourOverlayState(),
    isRepeatedSendEnabled: Boolean = false,
    overflowMenuMaxHeightDp: Dp = Dp.Unspecified,
) {
    val inputState = uiState.inputState
    val popupMaxWidthPx = LocalWindowInfo.current.containerSize.width
    val enabled = uiState.enabled
    val hasLastMessage = uiState.hasLastMessage
    val isModerator = uiState.isModerator
    val canSend = uiState.canSend
    val isEmoteMenuOpen = uiState.isEmoteMenuOpen
    val helperText = if (isSheetOpen) HelperText() else uiState.helperText
    val overlay = uiState.overlay
    val showQuickActions = !isSheetOpen
    val onSend = {
        callbacks.onSend()
        onRecentMessagesExpandedChange(false)
    }
    val onLastMessageClick = callbacks.onLastMessageClick
    val onEmoteClick = callbacks.onEmoteClick
    val onOverlayDismiss = callbacks.onOverlayDismiss
    val onToggleFullscreen = callbacks.onToggleFullscreen
    val onToggleTheater = callbacks.onToggleTheater
    val onToggleTTS = callbacks.onToggleTTS
    val onToggleInput = callbacks.onToggleInput
    val onToggleStream = callbacks.onToggleStream
    val onModActions = callbacks.onModActions
    val onInputActionsChange = callbacks.onInputActionsChange
    val onSearchClick = callbacks.onSearchClick
    val onDebugInfoClick = callbacks.onDebugInfoClick
    val onNewWhisper = callbacks.onNewWhisper
    val onRepeatedSendChange = callbacks.onRepeatedSendChange

    val hint =
        when (inputState) {
            InputState.Default -> stringResource(R.string.hint_connected)
            InputState.Replying -> stringResource(R.string.hint_replying)
            InputState.Announcing -> stringResource(R.string.hint_announcing)
            InputState.Whispering -> stringResource(R.string.hint_whispering)
            InputState.NotLoggedIn -> stringResource(R.string.hint_not_logged_int)
            InputState.Disconnected -> stringResource(R.string.hint_disconnected)
        }

    val textFieldColors =
        TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        )
    val defaultColors = TextFieldDefaults.colors()
    val surfaceColor =
        if (enabled) {
            defaultColors.unfocusedContainerColor
        } else {
            defaultColors.disabledContainerColor
        }

    // Filter to actions that would actually render based on current state
    val effectiveActions =
        remember(inputActions, isModerator, hasStreamData, isStreamActive, debugMode) {
            inputActions
                .filter { action ->
                    when (action) {
                        InputAction.Stream -> hasStreamData || isStreamActive
                        InputAction.ModActions -> isModerator
                        InputAction.Debug -> debugMode
                        else -> true
                    }
                }.toImmutableList()
        }

    val view = LocalView.current
    val inputMethodManager = remember(view) { view.context.getSystemService(InputMethodManager::class.java) }
    val keyboardController = LocalSoftwareKeyboardController.current
    SideEffect(overlay) {
        if (overlay is InputOverlay.Reply || overlay is InputOverlay.Whisper) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    var visibleActions by remember { mutableStateOf(effectiveActions) }
    val quickActionsExpanded = overflowExpanded || tourState.forceOverflowOpen
    var showConfigSheet by remember { mutableStateOf(false) }
    val topEndRadius by animateDpAsState(
        targetValue = if (quickActionsExpanded || recentMessagesExpanded) 0.dp else 24.dp,
        label = "topEndCornerRadius",
    )

    val inputContent: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = topEndRadius),
            color = surfaceColor,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        // Without a navigation bar, like in fullscreen, the actions would touch the screen edge
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets(bottom = INPUT_MIN_BOTTOM_PADDING).exclude(WindowInsets.ime))),
            ) {
                // Input mode overlay header
                AnimatedVisibility(
                    visible = overlay != InputOverlay.None,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    val shownOverlay = rememberWhileOpen(isOpen = overlay != InputOverlay.None, value = overlay)
                    val headerText =
                        when (shownOverlay) {
                            is InputOverlay.Reply -> stringResource(R.string.reply_header, shownOverlay.name.value)
                            is InputOverlay.Whisper -> stringResource(R.string.whisper_header, shownOverlay.target.value)
                            is InputOverlay.Announce -> stringResource(R.string.mod_actions_announce_header)
                            InputOverlay.None -> ""
                        }
                    val subtitleText = (shownOverlay as? InputOverlay.Reply)?.message
                    InputOverlayHeader(
                        text = headerText,
                        subtitle = subtitleText,
                        onDismiss = onOverlayDismiss,
                    )
                }

                val density = LocalDensity.current
                var singleLineHeight by remember { mutableIntStateOf(0) }
                var measuredWidth by remember { mutableIntStateOf(0) }
                val textFieldEnabled = enabled && !tourState.isTourActive
                val onKeyboardSend: (() -> Unit) -> Unit = {
                    if (canSend) {
                        onSend()
                        inputMethodManager?.restartInput(view)
                    }
                }

                val sizeTrackingModifier =
                    Modifier
                        .defaultMinSize(minHeight = with(density) { singleLineHeight.toDp() })
                        .onSizeChanged { size ->
                            // A new width can change the label layout, the old minimum would otherwise stick
                            when {
                                size.width != measuredWidth -> {
                                    measuredWidth = size.width
                                    singleLineHeight = 0
                                }

                                textFieldState.text.isEmpty() -> {
                                    singleLineHeight = maxOf(singleLineHeight, size.height)
                                }
                            }
                        }

                val chatTextField: @Composable (Modifier, PaddingValues?) -> Unit = { textFieldModifier, contentPadding ->
                    ChatTextField(
                        textFieldState = textFieldState,
                        enabled = textFieldEnabled,
                        isDisconnected = uiState.inputState == InputState.Disconnected,
                        hint = hint,
                        characterCounter = characterCounter,
                        showClearInputButton = enabled && uiState.showClearInputButton,
                        focusRequester = focusRequester,
                        textFieldColors = textFieldColors,
                        onKeyboardAction = onKeyboardSend,
                        onTabComplete = callbacks.onTabComplete,
                        onFocusChange = callbacks.onInputFocusChanged,
                        onMultilineChange = callbacks.onInputMultilineChanged,
                        contentPadding = contentPadding,
                        modifier = textFieldModifier.then(sizeTrackingModifier),
                    )
                }

                if (uiState.isCompactMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp),
                    ) {
                        EmoteKeyboardButton(
                            isEmoteMenuOpen = isEmoteMenuOpen,
                            enabled = textFieldEnabled,
                            focusRequester = focusRequester,
                            onEmoteClick = onEmoteClick,
                            modifier = Modifier.size(40.dp),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            chatTextField(Modifier.weight(1f), TextFieldDefaults.contentPaddingWithLabel(end = 8.dp, top = 4.dp, bottom = 4.dp))
                            if (uiState.showSendWaitTimer) {
                                SendWaitTimer(reservedWidth = COMPACT_TEXT_FIELD_MIN_WIDTH)
                            }
                        }
                        if (onNewWhisper != null) {
                            IconButton(
                                onClick = onNewWhisper,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddComment,
                                    contentDescription = stringResource(R.string.whisper_new),
                                )
                            }
                        }
                        if (showQuickActions) {
                            OverflowButton(
                                quickActionsExpanded = quickActionsExpanded,
                                tourState = tourState,
                                onOverflowExpandedChange = onOverflowExpandedChange,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                        if (uiState.showSendButton) {
                            SendButton(
                                enabled = canSend,
                                isRepeatedSendEnabled = isRepeatedSendEnabled,
                                onSend = {
                                    onSend()
                                    inputMethodManager?.restartInput(view)
                                },
                                onRepeatedSendChange = onRepeatedSendChange,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    }
                } else {
                    chatTextField(Modifier.fillMaxWidth(), null)
                }

                HelperTextRow(helperText = helperText)

                // Progress indicator for uploads and data loading
                AnimatedVisibility(
                    visible = isUploading || isLoading,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    LinearProgressIndicator(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }

                AnimatedVisibility(
                    visible = !uiState.isCompactMode,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    InputActionsRow(
                        inputActions = inputActions,
                        effectiveActions = effectiveActions,
                        showSendWaitTimer = uiState.showSendWaitTimer,
                        showTheaterDockToggle = showTheaterDockToggle,
                        isTheaterChatDocked = isTheaterChatDocked,
                        onToggleTheaterChatMode = onToggleTheaterChatMode,
                        isEmoteMenuOpen = isEmoteMenuOpen,
                        enabled = enabled,
                        showQuickActions = showQuickActions,
                        showSendButton = uiState.showSendButton,
                        tourState = tourState,
                        quickActionsExpanded = quickActionsExpanded,
                        canSend = canSend,
                        hasLastMessage = hasLastMessage,
                        isStreamActive = isStreamActive,
                        isAudioOnly = isAudioOnly,
                        isFullscreen = isFullscreen,
                        isTTSEnabled = isTTSEnabled,
                        isTheaterMode = isTheaterMode,
                        focusRequester = focusRequester,
                        onEmoteClick = onEmoteClick,
                        onOverflowExpandedChange = onOverflowExpandedChange,
                        onNewWhisper = onNewWhisper,
                        onSearchClick = onSearchClick,
                        onLastMessageClick = onLastMessageClick,
                        onLastMessageLongClick = { onRecentMessagesExpandedChange(true) },
                        onToggleStream = onToggleStream,
                        onModActions = onModActions,
                        onToggleFullscreen = onToggleFullscreen,
                        onToggleTheater = onToggleTheater,
                        onToggleTTS = onToggleTTS,
                        onToggleInput = onToggleInput,
                        onDebugInfoClick = onDebugInfoClick,
                        onSend = {
                            onSend()
                            inputMethodManager?.restartInput(view)
                        },
                        isRepeatedSendEnabled = isRepeatedSendEnabled,
                        onRepeatedSendChange = onRepeatedSendChange,
                        onVisibleActionsChange = { visibleActions = it },
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        OptionalTourTooltip(
            tooltipState = tourState.swipeGestureTooltipState,
            text = stringResource(R.string.tour_swipe_gesture),
            onAdvance = tourState.onAdvance,
            onSkip = tourState.onSkip,
        ) {
            inputContent()
        }

        // Recent messages popup — overlays above input, end-aligned
        SideEffect(uiState.recentMessages) {
            if (recentMessagesExpanded && uiState.recentMessages.isEmpty()) {
                onRecentMessagesExpandedChange(false)
            }
        }
        val recentMessagesMaxWidth = min(this.maxWidth / 2, 320.dp)
        val showRecentMessages = recentMessagesExpanded && uiState.recentMessages.isNotEmpty()
        AnimatedVisibility(
            visible = showRecentMessages,
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, 0) {
                            placeable.placeRelative(0, -placeable.height)
                        }
                    },
        ) {
            var backProgress by remember { mutableFloatStateOf(0f) }
            PredictiveBackHandler { progress ->
                try {
                    progress.collect { event ->
                        backProgress = event.progress
                    }
                    onRecentMessagesExpandedChange(false)
                } catch (_: CancellationException) {
                    backProgress = 0f
                }
            }
            RecentMessagesPopup(
                messages = rememberWhileOpen(isOpen = showRecentMessages, value = uiState.recentMessages),
                surfaceColor = surfaceColor,
                onMessageClick = { message ->
                    callbacks.onRecentMessageClick(message)
                    onRecentMessagesExpandedChange(false)
                },
                modifier =
                    Modifier
                        .predictiveBackScale(backProgress)
                        .widthIn(max = recentMessagesMaxWidth)
                        .heightIn(max = overflowMenuMaxHeightDp),
            )
        }

        // Overflow menu — overlays above input, end-aligned
        AnimatedVisibility(
            visible = quickActionsExpanded,
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .layout { measurable, constraints ->
                        // Measures up to the window width so the menu can overlay the stream next to a narrow pane
                        val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = popupMaxWidthPx))
                        val width = placeable.width.coerceAtMost(constraints.maxWidth)
                        layout(width, 0) {
                            placeable.placeRelative(width - placeable.width, -placeable.height)
                        }
                    },
        ) {
            var backProgress by remember { mutableFloatStateOf(0f) }
            PredictiveBackHandler { progress ->
                try {
                    progress.collect { event ->
                        backProgress = event.progress
                    }
                    onOverflowExpandedChange(false)
                } catch (_: CancellationException) {
                    backProgress = 0f
                }
            }
            val shownActionState = rememberWhileOpen(
                isOpen = quickActionsExpanded,
                value = InputActionsState(
                    isInputShown = true,
                    enabled = enabled,
                    hasLastMessage = hasLastMessage,
                    isStreamActive = isStreamActive,
                    isAudioOnly = isAudioOnly,
                    hasStreamData = hasStreamData,
                    isFullscreen = isFullscreen,
                    isTTSEnabled = isTTSEnabled,
                    isTheaterMode = isTheaterMode,
                    isModerator = isModerator,
                    debugMode = debugMode,
                ),
            )
            val shownVisibleActions = rememberWhileOpen(isOpen = quickActionsExpanded, value = visibleActions)
            val shownHasConfiguredActions = rememberWhileOpen(isOpen = quickActionsExpanded, value = inputActions.isNotEmpty())
            QuickActionsMenu(
                modifier = Modifier
                    .predictiveBackScale(backProgress)
                    .heightIn(max = overflowMenuMaxHeightDp),
                surfaceColor = surfaceColor,
                actionState = shownActionState,
                visibleActions = shownVisibleActions,
                tourState = tourState,
                hasAnyConfiguredActions = shownHasConfiguredActions,
                onActionClick = { action ->
                    when (action) {
                        InputAction.Search -> onSearchClick()
                        InputAction.LastMessage -> onLastMessageClick()
                        InputAction.Stream -> onToggleStream()
                        InputAction.ModActions -> onModActions()
                        InputAction.Fullscreen -> onToggleFullscreen()
                        InputAction.Theater -> onToggleTheater()
                        InputAction.HideInput -> onToggleInput()
                        InputAction.TTS -> onToggleTTS()
                        InputAction.Debug -> onDebugInfoClick()
                    }
                    onOverflowExpandedChange(false)
                },
                onAudioOnly = {
                    callbacks.onAudioOnly()
                    onOverflowExpandedChange(false)
                },
                onHideAllActions = {
                    onInputActionsChange(emptyList<InputAction>().toImmutableList())
                    onOverflowExpandedChange(false)
                },
                onConfigureClick = {
                    onOverflowExpandedChange(false)
                    keyboardController?.hide()
                    showConfigSheet = true
                },
            )
        }
    }

    if (showConfigSheet) {
        InputActionConfigSheet(
            inputActions = inputActions,
            debugMode = debugMode,
            onInputActionsChange = onInputActionsChange,
            onDismiss = { showConfigSheet = false },
        )
    }
}

@Composable
private fun SendButton(
    enabled: Boolean,
    isRepeatedSendEnabled: Boolean,
    onSend: () -> Unit,
    onRepeatedSendChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor =
        when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            else -> MaterialTheme.colorScheme.primary
        }

    val gestureModifier =
        when {
            enabled && isRepeatedSendEnabled -> {
                Modifier.pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onSend() },
                        onLongPress = { onRepeatedSendChange(true) },
                        onPress = {
                            // A gesture that is removed mid-press never reports the release
                            try {
                                tryAwaitRelease()
                            } finally {
                                onRepeatedSendChange(false)
                            }
                        },
                    )
                }
            }

            enabled -> {
                Modifier.clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = onSend,
                )
            }

            else -> {
                Modifier
            }
        }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .then(gestureModifier)
                .padding(4.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = stringResource(R.string.send_hint),
            modifier = Modifier.size(28.dp),
            tint = contentColor,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InputActionButton(
    action: InputAction,
    enabled: Boolean,
    hasLastMessage: Boolean,
    isStreamActive: Boolean,
    isAudioOnly: Boolean,
    isFullscreen: Boolean,
    isTTSEnabled: Boolean,
    isTheaterMode: Boolean,
    onSearchClick: () -> Unit,
    onLastMessageClick: () -> Unit,
    onLastMessageLongClick: () -> Unit,
    onToggleStream: () -> Unit,
    onModActions: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleTheater: () -> Unit,
    onToggleTTS: () -> Unit,
    onToggleInput: () -> Unit,
    modifier: Modifier = Modifier,
    onDebugInfoClick: () -> Unit = {},
) {
    val primary = MaterialTheme.colorScheme.primary
    val contextualTint = when {
        !LocalAdaptiveColors.current.isDark -> primary
        else -> primary.blend(to = MaterialTheme.colorScheme.onSurface, amount = 0.2f)
    }

    val icon: ImageVector
    val contentDescription: Int
    val onClick: () -> Unit
    val tint: Color?
    when (action) {
        InputAction.Search -> {
            icon = Icons.Default.Search
            contentDescription = R.string.message_history
            onClick = onSearchClick
            tint = null
        }

        InputAction.LastMessage -> {
            icon = Icons.Default.History
            contentDescription = R.string.resume_scroll
            onClick = onLastMessageClick
            tint = null
        }

        InputAction.Stream -> {
            icon = if (isStreamActive) Icons.Outlined.VideocamOff else Icons.Outlined.Videocam
            contentDescription = R.string.toggle_stream
            onClick = onToggleStream
            tint = contextualTint
        }

        InputAction.ModActions -> {
            icon = Icons.Outlined.Shield
            contentDescription = R.string.menu_mod_actions
            onClick = onModActions
            tint = contextualTint
        }

        InputAction.Fullscreen -> {
            icon = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen
            contentDescription = R.string.toggle_fullscreen
            onClick = onToggleFullscreen
            tint = null
        }

        InputAction.Theater -> {
            icon = Icons.Default.Theaters
            contentDescription =
                when {
                    isTheaterMode -> R.string.menu_exit_theater_mode
                    else -> R.string.input_action_theater
                }
            onClick = onToggleTheater
            tint = contextualTint
        }

        InputAction.HideInput -> {
            icon = Icons.Default.VisibilityOff
            contentDescription = R.string.menu_hide_input
            onClick = onToggleInput
            tint = null
        }

        InputAction.TTS -> {
            icon = if (isTTSEnabled) Icons.Default.VoiceOverOff else Icons.Default.RecordVoiceOver
            contentDescription = if (isTTSEnabled) R.string.menu_disable_tts else R.string.menu_enable_tts
            onClick = onToggleTTS
            tint = null
        }

        InputAction.Debug -> {
            icon = Icons.Default.BugReport
            contentDescription = R.string.input_action_debug
            onClick = onDebugInfoClick
            tint = null
        }
    }

    val actionEnabled =
        when (action) {
            InputAction.Search, InputAction.Fullscreen, InputAction.HideInput, InputAction.TTS, InputAction.Debug -> true
            InputAction.LastMessage -> enabled && hasLastMessage
            InputAction.Stream, InputAction.ModActions -> enabled
            InputAction.Theater -> enabled && isStreamActive && !isAudioOnly
        }

    when (action) {
        InputAction.LastMessage -> {
            val haptics = LocalHapticFeedback.current
            val contentColor = tint ?: LocalContentColor.current
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    modifier
                        .clip(CircleShape)
                        .combinedClickable(
                            enabled = actionEnabled,
                            role = Role.Button,
                            onClick = onClick,
                            onLongClickLabel = stringResource(R.string.input_action_recent_messages),
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLastMessageLongClick()
                            },
                        ),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(contentDescription),
                    tint =
                        when {
                            actionEnabled -> contentColor
                            else -> contentColor.copy(alpha = 0.38f)
                        },
                )
            }
        }

        else -> {
            IconButton(
                onClick = onClick,
                enabled = actionEnabled,
                modifier = modifier,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(contentDescription),
                    tint = tint ?: LocalContentColor.current,
                )
            }
        }
    }
}

@Composable
private fun InputOverlayHeader(
    text: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.dialog_dismiss),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, bottom = 4.dp),
            )
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InputActionsRow(
    inputActions: ImmutableList<InputAction>,
    effectiveActions: ImmutableList<InputAction>,
    showSendWaitTimer: Boolean,
    isEmoteMenuOpen: Boolean,
    enabled: Boolean,
    showQuickActions: Boolean,
    showSendButton: Boolean,
    showTheaterDockToggle: Boolean,
    isTheaterChatDocked: Boolean,
    onToggleTheaterChatMode: () -> Unit,
    tourState: TourOverlayState,
    quickActionsExpanded: Boolean,
    canSend: Boolean,
    hasLastMessage: Boolean,
    isStreamActive: Boolean,
    isAudioOnly: Boolean,
    isFullscreen: Boolean,
    isTTSEnabled: Boolean,
    isTheaterMode: Boolean,
    focusRequester: FocusRequester,
    onEmoteClick: () -> Unit,
    onOverflowExpandedChange: (Boolean) -> Unit,
    onNewWhisper: (() -> Unit)?,
    onSearchClick: () -> Unit,
    onLastMessageClick: () -> Unit,
    onLastMessageLongClick: () -> Unit,
    onToggleStream: () -> Unit,
    onModActions: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleTheater: () -> Unit,
    onToggleTTS: () -> Unit,
    onToggleInput: () -> Unit,
    onSend: () -> Unit,
    onVisibleActionsChange: (ImmutableList<InputAction>) -> Unit,
    onDebugInfoClick: () -> Unit = {},
    isRepeatedSendEnabled: Boolean = false,
    onRepeatedSendChange: (Boolean) -> Unit = {},
) {
    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = INPUT_ACTIONS_ROW_PADDING),
    ) {
        val iconSize = INPUT_ACTION_ICON_SIZE
        // Fixed slots: emote button + conditionally dock toggle, overflow, whisper, send
        val fixedIconSlots = 1 + listOf(showTheaterDockToggle, showQuickActions, onNewWhisper != null).count { it }
        val sendButtonWidth =
            when {
                showSendButton -> SEND_BUTTON_SPACING + SEND_BUTTON_SIZE
                else -> 0.dp
            }
        val availableForActions = maxWidth - iconSize * fixedIconSlots - sendButtonWidth
        val maxVisibleActions = (availableForActions / iconSize).toInt().coerceAtLeast(0)
        val visibleActions = effectiveActions.take(maxVisibleActions).toImmutableList()
        SideEffect {
            onVisibleActionsChange(visibleActions)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            EmoteKeyboardButton(
                isEmoteMenuOpen = isEmoteMenuOpen,
                enabled = enabled && !tourState.isTourActive,
                focusRequester = focusRequester,
                onEmoteClick = onEmoteClick,
                modifier = Modifier.size(iconSize),
            )

            if (showTheaterDockToggle) {
                IconButton(
                    onClick = onToggleTheaterChatMode,
                    modifier = Modifier.size(iconSize),
                ) {
                    TheaterChatModeIcon(isDocked = isTheaterChatDocked)
                }
            }

            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier.weight(1f),
            ) {
                if (showSendWaitTimer) {
                    SendWaitTimer()
                }
            }

            // End-aligned group: overflow + actions + whisper + send
            Row(verticalAlignment = Alignment.CenterVertically) {
                EndAlignedActionGroup(
                    allActions = inputActions,
                    visibleActions = visibleActions,
                    iconSize = iconSize,
                    showQuickActions = showQuickActions,
                    showSendButton = showSendButton,
                    tourState = tourState,
                    quickActionsExpanded = quickActionsExpanded,
                    canSend = canSend,
                    enabled = enabled,
                    hasLastMessage = hasLastMessage,
                    isStreamActive = isStreamActive,
                    isAudioOnly = isAudioOnly,
                    isFullscreen = isFullscreen,
                    isTTSEnabled = isTTSEnabled,
                    isTheaterMode = isTheaterMode,
                    onOverflowExpandedChange = onOverflowExpandedChange,
                    onNewWhisper = onNewWhisper,
                    onSearchClick = onSearchClick,
                    onLastMessageClick = onLastMessageClick,
                    onLastMessageLongClick = onLastMessageLongClick,
                    onToggleStream = onToggleStream,
                    onModActions = onModActions,
                    onToggleFullscreen = onToggleFullscreen,
                    onToggleTheater = onToggleTheater,
                    onToggleTTS = onToggleTTS,
                    onToggleInput = onToggleInput,
                    onDebugInfoClick = onDebugInfoClick,
                    onSend = onSend,
                    isRepeatedSendEnabled = isRepeatedSendEnabled,
                    onRepeatedSendChange = onRepeatedSendChange,
                )
            }
        }
    }
}

@Suppress("MultipleEmitters")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EndAlignedActionGroup(
    allActions: ImmutableList<InputAction>,
    visibleActions: ImmutableList<InputAction>,
    iconSize: Dp,
    showQuickActions: Boolean,
    showSendButton: Boolean,
    tourState: TourOverlayState,
    quickActionsExpanded: Boolean,
    canSend: Boolean,
    enabled: Boolean,
    hasLastMessage: Boolean,
    isStreamActive: Boolean,
    isAudioOnly: Boolean,
    isFullscreen: Boolean,
    isTTSEnabled: Boolean,
    isTheaterMode: Boolean,
    onOverflowExpandedChange: (Boolean) -> Unit,
    onNewWhisper: (() -> Unit)?,
    onSearchClick: () -> Unit,
    onLastMessageClick: () -> Unit,
    onLastMessageLongClick: () -> Unit,
    onToggleStream: () -> Unit,
    onModActions: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleTheater: () -> Unit,
    onToggleTTS: () -> Unit,
    onToggleInput: () -> Unit,
    onSend: () -> Unit,
    onDebugInfoClick: () -> Unit = {},
    isRepeatedSendEnabled: Boolean = false,
    onRepeatedSendChange: (Boolean) -> Unit = {},
) {
    if (showQuickActions) {
        OverflowButton(
            quickActionsExpanded = quickActionsExpanded,
            tourState = tourState,
            onOverflowExpandedChange = onOverflowExpandedChange,
            modifier = Modifier.size(iconSize),
        )
    }

    // New Whisper Button (only on whisper tab)
    if (onNewWhisper != null) {
        IconButton(
            onClick = onNewWhisper,
            modifier = Modifier.size(iconSize),
        ) {
            Icon(
                imageVector = Icons.Default.AddComment,
                contentDescription = stringResource(R.string.whisper_new),
            )
        }
    }

    // Configurable action icons with animated visibility
    OptionalTourTooltip(
        tooltipState = tourState.inputActionsTooltipState,
        text = stringResource(R.string.tour_input_actions),
        onAdvance = tourState.onAdvance,
        onSkip = tourState.onSkip,
        focusable = true,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            for (action in allActions) {
                AnimatedVisibility(
                    visible = action in visibleActions,
                    enter = expandHorizontally() + fadeIn(),
                    exit = shrinkHorizontally() + fadeOut(),
                ) {
                    InputActionButton(
                        action = action,
                        enabled = enabled,
                        hasLastMessage = hasLastMessage,
                        isStreamActive = isStreamActive,
                        isAudioOnly = isAudioOnly,
                        isFullscreen = isFullscreen,
                        isTTSEnabled = isTTSEnabled,
                        isTheaterMode = isTheaterMode,
                        onSearchClick = onSearchClick,
                        onLastMessageClick = onLastMessageClick,
                        onLastMessageLongClick = onLastMessageLongClick,
                        onToggleStream = onToggleStream,
                        onModActions = onModActions,
                        onToggleFullscreen = onToggleFullscreen,
                        onToggleTheater = onToggleTheater,
                        onToggleTTS = onToggleTTS,
                        onToggleInput = onToggleInput,
                        onDebugInfoClick = onDebugInfoClick,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
        }
    }

    // Send Button (Right)
    if (showSendButton) {
        Spacer(modifier = Modifier.width(SEND_BUTTON_SPACING))
        SendButton(
            enabled = canSend,
            isRepeatedSendEnabled = isRepeatedSendEnabled,
            onSend = onSend,
            onRepeatedSendChange = onRepeatedSendChange,
            modifier = Modifier.size(SEND_BUTTON_SIZE),
        )
    }
}

@Composable
private fun ChatTextField(
    textFieldState: TextFieldState,
    enabled: Boolean,
    isDisconnected: Boolean,
    hint: String,
    characterCounter: StateFlow<CharacterCounterState>,
    showClearInputButton: Boolean,
    focusRequester: FocusRequester,
    textFieldColors: TextFieldColors,
    onKeyboardAction: (() -> Unit) -> Unit,
    onTabComplete: () -> Boolean,
    onFocusChange: (Boolean) -> Unit,
    onMultilineChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues? = null,
) {
    // Disabling the field drops its focus, a reconnect hands it back so typing continues where it stopped
    val isEnabled by rememberUpdatedState(enabled)
    val isDisabledByDisconnect by rememberUpdatedState(isDisconnected)
    var wasFocused by remember { mutableStateOf(false) }
    var restoreFocus by remember { mutableStateOf(false) }
    SideEffect(enabled) {
        if (enabled && restoreFocus) {
            restoreFocus = false
            focusRequester.requestFocus()
        }
    }
    LifecycleStartEffect(Unit) {
        onStopOrDispose { restoreFocus = false }
    }

    TextField(
        state = textFieldState,
        enabled = enabled,
        modifier =
            modifier
                .heightIn(min = INPUT_FIELD_MIN_HEIGHT)
                .focusRequester(focusRequester)
                .onFocusChanged { state ->
                    if (wasFocused && !state.isFocused && !isEnabled && isDisabledByDisconnect) {
                        restoreFocus = true
                    }
                    wasFocused = state.isFocused
                    onFocusChange(state.isFocused)
                }.onPreviewKeyEvent { event ->
                    val isEnter = event.key == Key.Enter || event.key == Key.NumPadEnter
                    when {
                        isEnter && !event.isShiftPressed -> {
                            if (event.type == KeyEventType.KeyUp) {
                                onKeyboardAction {}
                            }
                            true
                        }

                        // Hardware keyboard Tab completes the first suggestion, falls through when there is none
                        event.key == Key.Tab && !event.isShiftPressed && event.type == KeyEventType.KeyDown -> onTabComplete()

                        else -> false
                    }
                },
        contentPadding = contentPadding ?: TextFieldDefaults.contentPaddingWithLabel(top = 4.dp, bottom = 4.dp),
        label = { Text(hint) },
        suffix = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .height(IntrinsicSize.Min)
                        .offset(y = (-8).dp),
            ) {
                // Collected here so per-keystroke counter updates only invalidate the suffix
                val counterState by characterCounter.collectAsStateWithLifecycle()
                when (val counter = counterState) {
                    is CharacterCounterState.Hidden -> Unit

                    is CharacterCounterState.Visible -> {
                        Text(
                            text = counter.text,
                            color =
                                when {
                                    counter.isOverLimit -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                AnimatedVisibility(
                    visible = showClearInputButton && textFieldState.text.isNotEmpty(),
                    enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
                    exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.dialog_dismiss),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier =
                            Modifier
                                .padding(start = 4.dp)
                                .size(20.dp)
                                .clickable { textFieldState.clearText() },
                    )
                }
            }
        },
        colors = textFieldColors,
        shape = RoundedCornerShape(0.dp),
        lineLimits =
            TextFieldLineLimits.MultiLine(
                minHeightInLines = 1,
                maxHeightInLines = 5,
            ),
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Send,
            ),
        onKeyboardAction = onKeyboardAction,
        // Line count is known right away when the field comes back with text in it, e.g. after picture-in-picture
        onTextLayout = { getResult -> getResult()?.let { onMultilineChange(it.lineCount > 1) } },
    )
}

// Collects the per-second countdown on its own so only this text recomposes while it ticks
@Composable
private fun SendWaitTimer(
    reservedWidth: Dp = 0.dp,
    viewModel: SendWaitTimerViewModel = koinViewModel(),
) {
    val remainingTime = viewModel.remainingTime.collectAsStateWithLifecycle().value
    if (remainingTime != null) {
        Text(
            text = remainingTime,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            modifier = Modifier
                .hideIfTooNarrow(reservedWidth)
                .padding(horizontal = 4.dp),
        )
    }
}

private fun Modifier.hideIfTooNarrow(reservedWidth: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    when {
        placeable.width + reservedWidth.roundToPx() <= constraints.maxWidth -> layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        else -> layout(0, 0) {}
    }
}

@Composable
private fun EmoteKeyboardButton(
    isEmoteMenuOpen: Boolean,
    enabled: Boolean,
    focusRequester: FocusRequester,
    onEmoteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = {
            if (isEmoteMenuOpen) {
                focusRequester.requestFocus()
            }
            onEmoteClick()
        },
        enabled = enabled,
        modifier = modifier,
    ) {
        Icon(
            imageVector = if (isEmoteMenuOpen) Icons.Outlined.Keyboard else Icons.Outlined.EmojiEmotions,
            contentDescription =
                stringResource(
                    if (isEmoteMenuOpen) R.string.dialog_dismiss else R.string.emote_menu_hint,
                ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverflowButton(
    quickActionsExpanded: Boolean,
    tourState: TourOverlayState,
    onOverflowExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    OptionalTourTooltip(
        tooltipState = tourState.overflowMenuTooltipState,
        text = stringResource(R.string.tour_overflow_menu),
        onAdvance = tourState.onAdvance,
        onSkip = tourState.onSkip,
    ) {
        IconButton(
            onClick = {
                if (tourState.overflowMenuTooltipState != null) {
                    tourState.onAdvance?.invoke()
                } else {
                    onOverflowExpandedChange(!quickActionsExpanded)
                }
            },
            modifier = modifier,
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.more),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HelperTextRow(helperText: HelperText) {
    AnimatedVisibility(
        visible = !helperText.isEmpty,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        ExpandableHelperText(
            helperText = rememberWhileOpen(isOpen = !helperText.isEmpty, value = helperText),
            modifier =
                Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 4.dp),
        )
    }
}

@Composable
internal fun ExpandableHelperText(
    helperText: HelperText,
    modifier: Modifier = Modifier,
) {
    val resolvedRoomState = helperText.roomStateParts.map { it.resolve() }
    val roomStateText = resolvedRoomState.joinToString(separator = ", ")
    val streamInfo = helperText.streamInfo
    val fullText = listOfNotNull(roomStateText.ifEmpty { null }, streamInfo?.full).joinToString(separator = " - ")
    val shortText = listOfNotNull(roomStateText.ifEmpty { null }, streamInfo?.short).joinToString(separator = " - ")
    val compactText =
        compactHelperText(
            roomStateParts = resolvedRoomState,
            streamInfo = streamInfo?.compact,
            viewersDescription = stringResource(R.string.stream_info_viewers),
            uptimeDescription = stringResource(R.string.stream_info_uptime),
        )
    val style = MaterialTheme.typography.labelSmall

    when {
        helperText.isCompact -> {
            Text(
                text = compactText,
                style = style,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                inlineContent = StreamInfoInlineContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier.fillMaxWidth(),
            )
        }

        else -> {
            TwoLineExpandableHelperText(
                roomStateText = roomStateText,
                streamInfoText = streamInfo?.full,
                fullText = fullText,
                shortText = shortText,
                compactText = compactText,
                style = style,
                modifier = modifier,
            )
        }
    }
}

private enum class HelperTextLevel {
    Full,
    Short,
    Compact,
}

private const val VIEWERS_ICON_ID = "viewers"
private const val UPTIME_ICON_ID = "uptime"
private const val COMPACT_SEPARATOR = " · "
private const val NARROW_SPACE = "\u202F"

private val StreamInfoInlineContent =
    mapOf(
        VIEWERS_ICON_ID to streamInfoIcon(Icons.Outlined.PersonOutline),
        UPTIME_ICON_ID to streamInfoIcon(Icons.Outlined.Schedule),
    )

private fun streamInfoIcon(icon: ImageVector): InlineTextContent = InlineTextContent(
    placeholder = Placeholder(width = 1.em, height = 1.em, placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter),
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxSize(),
    )
}

private fun compactHelperText(
    roomStateParts: List<String>,
    streamInfo: CompactStreamData?,
    viewersDescription: String,
    uptimeDescription: String,
): AnnotatedString = buildAnnotatedString {
    append(roomStateParts.joinToString(separator = COMPACT_SEPARATOR))
    streamInfo?.let { info ->
        if (length > 0) {
            append(COMPACT_SEPARATOR)
        }
        appendInlineContent(VIEWERS_ICON_ID, viewersDescription)
        append(NARROW_SPACE)
        append(info.viewerCount.toString())
        info.category?.let { category ->
            append(COMPACT_SEPARATOR)
            append(category)
        }
        append(COMPACT_SEPARATOR)
        appendInlineContent(UPTIME_ICON_ID, uptimeDescription)
        append(NARROW_SPACE)
        append(info.uptime)
    }
}

// Shows the longest text that fits on one line, a shortened one expands to the full text on two lines on tap
@Composable
private fun TwoLineExpandableHelperText(
    roomStateText: String,
    streamInfoText: String?,
    fullText: String,
    shortText: String,
    compactText: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth(),
    ) {
        val maxWidthPx = with(density) { maxWidth.roundToPx() }
        val level =
            remember(fullText, shortText, style, maxWidthPx) {
                when {
                    textMeasurer.measure(fullText, style).size.width <= maxWidthPx -> HelperTextLevel.Full
                    textMeasurer.measure(shortText, style).size.width <= maxWidthPx -> HelperTextLevel.Short
                    else -> HelperTextLevel.Compact
                }
            }
        val canExpand = level != HelperTextLevel.Full && streamInfoText != null && roomStateText.isNotEmpty()
        val showTwoLines = expanded && canExpand
        val contentModifier =
            when {
                canExpand -> Modifier.clickable { expanded = !expanded }
                else -> Modifier
            }
        Box(modifier = contentModifier.fillMaxWidth().animateContentSize()) {
            when {
                showTwoLines -> {
                    Column {
                        Text(
                            text = roomStateText,
                            style = style,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = streamInfoText,
                            style = style,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                else -> {
                    Text(
                        text =
                            when (level) {
                                HelperTextLevel.Full -> AnnotatedString(fullText)
                                HelperTextLevel.Short -> AnnotatedString(shortText)
                                HelperTextLevel.Compact -> compactText
                            },
                        style = style,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        inlineContent = StreamInfoInlineContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
