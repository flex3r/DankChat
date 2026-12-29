package com.flxrs.dankchat.ui.chat

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import com.composeunstyled.UnstyledScrollArea
import com.composeunstyled.UnstyledThumb
import com.composeunstyled.UnstyledVerticalScrollbar
import com.composeunstyled.rememberScrollAreaState
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.preferences.appearance.FabAnchor
import com.flxrs.dankchat.preferences.appearance.InputAction
import com.flxrs.dankchat.ui.chat.emote.EmoteSheetData
import com.flxrs.dankchat.ui.chat.emote.LocalChatPageVisible
import com.flxrs.dankchat.ui.chat.messages.AutomodMessageComposable
import com.flxrs.dankchat.ui.chat.messages.DateSeparatorComposable
import com.flxrs.dankchat.ui.chat.messages.ModerationMessageComposable
import com.flxrs.dankchat.ui.chat.messages.NoticeMessageComposable
import com.flxrs.dankchat.ui.chat.messages.PointRedemptionMessageComposable
import com.flxrs.dankchat.ui.chat.messages.PrivMessageComposable
import com.flxrs.dankchat.ui.chat.messages.SystemMessageComposable
import com.flxrs.dankchat.ui.chat.messages.UserNoticeMessageComposable
import com.flxrs.dankchat.ui.chat.messages.WhisperMessageComposable
import com.flxrs.dankchat.ui.main.TheaterChatModeIcon
import com.flxrs.dankchat.ui.main.input.InputActionMenuItem
import com.flxrs.dankchat.ui.main.input.InputActionsState
import com.flxrs.dankchat.ui.main.input.TourTooltip
import com.flxrs.dankchat.ui.main.input.fabMenuItems
import com.flxrs.dankchat.utils.compose.predictiveBackScale
import com.flxrs.dankchat.utils.compose.rememberWhileOpen
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

data class ChatScreenCallbacks(
    val onUserClick: (userId: String?, userName: String, displayName: String, channel: String?, badges: List<BadgeUi>, isLongPress: Boolean) -> Unit,
    val onMessageLongClick: (messageId: String, channel: String?, fullMessage: String) -> Unit,
    val onWhisperLongClick: (messageId: String, fullMessage: String, replyTarget: UserName) -> Unit = { messageId, fullMessage, _ ->
        onMessageLongClick(messageId, null, fullMessage)
    },
    val onEmoteClick: (emotes: List<EmoteSheetData>) -> Unit = {},
    val onReplyClick: (rootMessageId: String, replyName: UserName) -> Unit = { _, _ -> },
    val onMessageTap: ((MessageTapContext) -> Unit)? = null,
    val onWhisperReply: ((userName: UserName) -> Unit)? = null,
    val onAutomodAllow: (heldMessageId: String, channel: UserName) -> Unit = { _, _ -> },
    val onAutomodDeny: (heldMessageId: String, channel: UserName) -> Unit = { _, _ -> },
    val onAutomodBanUser: (messageId: String, channel: String?, fullMessage: String) -> Unit = { _, _, _ -> },
)

@Composable
fun ChatScreen(
    messages: ImmutableList<ChatMessageUiState>,
    fontSize: Float,
    callbacks: ChatScreenCallbacks,
    scrollState: ChatScrollState,
    modifier: Modifier = Modifier,
    scrollModifier: Modifier = Modifier,
    showChannelPrefix: Boolean = false,
    animateGifs: Boolean = true,
    showInput: Boolean = true,
    isFullscreen: Boolean = false,
    fullscreenButtonOpacity: Float = 0.75f,
    requireFullscreenExitConfirmation: Boolean = false,
    fabAnchor: FabAnchor = FabAnchor.TopEnd,
    fabOffsetXFraction: Float = 0f,
    fabOffsetYFraction: Float = 0f,
    onFabPositionChange: (FabAnchor, Float, Float) -> Unit = { _, _, _ -> },
    onFabDragChange: (Boolean) -> Unit = {},
    onShowInput: () -> Unit = {},
    onExitFullscreen: () -> Unit = {},
    fabMenuCallbacks: FabMenuCallbacks? = null,
    showTheaterChatModeFab: Boolean = false,
    isTheaterChatDocked: Boolean = false,
    onToggleTheaterChatMode: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
    onScrollToBottom: () -> Unit = {},
    onScrollDirectionChange: (isScrollingUp: Boolean) -> Unit = {},
    scrollToMessageId: String? = null,
    onScrollToMessageHandle: () -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.background,
    showFabs: Boolean = true,
    recoveryFabTooltipState: TooltipState? = null,
    onTourAdvance: (() -> Unit)? = null,
    onTourSkip: (() -> Unit)? = null,
) {
    val listState = scrollState.listState

    // Laying out an empty list resets the scroll position, so the list has to wait until the messages are loaded
    var hasLoadedMessages by remember(listState) { mutableStateOf(false) }
    val hasMessages = messages.isNotEmpty()
    SideEffect(hasMessages) {
        if (hasMessages) {
            hasLoadedMessages = true
        }
    }

    // Detect if we're showing the newest messages (with reverseLayout, index 0 = newest).
    // Require zero scroll offset so items scrolled into the bottom content padding
    // (behind the input bar) don't count as "at bottom".
    val isAtBottom by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset == 0
        }
    }

    // Disable auto-scroll when user scrolls up.
    // A list state shown in a previous layout keeps its last scroll direction, so only scrolls seen here count.
    var hasScrolledHere by remember(listState) { mutableStateOf(false) }
    SideEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            hasScrolledHere = true
        }
        if (!hasScrolledHere) {
            return@SideEffect
        }
        if (listState.lastScrolledForward && scrollState.shouldAutoScroll) {
            scrollState.shouldAutoScroll = false
        }
        onScrollDirectionChange(listState.lastScrolledForward)
    }

    // Auto-scroll when new messages arrive or when re-enabled, keyed on the newest message id
    // so emissions that only rewrite or prepend messages don't restart the effect
    LaunchedEffect(scrollState.shouldAutoScroll, messages.lastOrNull()?.id) {
        if (scrollState.shouldAutoScroll) {
            listState.scrollToItem(0)
        }
    }

    val reversedMessages = messages.asReversed()
    val currentReversedMessages by rememberUpdatedState(reversedMessages)

    // A jump target can be missing from a list that is still loading or that was frozen while the page was offscreen.
    // It is kept until the list contains it and given up shortly after there are messages to search.
    val currentOnScrollToMessageHandle by rememberUpdatedState(onScrollToMessageHandle)
    var settlingMessageId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(scrollToMessageId) {
        val targetId = scrollToMessageId ?: return@LaunchedEffect
        snapshotFlow { currentReversedMessages.isNotEmpty() }.first { it }
        val index = withTimeoutOrNull(JUMP_TARGET_TIMEOUT) {
            snapshotFlow { currentReversedMessages.indexOfFirst { it.id == targetId } }.first { it >= 0 }
        }
        if (index != null) {
            scrollState.shouldAutoScroll = false
            listState.scrollToCentered(index)
            settlingMessageId = targetId
        }
        currentOnScrollToMessageHandle()
    }

    // A jump that starts a reply opens the keyboard, which shrinks the reversed list from the bottom and pushes the
    // message up. It is centered again while the visible area settles, unless the user drags the list meanwhile.
    LaunchedEffect(settlingMessageId) {
        val targetId = settlingMessageId ?: return@LaunchedEffect
        withTimeoutOrNull(JUMP_SETTLE_WINDOW) {
            merge(
                snapshotFlow { listState.layoutInfo.visibleLength() }.drop(1).map { true },
                listState.interactionSource.interactions
                    .filterIsInstance<DragInteraction.Start>()
                    .map { false },
            ).takeWhile { it }
                .collect {
                    val index = currentReversedMessages.indexOfFirst { message -> message.id == targetId }
                    if (index >= 0) {
                        listState.scrollToCentered(index)
                    }
                }
        }
        settlingMessageId = null
    }

    // Resting at the newest messages turns auto-scroll back on, also when a jump, a resize or a shorter list ends up there.
    // Pages out of view leave the shared toolbar alone.
    val currentOnScrollToBottom by rememberUpdatedState(onScrollToBottom)
    val isPageVisible by rememberUpdatedState(LocalChatPageVisible.current)
    LaunchedEffect(listState, scrollState) {
        snapshotFlow { isAtBottom && !listState.isScrollInProgress && settlingMessageId == null }
            .filter { it && !scrollState.shouldAutoScroll }
            .collect {
                scrollState.shouldAutoScroll = true
                if (isPageVisible) {
                    currentOnScrollToBottom()
                }
            }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = containerColor,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasMessages || hasLoadedMessages) {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    contentPadding = PaddingValues(
                        top = contentPadding.calculateTopPadding() + MESSAGE_GAP,
                        bottom = contentPadding.calculateBottomPadding() + MESSAGE_GAP,
                    ),
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .then(scrollModifier),
                ) {
                    itemsIndexed(
                        items = reversedMessages,
                        key = { _, message -> message.id },
                        contentType = { _, message ->
                            when (message) {
                                is ChatMessageUiState.SystemMessageUi -> "system"
                                is ChatMessageUiState.NoticeMessageUi -> "notice"
                                is ChatMessageUiState.UserNoticeMessageUi -> "usernotice"
                                is ChatMessageUiState.ModerationMessageUi -> "moderation"
                                is ChatMessageUiState.AutomodMessageUi -> "automod"
                                is ChatMessageUiState.PrivMessageUi -> "privmsg"
                                is ChatMessageUiState.WhisperMessageUi -> "whisper"
                                is ChatMessageUiState.PointRedemptionMessageUi -> "redemption"
                                is ChatMessageUiState.DateSeparatorUi -> "datesep"
                            }
                        },
                    ) { _, message ->
                        Box {
                            ChatMessageItem(
                                message = message,
                                highlightShape = message.toHighlightShape(),
                                fontSize = fontSize,
                                showChannelPrefix = showChannelPrefix,
                                animateGifs = animateGifs,
                                callbacks = callbacks,
                            )

                            if (message.showDividerBelow) {
                                val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                HorizontalDivider(
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    color = dividerColor,
                                )
                            }
                        }
                    }
                }
            }

            // FABs at bottom-end with coordinated position animation
            if (showFabs) {
                // Auto-scroll stays off while a jump settles, even at the newest messages
                val showScrollFab = !scrollState.shouldAutoScroll && !isAtBottom && messages.isNotEmpty()
                // Scaffold padding already animates with input show/hide; extra spring would double up.
                val fabBottomPadding = contentPadding.calculateBottomPadding()
                val recoveryBottomPadding by animateDpAsState(
                    targetValue = if (showScrollFab) 56.dp + 12.dp else 0.dp,
                    label = "recoveryBottomPadding",
                )

                // Dismiss scrim + back handler when fab menu is open
                if (fabMenuCallbacks?.menuExpanded == true) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                ) {
                                    fabMenuCallbacks.onMenuExpandedChange(false)
                                },
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp + fabBottomPadding),
                ) {
                    AnimatedVisibility(
                        visible = showScrollFab,
                        enter = scaleIn() + fadeIn(),
                        exit = scaleOut() + fadeOut(),
                    ) {
                        FloatingActionButton(
                            onClick = {
                                scrollState.shouldAutoScroll = true
                                onScrollDirectionChange(false)
                                onScrollToBottom()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Scroll to bottom",
                            )
                        }
                    }
                }
                FabCluster(
                    anchor = fabAnchor,
                    offsetXFraction = fabOffsetXFraction,
                    offsetYFraction = fabOffsetYFraction,
                    onPositionChange = onFabPositionChange,
                    onDragChange = onFabDragChange,
                    topSystemInset = contentPadding.calculateTopPadding(),
                    bottomSystemInset = fabBottomPadding,
                    stackOffsetAtBottomEnd = { recoveryBottomPadding },
                    dragEnabled = recoveryFabTooltipState == null,
                ) { dragModifier, isDragging ->
                    RecoveryFabs(
                        isFullscreen = isFullscreen,
                        showInput = showInput,
                        isDragging = isDragging,
                        fullscreenButtonOpacity = fullscreenButtonOpacity,
                        requireConfirmation = requireFullscreenExitConfirmation,
                        onShowInput = onShowInput,
                        onExitFullscreen = onExitFullscreen,
                        fabMenuCallbacks = fabMenuCallbacks,
                        showTheaterChatModeFab = showTheaterChatModeFab,
                        isTheaterChatDocked = isTheaterChatDocked,
                        onToggleTheaterChatMode = onToggleTheaterChatMode,
                        recoveryFabTooltipState = recoveryFabTooltipState,
                        onTourAdvance = {
                            onTourAdvance?.invoke()
                            onShowInput()
                        },
                        onTourSkip = {
                            onTourSkip?.invoke()
                            onShowInput()
                        },
                        dragModifier = dragModifier,
                    )
                }
            }
        }
    }
}

@Immutable
data class FabMenuCallbacks(
    val onAction: (InputAction) -> Unit,
    val onAudioOnly: () -> Unit,
    val actionState: InputActionsState,
    val pinnedActions: ImmutableList<InputAction>,
    val menuExpanded: Boolean,
    val onMenuExpandedChange: (Boolean) -> Unit,
)

@Composable
private fun RecoveryFabs(
    isFullscreen: Boolean,
    showInput: Boolean,
    fullscreenButtonOpacity: Float,
    onShowInput: () -> Unit,
    onExitFullscreen: () -> Unit,
    fabMenuCallbacks: FabMenuCallbacks?,
    showTheaterChatModeFab: Boolean,
    isTheaterChatDocked: Boolean,
    onToggleTheaterChatMode: () -> Unit,
    modifier: Modifier = Modifier,
    dragModifier: Modifier = Modifier,
    isDragging: Boolean = false,
    requireConfirmation: Boolean = false,
    recoveryFabTooltipState: TooltipState? = null,
    onTourAdvance: (() -> Unit)? = null,
    onTourSkip: (() -> Unit)? = null,
) {
    val visible = isFullscreen || !showInput
    val menuExpanded = fabMenuCallbacks?.menuExpanded == true
    val onMenuExpandedChange: (Boolean) -> Unit = { fabMenuCallbacks?.onMenuExpandedChange?.invoke(it) }
    val dragElevation = if (isDragging) 12.dp else 0.dp
    val idleContainer = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = fullscreenButtonOpacity)
    val dragContainer = MaterialTheme.colorScheme.primary
    val idleContent = MaterialTheme.colorScheme.onSecondaryContainer
    val dragContent = MaterialTheme.colorScheme.onPrimary
    val animatedContainer by animateColorAsState(
        targetValue = if (isDragging) dragContainer else idleContainer,
        animationSpec = tween(150),
        label = "fabDragContainer",
    )
    val animatedContent by animateColorAsState(
        targetValue = if (isDragging) dragContent else idleContent,
        animationSpec = tween(150),
        label = "fabDragContent",
    )
    val isTourHighlighted = recoveryFabTooltipState != null

    var confirmPending by remember { mutableStateOf(false) }
    SideEffect(isFullscreen, requireConfirmation) {
        if (!isFullscreen || !requireConfirmation) confirmPending = false
    }
    LaunchedEffect(confirmPending) {
        if (confirmPending) {
            delay(3000)
            confirmPending = false
        }
    }

    val showInputLabel = stringResource(R.string.menu_show_input)
    val showInputFab: @Composable () -> Unit = {
        FloatingChatButton(
            onClick = {
                onMenuExpandedChange(false)
                // The tour callback shows the input as well
                when {
                    isTourHighlighted && onTourAdvance != null -> onTourAdvance()
                    else -> onShowInput()
                }
            },
            containerColor = when {
                isTourHighlighted -> MaterialTheme.colorScheme.secondaryContainer
                else -> animatedContainer
            },
            contentColor = animatedContent,
            elevation = dragElevation,
            border = when {
                isTourHighlighted -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                else -> null
            },
        ) {
            Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = showInputLabel,
            )
        }
    }

    val exitFullscreenLabel = stringResource(R.string.menu_exit_fullscreen)
    val commitExitFullscreen: () -> Unit = {
        confirmPending = false
        onMenuExpandedChange(false)
        onExitFullscreen()
    }
    val exitFullscreenFab: @Composable () -> Unit = {
        AnimatedContent(
            targetState = confirmPending,
            transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
            label = "ExitFullscreenFabConfirm",
        ) { pending ->
            when {
                pending -> FilledTonalButton(
                    onClick = commitExitFullscreen,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = animatedContainer, contentColor = animatedContent),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight, hasStartIcon = true),
                ) {
                    Icon(
                        imageVector = Icons.Default.FullscreenExit,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.SmallIconSize),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(exitFullscreenLabel)
                }

                else -> FloatingChatButton(
                    onClick = {
                        when {
                            requireConfirmation -> confirmPending = true
                            else -> commitExitFullscreen()
                        }
                    },
                    containerColor = animatedContainer,
                    contentColor = animatedContent,
                    elevation = dragElevation,
                ) {
                    Icon(
                        imageVector = Icons.Default.FullscreenExit,
                        contentDescription = exitFullscreenLabel,
                    )
                }
            }
        }
    }

    if (recoveryFabTooltipState != null) {
        TooltipBox(
            positionProvider = rememberVerticalTooltipPositionProvider(spacing = 8.dp),
            tooltip = {
                TourTooltip(
                    text = stringResource(R.string.tour_recovery_fab),
                    onAction = { onTourAdvance?.invoke() },
                    onSkip = { onTourSkip?.invoke() },
                    isLast = true,
                    showCaret = false,
                )
            },
            state = recoveryFabTooltipState,
            onDismissRequest = {},
            hasAction = true,
            modifier = modifier,
        ) {
            AnimatedVisibility(
                visible = !showInput,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                showInputFab()
            }
        }
    } else {
        EnterOnlyVisibility(
            visible = visible,
            enter = scaleIn() + fadeIn(),
            modifier = modifier,
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                // Chip expansion changes cluster size; disable drag to keep origin math correct.
                modifier = if (confirmPending) Modifier else dragModifier,
            ) {
                if (!showInput && fabMenuCallbacks != null) {
                    val menuItems = fabMenuCallbacks.actionState.fabMenuItems(fabMenuCallbacks.pinnedActions)
                    // Audio only lives in the menu too, so an active stream always gives it an entry
                    val hasMenuEntries = menuItems.isNotEmpty() || fabMenuCallbacks.actionState.isStreamActive
                    SideEffect(hasMenuEntries) {
                        if (!hasMenuEntries) {
                            onMenuExpandedChange(false)
                        }
                    }
                    if (hasMenuEntries) {
                        FabMenuToggle(
                            fabMenuCallbacks = fabMenuCallbacks,
                            menuItems = menuItems,
                            menuExpanded = menuExpanded,
                            onMenuExpandedChange = onMenuExpandedChange,
                            containerColor = animatedContainer,
                            contentColor = animatedContent,
                            dragElevation = dragElevation,
                            // The expanded menu takes whatever height the other buttons leave and scrolls the rest
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
                if (!showInput && showTheaterChatModeFab) {
                    FloatingChatButton(
                        onClick = onToggleTheaterChatMode,
                        containerColor = animatedContainer,
                        contentColor = animatedContent,
                        elevation = dragElevation,
                    ) {
                        TheaterChatModeIcon(isDocked = isTheaterChatDocked)
                    }
                }
                EnterOnlyVisibility(
                    visible = !showInput,
                    enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                ) {
                    showInputFab()
                }
                EnterOnlyVisibility(
                    visible = isFullscreen,
                    enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                ) {
                    exitFullscreenFab()
                }
            }
        }
    }
}

@Composable
private fun FloatingChatButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    elevation: Dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 8.dp else 20.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "floatingButtonCorner",
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = elevation,
        border = border,
        interactionSource = interactionSource,
        modifier = Modifier.semantics { role = Role.Button },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(40.dp),
        ) {
            content()
        }
    }
}

/**
 * Animates in, but leaves in the same frame the state changes. The toolbar, input and insets change at once,
 * a lingering button would visibly jump with them.
 */
@Composable
private fun EnterOnlyVisibility(
    visible: Boolean,
    enter: EnterTransition,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (visible) {
        val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = visibleState,
            enter = enter,
            exit = ExitTransition.None,
            modifier = modifier,
        ) {
            content()
        }
    }
}

@Composable
private fun FabMenuToggle(
    fabMenuCallbacks: FabMenuCallbacks,
    menuItems: ImmutableList<InputActionMenuItem>,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    dragElevation: Dp = 0.dp,
) {
    val shownActionState = rememberWhileOpen(isOpen = menuExpanded, value = fabMenuCallbacks.actionState)
    val shownMenuItems = rememberWhileOpen(isOpen = menuExpanded, value = menuItems)
    AnimatedContent(
        targetState = menuExpanded,
        transitionSpec = {
            (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut())
        },
        label = "FabMenuToggle",
        modifier = modifier,
    ) { expanded ->
        when {
            expanded -> {
                var backProgress by remember { mutableFloatStateOf(0f) }
                PredictiveBackHandler { progress ->
                    try {
                        progress.collect { event ->
                            backProgress = event.progress
                        }
                        onMenuExpandedChange(false)
                    } catch (_: Exception) {
                        backProgress = 0f
                    }
                }
                FabActionsMenu(
                    actionState = shownActionState,
                    menuItems = shownMenuItems,
                    onAction = fabMenuCallbacks.onAction,
                    onAudioOnly = fabMenuCallbacks.onAudioOnly,
                    onDismiss = { onMenuExpandedChange(false) },
                    modifier = Modifier.predictiveBackScale(backProgress),
                )
            }

            else -> {
                FloatingChatButton(
                    onClick = { onMenuExpandedChange(true) },
                    containerColor = containerColor,
                    contentColor = contentColor,
                    elevation = dragElevation,
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.more),
                    )
                }
            }
        }
    }
}

@Composable
private fun FabActionsMenu(
    actionState: InputActionsState,
    menuItems: ImmutableList<InputActionMenuItem>,
    onAction: (InputAction) -> Unit,
    onAudioOnly: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val windowHeight =
        with(density) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        }
    val menuMaxHeight = windowHeight * 0.35f
    val scrollState = rememberScrollState()
    var itemHeightPx by remember { mutableIntStateOf(0) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 4.dp,
        modifier = modifier.heightIn(max = menuMaxHeight),
    ) {
        UnstyledScrollArea(state = rememberScrollAreaState(scrollState)) {
            Column(
                modifier =
                    Modifier
                        .width(IntrinsicSize.Max)
                        .verticalScroll(scrollState),
            ) {
                menuItems.forEachIndexed { index, item ->
                    val measureModifier = if (index == 0) {
                        Modifier.onSizeChanged { itemHeightPx = it.height }
                    } else {
                        Modifier
                    }

                    DropdownMenuItem(
                        text = { Text(stringResource(item.labelRes)) },
                        onClick = {
                            onAction(item.action)
                            onDismiss()
                        },
                        enabled = item.enabled,
                        modifier = measureModifier,
                        leadingIcon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                            )
                        },
                    )
                }

                if (actionState.isStreamActive) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (actionState.isAudioOnly) R.string.menu_exit_audio_only else R.string.menu_audio_only,
                                ),
                            )
                        },
                        onClick = {
                            onAudioOnly()
                            onDismiss()
                        },
                        enabled = actionState.enabled,
                        leadingIcon = {
                            Icon(
                                imageVector = if (actionState.isAudioOnly) Icons.Default.Videocam else Icons.Default.Headphones,
                                contentDescription = null,
                            )
                        },
                    )
                }
            }
            if (scrollState.maxValue > itemHeightPx) {
                UnstyledVerticalScrollbar(
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .fillMaxHeight()
                            .width(3.dp)
                            .padding(vertical = 2.dp),
                ) {
                    UnstyledThumb(
                        modifier = Modifier.background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                            RoundedCornerShape(100),
                        ),
                        enabled = false,
                    )
                }
            }
        }
    }
}

private val MESSAGE_GAP = 4.dp
private val JUMP_TARGET_TIMEOUT = 2.seconds
private val JUMP_SETTLE_WINDOW = 1.seconds
private val HIGHLIGHT_CORNER_RADIUS = 6.dp

private fun ChatMessageUiState.toHighlightShape(): Shape {
    if (!isHighlighted) return RectangleShape
    val top = if (roundedTopCorners) HIGHLIGHT_CORNER_RADIUS else 0.dp
    val bottom = if (roundedBottomCorners) HIGHLIGHT_CORNER_RADIUS else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/**
 * Renders a single chat message based on its type
 */

@Composable
private fun ChatMessageItem(
    message: ChatMessageUiState,
    highlightShape: Shape,
    fontSize: Float,
    showChannelPrefix: Boolean,
    animateGifs: Boolean,
    callbacks: ChatScreenCallbacks,
) {
    when (message) {
        is ChatMessageUiState.SystemMessageUi -> {
            SystemMessageComposable(
                message = message,
                fontSize = fontSize,
            )
        }

        is ChatMessageUiState.NoticeMessageUi -> {
            NoticeMessageComposable(
                message = message,
                fontSize = fontSize,
            )
        }

        is ChatMessageUiState.UserNoticeMessageUi -> {
            UserNoticeMessageComposable(
                message = message,
                highlightShape = highlightShape,
                fontSize = fontSize,
                onUserClick = callbacks.onUserClick,
                onMessageLongClick = callbacks.onMessageLongClick,
            )
        }

        is ChatMessageUiState.ModerationMessageUi -> {
            ModerationMessageComposable(
                message = message,
                fontSize = fontSize,
                onUserClick = callbacks.onUserClick,
                showChannelPrefix = showChannelPrefix,
            )
        }

        is ChatMessageUiState.AutomodMessageUi -> {
            AutomodMessageComposable(
                message = message,
                fontSize = fontSize,
                onAllow = callbacks.onAutomodAllow,
                onDeny = callbacks.onAutomodDeny,
                onMessageLongClick = {
                    callbacks.onMessageLongClick(message.id, message.channel.value, message.messageText.orEmpty())
                },
                onBanUser = {
                    callbacks.onAutomodBanUser(message.id, message.channel.value, message.messageText.orEmpty())
                },
            )
        }

        is ChatMessageUiState.PrivMessageUi -> {
            PrivMessageComposable(
                message = message,
                highlightShape = highlightShape,
                fontSize = fontSize,
                showChannelPrefix = showChannelPrefix,
                animateGifs = animateGifs,
                onUserClick = callbacks.onUserClick,
                onMessageLongClick = callbacks.onMessageLongClick,
                onEmoteClick = callbacks.onEmoteClick,
                onReplyClick = callbacks.onReplyClick,
                onTap = callbacks.onMessageTap?.let { onTap ->
                    { onTap(message.toMessageTapContext()) }
                },
            )
        }

        is ChatMessageUiState.PointRedemptionMessageUi -> {
            PointRedemptionMessageComposable(
                message = message,
                highlightShape = highlightShape,
                fontSize = fontSize,
            )
        }

        is ChatMessageUiState.DateSeparatorUi -> {
            DateSeparatorComposable(
                message = message,
                fontSize = fontSize,
            )
        }

        is ChatMessageUiState.WhisperMessageUi -> {
            WhisperMessageComposable(
                message = message,
                fontSize = fontSize,
                onUserClick = { userId, userName, displayName, badges, isLongPress ->
                    callbacks.onUserClick(userId, userName, displayName, null, badges, isLongPress)
                },
                onMessageLongClick = { messageId, fullMessage ->
                    callbacks.onWhisperLongClick(messageId, fullMessage, message.replyTargetName)
                },
                onEmoteClick = callbacks.onEmoteClick,
                onWhisperReply = callbacks.onWhisperReply,
                onTap = callbacks.onMessageTap?.let { onTap ->
                    { onTap(message.toMessageTapContext()) }
                },
            )
        }
    }
}

/** Below the anchor in the upper half of the window, above it in the lower half, so it never covers the toolbar. */
@Composable
private fun rememberVerticalTooltipPositionProvider(spacing: Dp): PopupPositionProvider {
    val spacingPx = with(LocalDensity.current) { spacing.roundToPx() }
    return remember(spacingPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val x = anchorBounds.center.x - popupContentSize.width / 2
                val y = when {
                    anchorBounds.center.y < windowSize.height / 2 -> anchorBounds.bottom + spacingPx
                    else -> anchorBounds.top - popupContentSize.height - spacingPx
                }
                return IntOffset(
                    x = x.coerceIn(0, maxOf(0, windowSize.width - popupContentSize.width)),
                    y = y.coerceIn(0, maxOf(0, windowSize.height - popupContentSize.height)),
                )
            }
        }
    }
}

/**
 * Scrolls so that [index] is vertically centered in the usable viewport area, the band between the content
 * paddings that the toolbar and the input cover. Item offsets count from the content start in scroll direction,
 * which is the bottom of the reversed chat list.
 *
 * Works in two instant steps that coalesce into a single visual frame:
 * 1. [scrollToItem] ensures the target item is laid out and measurable.
 * 2. Reads the item's actual position, computes the delta needed to center it,
 *    and applies the correction via [scroll].
 */
private suspend fun LazyListState.scrollToCentered(index: Int) {
    scrollToItem(index)

    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val itemCenter = itemInfo.offset + itemInfo.size / 2

    scroll { scrollBy((itemCenter - layoutInfo.visibleLength() / 2).toFloat()) }
}

private fun LazyListLayoutInfo.visibleLength(): Int = viewportSize.height - beforeContentPadding - afterContentPadding
