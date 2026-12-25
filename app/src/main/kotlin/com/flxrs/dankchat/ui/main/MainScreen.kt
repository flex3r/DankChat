package com.flxrs.dankchat.ui.main

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.takeOrElse
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.preferences.DankChatPreferenceStore
import com.flxrs.dankchat.preferences.appearance.InputAction
import com.flxrs.dankchat.ui.chat.ChannelViewModelStores
import com.flxrs.dankchat.ui.chat.ChatScrollStates
import com.flxrs.dankchat.ui.chat.FabMenuCallbacks
import com.flxrs.dankchat.ui.chat.PinnedMessageUiState
import com.flxrs.dankchat.ui.chat.PinnedMessageViewModel
import com.flxrs.dankchat.ui.chat.ScrollDirectionTracker
import com.flxrs.dankchat.ui.chat.emote.EmoteAnimationCoordinator
import com.flxrs.dankchat.ui.chat.emote.EmoteInfoViewModel
import com.flxrs.dankchat.ui.chat.emote.LocalEmoteAnimationCoordinator
import com.flxrs.dankchat.ui.chat.history.HistoryChannel
import com.flxrs.dankchat.ui.chat.mention.MentionViewModel
import com.flxrs.dankchat.ui.chat.message.MessageOptionsViewModel
import com.flxrs.dankchat.ui.chat.user.UserPopupViewModel
import com.flxrs.dankchat.ui.main.channel.ChannelManagementViewModel
import com.flxrs.dankchat.ui.main.channel.ChannelPagerUiState
import com.flxrs.dankchat.ui.main.channel.ChannelPagerViewModel
import com.flxrs.dankchat.ui.main.channel.ChannelTabViewModel
import com.flxrs.dankchat.ui.main.dialog.DialogStateViewModel
import com.flxrs.dankchat.ui.main.dialog.MainScreenDialogs
import com.flxrs.dankchat.ui.main.dialog.ModActionsViewModel
import com.flxrs.dankchat.ui.main.dialog.UploadAction
import com.flxrs.dankchat.ui.main.input.ChatBottomBar
import com.flxrs.dankchat.ui.main.input.ChatInputCallbacks
import com.flxrs.dankchat.ui.main.input.ChatInputViewModel
import com.flxrs.dankchat.ui.main.input.InputActionsState
import com.flxrs.dankchat.ui.main.input.InputOverlay
import com.flxrs.dankchat.ui.main.input.SuggestionDropdown
import com.flxrs.dankchat.ui.main.input.TourOverlayState
import com.flxrs.dankchat.ui.main.sheet.FullScreenSheetOverlay
import com.flxrs.dankchat.ui.main.sheet.FullScreenSheetState
import com.flxrs.dankchat.ui.main.sheet.FullScreenSheetUiStates
import com.flxrs.dankchat.ui.main.sheet.SheetNavigationViewModel
import com.flxrs.dankchat.ui.main.stream.StreamView
import com.flxrs.dankchat.ui.main.stream.StreamViewModel
import com.flxrs.dankchat.ui.tour.FeatureTourUiState
import com.flxrs.dankchat.ui.tour.FeatureTourViewModel
import com.flxrs.dankchat.ui.tour.PostOnboardingStep
import com.flxrs.dankchat.ui.tour.TourStep
import com.flxrs.dankchat.utils.compose.rememberRoundedCornerBottomPadding
import com.flxrs.dankchat.utils.compose.rememberTTSVoiceDataCheck
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.math.abs

private val ROUNDED_CORNER_THRESHOLD = 8.dp
private const val QUICK_SWITCH_HEIGHT_FRACTION = 0.5f
private const val PAGE_MOVING_THRESHOLD = 0.01f
private const val IME_OPEN_TIMEOUT_MS = 500L

// Per-layout parameters for the movable stream content
internal data class StreamViewConfig(
    val channel: UserName,
    val isInPipMode: Boolean = false,
    val fillPane: Boolean = false,
    val isTheaterMode: Boolean = false,
    val isTheaterChatVisible: Boolean = false,
    val canDockTheaterChat: Boolean = false,
    val overlayEndPadding: Dp = 0.dp,
    val webViewHorizontalInset: Dp = 0.dp,
)

@Suppress("ModifierNotUsedAtRoot")
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainScreen(
    isLoggedIn: Boolean,
    onNavigateToSettings: () -> Unit,
    onLogin: () -> Unit,
    onRelogin: () -> Unit,
    onLogout: () -> Unit,
    onOpenChannel: () -> Unit,
    onReportChannel: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onCaptureImage: () -> Unit,
    onCaptureVideo: () -> Unit,
    onChooseMedia: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLogViewer: () -> Unit = {},
) {
    val density = LocalDensity.current
    val messageNotInHistoryMsg = stringResource(R.string.message_not_in_history)
    val mainScreenViewModel: MainScreenViewModel = koinViewModel()
    val channelManagementViewModel: ChannelManagementViewModel = koinViewModel()
    val channelTabViewModel: ChannelTabViewModel = koinViewModel()
    val channelPagerViewModel: ChannelPagerViewModel = koinViewModel()
    val chatInputViewModel: ChatInputViewModel = koinViewModel()
    val sheetNavigationViewModel: SheetNavigationViewModel = koinViewModel()
    val streamViewModel: StreamViewModel = koinViewModel()
    val dialogViewModel: DialogStateViewModel = koinViewModel()
    val emoteInfoViewModel: EmoteInfoViewModel = koinViewModel()
    val userPopupViewModel: UserPopupViewModel = koinViewModel()
    val messageOptionsViewModel: MessageOptionsViewModel = koinViewModel()
    val modActionsViewModel: ModActionsViewModel = koinViewModel()
    val mentionViewModel: MentionViewModel = koinViewModel()
    val preferenceStore: DankChatPreferenceStore = koinInject()
    val mainEventBus: MainEventBus = koinInject()
    val featureTourViewModel: FeatureTourViewModel = koinViewModel()
    val featureTourState by featureTourViewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollTargets = remember { mutableStateMapOf<UserName, String>() }
    // Lazy ref for composePagerState, used in jump handlers declared before the pager
    var composePagerStateRef by remember { mutableStateOf<PagerState?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val mainState by mainScreenViewModel.uiState.collectAsStateWithLifecycle()
    val enableTTS = rememberTTSVoiceDataCheck { mainScreenViewModel.setTTSEnabled(true) }
    val toggleTTS = {
        when {
            mainState.isTTSEnabled -> mainScreenViewModel.setTTSEnabled(false)
            else -> enableTTS()
        }
    }

    val ime = WindowInsets.ime
    val navBars = WindowInsets.navigationBars
    val imeTarget = WindowInsets.imeAnimationTarget
    // Target height for stability during opening animation
    val targetImeHeight = (imeTarget.getBottom(density) - navBars.getBottom(density)).coerceAtLeast(0)
    val isImeOpening = targetImeHeight > 0

    // The ime inset changes on every animation frame, only read it inside effects and derived state
    val imeHeightState = remember(density) {
        derivedStateOf { (ime.getBottom(density) - navBars.getBottom(density)).coerceAtLeast(0) }
    }
    val isImeVisible = WindowInsets.isImeVisible

    // Keyboard height tracking — VM handles debounce + persistence
    SideEffect(isLandscape) { mainScreenViewModel.initKeyboardHeight(isLandscape) }
    val keyboardHeightPx by mainScreenViewModel.keyboardHeightPx.collectAsStateWithLifecycle()
    val minKeyboardHeightPx = with(density) { 100.dp.toPx() }
    SideEffect(targetImeHeight, isLandscape) {
        mainScreenViewModel.trackKeyboardHeight(targetImeHeight, isLandscape, minKeyboardHeightPx)
    }

    // Close emote menu when keyboard opens, but wait for the keyboard to reach the height it is opening to
    // so scaffold padding doesn't jump during the transition. Keyboards that report no height time out instead,
    // and a window that is resized for the keyboard has no transition to wait for
    val targetImeHeightState = rememberUpdatedState(targetImeHeight)
    // Height the keyboard had while it was open, still needed once it starts closing
    val lastOpenImeHeight = remember { mutableIntStateOf(0) }
    SideEffect(targetImeHeight) {
        if (targetImeHeight > 0) {
            lastOpenImeHeight.intValue = targetImeHeight
        }
    }
    val isWindowResizedForIme by rememberIsWindowResizedForIme()
    LaunchedEffect(isImeVisible, isWindowResizedForIme) {
        when {
            isWindowResizedForIme -> {
                chatInputViewModel.setEmoteMenuOpen(false)
            }

            isImeVisible -> {
                withTimeoutOrNull(IME_OPEN_TIMEOUT_MS) {
                    snapshotFlow { targetImeHeightState.value > 0 && imeHeightState.value >= targetImeHeightState.value }
                        .first { it }
                }
                chatInputViewModel.setEmoteMenuOpen(false)
            }
        }
    }

    val inputState by chatInputViewModel.uiState(sheetNavigationViewModel.fullScreenSheetState, mentionViewModel.currentTab).collectAsStateWithLifecycle()
    val isKeyboardVisible = isImeVisible || isImeOpening
    var backProgress by remember { mutableFloatStateOf(0f) }

    // Stream state
    val streamVmState by streamViewModel.streamState.collectAsStateWithLifecycle()
    val currentStream = streamVmState.currentStream
    val hasStreamData = streamVmState.hasStreamData
    val isAudioOnly = streamVmState.isAudioOnly
    val isTheaterMode = streamVmState.isTheaterMode
    val streamState = rememberStreamToolbarState(currentStream)

    val isInPipMode = observePipMode(streamViewModel)

    // Wide split layout: side-by-side stream + chat on medium+ width landscape windows,
    // portrait windows like unfolded foldables stack a full width stream above the chat
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val isWideWindow =
        isLandscape &&
            windowSizeClass.isWidthAtLeastBreakpoint(
                WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
            )
    // Large screens and multi-window ignore orientation requests, so theater fills the window in either orientation there
    val isOrientationLocked =
        configuration.smallestScreenWidthDp >= WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND || observeMultiWindowMode()
    // Follows the window, so neither the split layout nor a portrait shaped theater can flash
    val isTheaterRequested = isTheaterMode || streamVmState.isTheaterRotationSuspended
    val theaterStream =
        when {
            isTheaterRequested && (isLandscape || isOrientationLocked) && !isInPipMode -> currentStream
            else -> null
        }
    val useTheaterLayout = theaterStream != null
    val useWideSplitLayout = isWideWindow && currentStream != null && !isInPipMode && !useTheaterLayout

    // Registered before the emote menu handler, so an open emote menu closes first
    BackHandler(enabled = useTheaterLayout) { streamViewModel.exitTheaterMode() }
    // Same registration order, a hidden input stays hidden since that is a saved choice
    BackHandler(enabled = mainState.isFullscreen && !useTheaterLayout) { mainScreenViewModel.exitFullscreen() }

    // Only intercept when menu is visible AND keyboard is fully GONE,
    // so system keyboard close gestures are not intercepted
    val isImeFullyHidden by remember { derivedStateOf { imeHeightState.value == 0 } }
    PredictiveBackHandler(enabled = inputState.isEmoteMenuOpen && isImeFullyHidden) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress
            }
            chatInputViewModel.setEmoteMenuOpen(false)
            backProgress = 0f
        } catch (_: Exception) {
            backProgress = 0f
        }
    }

    val dialogState by dialogViewModel.state.collectAsStateWithLifecycle()
    val emoteInfoActive by emoteInfoViewModel.isActive.collectAsStateWithLifecycle(initialValue = false)
    val userPopupActive by userPopupViewModel.isActive.collectAsStateWithLifecycle(initialValue = false)
    val messageOptionsActive by messageOptionsViewModel.isActive.collectAsStateWithLifecycle(initialValue = false)
    val modActionsActive by modActionsViewModel.isActive.collectAsStateWithLifecycle(initialValue = false)

    val sheetNavState by sheetNavigationViewModel.sheetState.collectAsStateWithLifecycle()
    val fullScreenSheetState = sheetNavState.fullScreenSheet
    val isSheetOpen = fullScreenSheetState !is FullScreenSheetState.Closed
    val isHistorySheet = fullScreenSheetState is FullScreenSheetState.History
    val inputSheetState = sheetNavState.inputSheet

    // Dismiss keyboard before opening sheets to prevent animation conflicts.
    // Defers sheet rendering until the keyboard has started closing.
    val hasBottomSheet = isSheetOpen ||
        messageOptionsActive ||
        userPopupActive ||
        emoteInfoActive ||
        modActionsActive
    var sheetsReady by remember { mutableStateOf(true) }
    LaunchedEffect(hasBottomSheet) {
        if (hasBottomSheet && isImeVisible) {
            sheetsReady = false
            keyboardController?.hide()
            snapshotFlow { imeHeightState.value }
                .first { it == 0 }
        }
        sheetsReady = true
    }

    val jumpToMessage: (String, UserName) -> Boolean = { messageId, channel ->
        val target = channelPagerViewModel.resolveJumpTarget(channel, messageId)
        if (target != null) {
            // A jump can land where scrolling toward newer messages is not possible anymore
            mainScreenViewModel.setGestureToolbarHidden(false)
            scrollTargets[target.channel] = target.messageId
            scope.launch { composePagerStateRef?.scrollToPage(target.channelIndex) }
        }
        target != null
    }

    // Replying from outside the channel jumps there first, which needs the message to still be repliable
    val replyToMessage: (String, UserName, UserName, String) -> Unit = { messageId, channel, userName, message ->
        if (channelPagerViewModel.canReplyTo(channel, messageId) && jumpToMessage(messageId, channel)) {
            sheetNavigationViewModel.closeFullScreenSheet()
            // The input view model can still see the closing sheet, which shows the input by itself
            mainScreenViewModel.showInput()
            chatInputViewModel.startReply(messageId, userName, message)
        }
    }

    MainScreenEventHandler(
        snackbarHostState = snackbarHostState,
        mainEventBus = mainEventBus,
        dialogViewModel = dialogViewModel,
        chatInputViewModel = chatInputViewModel,
        channelTabViewModel = channelTabViewModel,
        sheetNavigationViewModel = sheetNavigationViewModel,
        mainScreenViewModel = mainScreenViewModel,
        preferenceStore = preferenceStore,
        onJumpToMessage = jumpToMessage,
    )

    val tabState = channelTabViewModel.uiState.collectAsStateWithLifecycle().value
    val activeChannel = tabState.tabs.getOrNull(tabState.selectedIndex)?.channel
    val channelNotificationsEnabled by channelManagementViewModel.activeChannelNotificationsEnabled.collectAsStateWithLifecycle()

    // Same per-channel store as in ChatComposable, so this resolves the active page's instance
    val channelViewModelStores: ChannelViewModelStores = koinViewModel()
    val activePinnedMessageViewModel =
        activeChannel?.let { channel ->
            koinViewModel<PinnedMessageViewModel>(
                viewModelStoreOwner = channelViewModelStores.ownerFor(channel),
                parameters = { parametersOf(channel) },
            )
        }
    val activePinnedMessageState =
        activePinnedMessageViewModel
            ?.uiState
            ?.collectAsStateWithLifecycle()
            ?.value ?: PinnedMessageUiState.Hidden

    MainScreenTourEffects(
        featureTourViewModel = featureTourViewModel,
        featureTourState = featureTourState,
        mainScreenViewModel = mainScreenViewModel,
        mainState = mainState,
        channelsReady = !tabState.loading,
        channelsEmpty = tabState.tabs.isEmpty() && !tabState.loading,
    )

    // Resolved at call time so a confirmed disclaimer uses the current Activity's launchers
    val startUpload: (UploadAction) -> Unit = { action ->
        when (action) {
            UploadAction.CaptureImage -> onCaptureImage()
            UploadAction.CaptureVideo -> onCaptureVideo()
            UploadAction.ChooseMedia -> onChooseMedia()
        }
    }
    val requestUpload: (UploadAction) -> Unit = { action ->
        when {
            preferenceStore.hasExternalHostingAcknowledged -> startUpload(action)
            else -> dialogViewModel.setPendingUploadAction(action)
        }
    }

    MainScreenDialogs(
        dialogViewModel = dialogViewModel,
        isLoggedIn = isLoggedIn,
        activeChannel = activeChannel,
        inputSheetState = inputSheetState,
        sheetsReady = sheetsReady,
        onAddChannels = {
            channelManagementViewModel.addChannels(it)
            dialogViewModel.dismissAddChannel()
        },
        onLogout = onLogout,
        onLogin = onLogin,
        onOpenUrl = onOpenUrl,
        onUploadAction = startUpload,
        onOpenLogViewer = onOpenLogViewer,
        onJumpToMessage = { messageId, channel ->
            if (jumpToMessage(messageId, channel)) {
                messageOptionsViewModel.dismiss()
                sheetNavigationViewModel.closeFullScreenSheet()
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar(messageNotInHistoryMsg)
                }
            }
        },
        onReplyToMessage = replyToMessage,
    )

    val isFullscreen = mainState.isFullscreen
    // Sheets with their own send target always show the input, the stored choice applies again once they close
    val isInputSheet = fullScreenSheetState is FullScreenSheetState.Replies ||
        fullScreenSheetState is FullScreenSheetState.Mention ||
        fullScreenSheetState is FullScreenSheetState.Whisper
    val showInput = mainState.showInput || isInputSheet
    val swipeNavigation = mainState.swipeNavigation
    val effectiveShowAppBar = mainState.effectiveShowAppBar

    val toolbarTracker =
        remember {
            ScrollDirectionTracker(
                hideThresholdPx = with(density) { 100.dp.toPx() },
                showThresholdPx = with(density) { 36.dp.toPx() },
                onHide = { mainScreenViewModel.setGestureToolbarHidden(true) },
                onShow = { mainScreenViewModel.setGestureToolbarHidden(false) },
            )
        }

    val swipeDownThresholdPx = with(density) { (if (inputState.isCompactMode) 24.dp else 56.dp).toPx() }

    FullscreenSystemBarsEffect(isFullscreen || useTheaterLayout)
    TheaterOrientationEffect(isTheaterMode && !isOrientationLocked)
    TheaterRotationEffect(
        isTheaterMode = isTheaterMode && !isOrientationLocked,
        isRotationSuspended = streamVmState.isTheaterRotationSuspended && !isOrientationLocked,
        onSuspendTheater = { streamViewModel.suspendTheaterForRotation() },
        onResumeTheater = { streamViewModel.resumeTheaterFromRotation() },
    )

    val pagerState by channelPagerViewModel.uiState.collectAsStateWithLifecycle()

    val composePagerState =
        rememberPagerState(
            initialPage = pagerState.currentPage,
            pageCount = { pagerState.channels.size },
        ).also { composePagerStateRef = it }
    val chatScrollStates = rememberSaveable(saver = ChatScrollStates.Saver) { ChatScrollStates() }
    val sheetUiStates = rememberSaveable(saver = FullScreenSheetUiStates.Saver) { FullScreenSheetUiStates() }
    // Removed channels start at the newest messages when added again, an empty list while loading keeps restored positions
    SideEffect(pagerState.channels) {
        if (pagerState.channels.isNotEmpty()) {
            chatScrollStates.retain(pagerState.channels.map { it.value }.toSet())
        }
    }
    var inputHeightPx by remember { mutableIntStateOf(0) }
    var singleLineInputHeightPx by remember { mutableIntStateOf(0) }
    var helperTextHeightPx by remember { mutableIntStateOf(0) }
    var inputOverflowExpanded by remember { mutableStateOf(false) }
    var recentMessagesExpanded by remember { mutableStateOf(false) }
    var isInputMultiline by remember { mutableStateOf(false) }
    var isInputFocused by remember { mutableStateOf(false) }
    val inputFocusRequester = remember { FocusRequester() }
    var toolbarBottomPx by remember { mutableIntStateOf(0) }
    if (!showInput) {
        inputHeightPx = 0
        singleLineInputHeightPx = 0
        isInputFocused = false
        // A popup that stays expanded keeps its dismiss scrim over the chat
        inputOverflowExpanded = false
        recentMessagesExpanded = false
    }
    if (showInput || inputState.helperText.isEmpty) helperTextHeightPx = 0
    val inputHeightDp = with(density) { inputHeightPx.toDp() }
    val singleLineInputHeightDp = with(density) { singleLineInputHeightPx.toDp() }
    val helperTextHeightDp = with(density) { helperTextHeightPx.toDp() }
    val toolbarBottomDp = with(density) { toolbarBottomPx.toDp() }
    val bottomReserveDp = with(density) {
        maxOf(imeTarget.getBottom(density), navBars.getBottom(density)).toDp()
    }

    val focusManager = LocalFocusManager.current
    MainScreenFocusEffects(
        imeHeight = { imeHeightState.value },
        isEmoteMenuOpen = inputState.isEmoteMenuOpen,
        currentStream = currentStream,
    )

    MainScreenPagerEffects(
        composePagerState = composePagerState,
        pagerState = pagerState,
        onSetActivePage = channelPagerViewModel::setActivePage,
        onClearNotifications = channelPagerViewModel::clearNotifications,
        onShowToolbar = { mainScreenViewModel.setGestureToolbarHidden(false) },
    )

    val emoteCoordinator: EmoteAnimationCoordinator = koinInject()
    LifecycleStartEffect(emoteCoordinator) {
        emoteCoordinator.setAnimationsPaused(false)
        onStopOrDispose { emoteCoordinator.setAnimationsPaused(true) }
    }
    // Only the stacked layout keeps the stream height up to date
    val chatLinkUriHandler =
        rememberChatLinkUriHandler(
            streamViewModel = streamViewModel,
            streamBottom = {
                when {
                    useTheaterLayout || useWideSplitLayout -> 0.dp
                    else -> streamState.heightDp
                }
            },
        )

    CompositionLocalProvider(
        LocalEmoteAnimationCoordinator provides emoteCoordinator,
        LocalUriHandler provides chatLinkUriHandler,
    ) {
        var containerWidthPx by remember { mutableIntStateOf(0) }
        var containerHeightPx by remember { mutableIntStateOf(0) }
        val containerHeightDp = with(density) { containerHeightPx.toDp() }
        // Docked theater chat defaults to whatever width remains next to a full-height 16:9 stream,
        // or a middle ground where that remainder is too narrow. Resizing it replaces the default.
        var resizedTheaterChatWidth by remember { mutableStateOf(streamViewModel.dockedTheaterChatWidth?.dp ?: Dp.Unspecified) }
        val maxDockedTheaterChatWidth = with(density) { (containerWidthPx / 2).toDp() }
        val canDockTheaterChat = maxDockedTheaterChatWidth >= MIN_DOCKED_THEATER_CHAT_WIDTH
        val theaterDockedChatWidth =
            resizedTheaterChatWidth
                .takeOrElse {
                    val remainingWidth = with(density) { (containerWidthPx - containerHeightPx * (16f / 9f)).toDp() }
                    when {
                        remainingWidth >= MIN_DOCKED_THEATER_CHAT_WIDTH -> remainingWidth
                        else -> DEFAULT_DOCKED_THEATER_CHAT_WIDTH
                    }
                }.coerceIn(MIN_DOCKED_THEATER_CHAT_WIDTH, max(MIN_DOCKED_THEATER_CHAT_WIDTH, maxDockedTheaterChatWidth))
        val menuMaxHeightDp =
            (containerHeightDp - toolbarBottomDp - inputHeightDp - bottomReserveDp - 8.dp)
                .coerceAtLeast(0.dp)
        // Half of the chat area in portrait, landscape has little height to give up
        val quickSwitchMaxHeightDp =
            when {
                isLandscape -> menuMaxHeightDp
                else -> menuMaxHeightDp * QUICK_SWITCH_HEIGHT_FRACTION
            }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { size ->
                        containerWidthPx = size.width
                        containerHeightPx = size.height
                    }
                    // Characters typed on a hardware keyboard that nothing else handled, like after focus moved to the
                    // channel tabs, go to the input
                    .onKeyEvent { event ->
                        val codePoint = event.utf16CodePoint
                        when {
                            event.type != KeyEventType.KeyDown || codePoint == 0 || Character.isISOControl(codePoint) -> false

                            event.isCtrlPressed || event.isAltPressed || event.isMetaPressed -> false

                            isInputFocused || !showInput || isHistorySheet || !inputState.enabled -> false

                            else -> {
                                inputFocusRequester.requestFocus()
                                chatInputViewModel.insertText(String(Character.toChars(codePoint)))
                                true
                            }
                        }
                    }.then(if (!isFullscreen && !isInPipMode && !useTheaterLayout) Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)) else Modifier),
        ) {
            // Menu content height matches keyboard content area (above nav bar)
            val targetMenuHeight =
                if (keyboardHeightPx > 0) {
                    with(density) { keyboardHeightPx.toDp() }
                } else {
                    if (isLandscape) 200.dp else 350.dp
                }.coerceAtLeast(if (isLandscape) 150.dp else 250.dp)

            // Total menu height includes nav bar so the menu visually matches
            // the keyboard's full extent. Without this, the menu is shorter than
            // the keyboard by navBarHeight, causing a visible lag during reveal.
            val navBarHeightDp = with(density) { navBars.getBottom(density).toDp() }
            val roundedCornerBottomPadding = rememberRoundedCornerBottomPadding()
            val effectiveRoundedCorner =
                when {
                    roundedCornerBottomPadding >= ROUNDED_CORNER_THRESHOLD -> roundedCornerBottomPadding
                    else -> 0.dp
                }
            val totalMenuHeight = targetMenuHeight + navBarHeightDp

            // Shared scaffold bottom padding: max(ime, emote menu), with the ime ignored while a
            // dialog owns it. Resolved in the layout phase to avoid per-frame recomposition.
            val hasDialogWithInput = dialogState.showAddChannel || modActionsActive || dialogState.showManageChannels || dialogState.showNewWhisper
            val emoteMenuPadding = if (inputState.isEmoteMenuOpen) targetMenuHeight else 0.dp
            val emoteMenuInsets = remember(inputState.isEmoteMenuOpen, targetMenuHeight, hasDialogWithInput) {
                EmoteMenuInsets(
                    isOpen = inputState.isEmoteMenuOpen,
                    menuHeight = targetMenuHeight,
                    imeHeight = { imeHeightState.value },
                    fullImeHeight = {
                        when {
                            hasDialogWithInput -> 0
                            targetImeHeightState.value > 0 -> targetImeHeightState.value
                            else -> lastOpenImeHeight.intValue
                        }
                    },
                )
            }
            val scaffoldBottomInsets = remember(ime, navBars, hasDialogWithInput, emoteMenuInsets) {
                when {
                    hasDialogWithInput -> emoteMenuInsets
                    else -> ime.exclude(navBars).union(emoteMenuInsets)
                }
            }
            val targetImeDp = when {
                hasDialogWithInput -> 0.dp
                else -> with(density) { targetImeHeight.toDp() }
            }
            val scaffoldBottomTargetDp = max(targetImeDp, emoteMenuPadding)

            // Shared bottom bar content
            val bottomBar: @Composable () -> Unit = {
                ChatBottomBar(
                    showInput = showInput && !isHistorySheet,
                    textFieldState = chatInputViewModel.textFieldState,
                    uiState = inputState,
                    inputFocusRequester = inputFocusRequester,
                    characterCounter = chatInputViewModel.characterCounter,
                    callbacks =
                        ChatInputCallbacks(
                            onSend = chatInputViewModel::sendMessage,
                            onLastMessageClick = chatInputViewModel::getLastMessage,
                            onRecentMessageClick = chatInputViewModel::setInputFromHistory,
                            onEmoteClick = {
                                if (!inputState.isEmoteMenuOpen) {
                                    keyboardController?.hide()
                                    chatInputViewModel.setEmoteMenuOpen(true)
                                } else {
                                    keyboardController?.show()
                                }
                            },
                            onOverlayDismiss = {
                                when (inputState.overlay) {
                                    is InputOverlay.Reply -> chatInputViewModel.cancelReply()
                                    is InputOverlay.Whisper -> chatInputViewModel.setWhisperTarget(null)
                                    is InputOverlay.Announce -> chatInputViewModel.setAnnouncing(false)
                                    InputOverlay.None -> Unit
                                }
                            },
                            onToggleFullscreen = mainScreenViewModel::toggleFullscreen,
                            onToggleInput = {
                                mainScreenViewModel.toggleInput()
                                chatInputViewModel.setEmoteMenuOpen(false)
                            },
                            onToggleStream = {
                                when {
                                    currentStream != null -> streamViewModel.closeStream()
                                    else -> activeChannel?.let { streamViewModel.toggleStream(it) }
                                }
                            },
                            onAudioOnly = { streamViewModel.toggleAudioOnly() },
                            onToggleTheater = { streamViewModel.toggleTheaterMode() },
                            onToggleTTS = toggleTTS,
                            onModActions = { inputState.activeChannel?.let { modActionsViewModel.show(it) } },
                            onInputActionsChange = mainScreenViewModel::updateInputActions,
                            onSearchClick = { activeChannel?.let { sheetNavigationViewModel.openHistory(HistoryChannel.Channel(it)) } },
                            onDebugInfoClick = sheetNavigationViewModel::openDebugInfo,
                            onNewWhisper =
                                if (inputState.isWhisperTabActive) {
                                    dialogViewModel::showNewWhisper
                                } else {
                                    null
                                },
                            onRepeatedSendChange = chatInputViewModel::setRepeatedSend,
                            onInputMultilineChanged = { isInputMultiline = it },
                            onInputFocusChanged = { isInputFocused = it },
                            onTabComplete = chatInputViewModel::applyFirstSuggestion,
                        ),
                    isUploading = dialogState.isUploading,
                    isLoading = tabState.loading,
                    isFullscreen = isFullscreen,
                    isTTSEnabled = mainState.isTTSEnabled,
                    isModerator = mainScreenViewModel.isModeratorInChannel(inputState.activeChannel),
                    isStreamActive = currentStream != null,
                    isAudioOnly = isAudioOnly,
                    hasStreamData = hasStreamData,
                    isSheetOpen = isSheetOpen,
                    inputActions =
                        when (fullScreenSheetState) {
                            is FullScreenSheetState.Replies -> {
                                persistentListOf(InputAction.LastMessage)
                            }

                            is FullScreenSheetState.Whisper,
                            is FullScreenSheetState.Mention,
                            -> {
                                when {
                                    inputState.isWhisperTabActive && inputState.overlay is InputOverlay.Whisper -> persistentListOf(InputAction.LastMessage)
                                    else -> persistentListOf()
                                }
                            }

                            is FullScreenSheetState.History,
                            is FullScreenSheetState.Closed,
                            -> {
                                when {
                                    // Theater mode is already fullscreen, so toggling chat fullscreen makes no sense there
                                    useTheaterLayout -> mainState.inputActions.filterNot { it == InputAction.Fullscreen }.toImmutableList()

                                    else -> mainState.inputActions
                                }
                            }
                        },
                    onInputHeightChange = { height ->
                        inputHeightPx = height
                        if (!isInputMultiline) {
                            singleLineInputHeightPx = height
                        }
                    },
                    debugMode = mainState.debugMode,
                    overflowExpanded = inputOverflowExpanded,
                    onOverflowExpandedChange = {
                        inputOverflowExpanded = it
                        if (it) {
                            recentMessagesExpanded = false
                        }
                    },
                    recentMessagesExpanded = recentMessagesExpanded,
                    onRecentMessagesExpandedChange = {
                        recentMessagesExpanded = it
                        if (it) {
                            inputOverflowExpanded = false
                        }
                    },
                    onHelperTextHeightChange = { helperTextHeightPx = it },
                    isInSplitLayout = useWideSplitLayout,
                    isTheaterMode = useTheaterLayout,
                    showTheaterDockToggle = useTheaterLayout && canDockTheaterChat,
                    isTheaterChatDocked = streamVmState.isTheaterChatDocked,
                    onToggleTheaterChatMode = { streamViewModel.toggleTheaterChatMode() },
                    instantHide = isHistorySheet,
                    isRepeatedSendEnabled = mainState.isRepeatedSendEnabled,
                    overflowMenuMaxHeightDp = menuMaxHeightDp,
                    tourState =
                        remember(featureTourState.currentTourStep, featureTourState.forceOverflowOpen, featureTourState.isTourActive, featureTourState.postOnboardingStep) {
                            TourOverlayState(
                                inputActionsTooltipState = if (featureTourState.currentTourStep == TourStep.InputActions) featureTourViewModel.inputActionsTooltipState else null,
                                overflowMenuTooltipState = if (featureTourState.currentTourStep == TourStep.OverflowMenu) featureTourViewModel.overflowMenuTooltipState else null,
                                configureActionsTooltipState = if (featureTourState.currentTourStep == TourStep.ConfigureActions) featureTourViewModel.configureActionsTooltipState else null,
                                swipeGestureTooltipState = if (featureTourState.currentTourStep == TourStep.SwipeGesture) featureTourViewModel.swipeGestureTooltipState else null,
                                forceOverflowOpen = featureTourState.forceOverflowOpen,
                                isTourActive =
                                    featureTourState.isTourActive ||
                                        featureTourState.postOnboardingStep is PostOnboardingStep.ToolbarPlusHint,
                                onAdvance = featureTourViewModel::advance,
                                onSkip = featureTourViewModel::skipTour,
                            )
                        },
                )
            }

            // Shared toolbar action handler
            val handleToolbarAction: (ToolbarAction) -> Unit = { action ->
                when (action) {
                    is ToolbarAction.SelectTab -> {
                        channelTabViewModel.selectTab(action.index)
                        scope.launch { composePagerState.scrollToPage(action.index) }
                    }

                    ToolbarAction.LongClickTab -> {
                        dialogViewModel.showManageChannels()
                    }

                    ToolbarAction.AddChannel -> {
                        featureTourViewModel.onToolbarHintDone()
                        dialogViewModel.showAddChannel()
                    }

                    ToolbarAction.OpenMentions -> {
                        sheetNavigationViewModel.openMentions()
                        channelTabViewModel.clearAllMentionCounts()
                    }

                    ToolbarAction.Login -> {
                        onLogin()
                    }

                    ToolbarAction.Relogin -> {
                        onRelogin()
                    }

                    ToolbarAction.Logout -> {
                        dialogViewModel.showLogout()
                    }

                    ToolbarAction.ManageChannels -> {
                        dialogViewModel.showManageChannels()
                    }

                    ToolbarAction.OpenChannel -> {
                        onOpenChannel()
                    }

                    ToolbarAction.RemoveChannel -> {
                        dialogViewModel.showRemoveChannel()
                    }

                    ToolbarAction.ReportChannel -> {
                        onReportChannel()
                    }

                    ToolbarAction.BlockChannel -> {
                        dialogViewModel.showBlockChannel()
                    }

                    ToolbarAction.ToggleChannelNotifications -> {
                        activeChannel?.let { channelManagementViewModel.toggleChannelNotifications(it) }
                    }

                    ToolbarAction.CaptureImage -> {
                        requestUpload(UploadAction.CaptureImage)
                    }

                    ToolbarAction.CaptureVideo -> {
                        requestUpload(UploadAction.CaptureVideo)
                    }

                    ToolbarAction.ChooseMedia -> {
                        requestUpload(UploadAction.ChooseMedia)
                    }

                    ToolbarAction.ReloadEmotes -> {
                        activeChannel?.let { channelManagementViewModel.reloadEmotes(it) }
                    }

                    ToolbarAction.Reconnect -> {
                        channelManagementViewModel.reconnect()
                    }

                    ToolbarAction.OpenSettings -> {
                        onNavigateToSettings()
                    }

                    ToolbarAction.TogglePinnedMessage -> {
                        activePinnedMessageViewModel?.toggleExpanded()
                    }
                }
            }

            // Shared floating toolbar
            var isToolbarMenuOpen by remember { mutableStateOf(false) }
            val floatingToolbar: @Composable (Modifier, Boolean, Boolean, Boolean) -> Unit = { toolbarModifier, visible, endAligned, showTabs ->
                FloatingToolbar(
                    tabState = tabState,
                    composePagerState = composePagerState,
                    showAppBar = effectiveShowAppBar && visible,
                    isFullscreen = isFullscreen,
                    isLoggedIn = isLoggedIn,
                    currentStream = currentStream,
                    isAudioOnly = isAudioOnly,
                    streamHeightDp = streamState.heightDp,
                    totalMentionCount = tabState.tabs.sumOf { it.mentionCount } + tabState.whisperMentionCount,
                    hasActivePinnedMessage = activePinnedMessageState != PinnedMessageUiState.Hidden,
                    isPinnedMessageShown = activePinnedMessageState is PinnedMessageUiState.Expanded,
                    channelNotificationsEnabled = channelNotificationsEnabled,
                    onAction = handleToolbarAction,
                    onAudioOnly = { streamViewModel.toggleAudioOnly() },
                    onStreamClose = { streamViewModel.closeStream() },
                    endAligned = endAligned,
                    showTabs = showTabs,
                    addChannelTooltipState = if (featureTourState.postOnboardingStep is PostOnboardingStep.ToolbarPlusHint) featureTourViewModel.addChannelTooltipState else null,
                    onAddChannelTooltipShow = featureTourViewModel::onToolbarHintShown,
                    onAddChannelTooltipDismiss = featureTourViewModel::onToolbarHintDone,
                    onSkipTour = featureTourViewModel::skipTour,
                    menuMaxHeightDp = menuMaxHeightDp,
                    quickSwitchMaxHeightDp = quickSwitchMaxHeightDp,
                    onToolbarBottomChange = { toolbarBottomPx = it },
                    isEmoteMenuOpen = inputState.isEmoteMenuOpen,
                    onCloseEmoteMenu = { chatInputViewModel.setEmoteMenuOpen(false) },
                    onMenuVisibleChange = { isToolbarMenuOpen = it },
                    streamToolbarAlpha = { streamState.effectiveAlpha },
                    modifier = toolbarModifier,
                )
            }

            // Shared emote menu layer
            val emoteMenuOpensBehindKeyboard = remember(inputState.isEmoteMenuOpen) { isImeVisible }
            val emoteMenuLayer: @Composable (Modifier) -> Unit = { menuModifier ->
                EmoteMenuOverlay(
                    isVisible = inputState.isEmoteMenuOpen,
                    opensBehindKeyboard = emoteMenuOpensBehindKeyboard,
                    totalMenuHeight = totalMenuHeight,
                    backProgress = backProgress,
                    onEmoteClick = { emote ->
                        chatInputViewModel.insertEmote(emote.code)
                        chatInputViewModel.addEmoteUsage(emote)
                    },
                    onBackspace = chatInputViewModel::deleteSelectionOrPreviousWord,
                    // Stays attached to the input while a keyboard of another height opens or closes
                    modifier = menuModifier.offset { IntOffset(x = 0, y = emoteMenuInsets.displacement(this)) },
                )
            }

            // Shared pager callbacks
            val chatPagerCallbacks =
                remember {
                    ChatPagerCallbacks(
                        onOpenReplies = sheetNavigationViewModel::openReplies,
                        onShowInput = mainScreenViewModel::showInput,
                        onExitFullscreen = mainScreenViewModel::exitFullscreen,
                        onScrollToBottom = { mainScreenViewModel.setGestureToolbarHidden(false) },
                        onTourAdvance = featureTourViewModel::advance,
                        onTourSkip = featureTourViewModel::skipTour,
                        scrollConnection = toolbarTracker,
                    )
                }

            // Shared scaffold content (pager)
            val fabActionHandler: (InputAction) -> Unit =
                remember {
                    { action ->
                        val channel =
                            channelTabViewModel.uiState.value.let { state ->
                                state.tabs.getOrNull(state.selectedIndex)?.channel
                            }
                        when (action) {
                            InputAction.Search -> {
                                channel?.let { sheetNavigationViewModel.openHistory(HistoryChannel.Channel(it)) }
                            }

                            InputAction.LastMessage -> {
                                chatInputViewModel.getLastMessage()
                            }

                            InputAction.Stream -> {
                                val stream = streamViewModel.streamState.value.currentStream
                                when {
                                    stream != null -> streamViewModel.closeStream()
                                    else -> channel?.let { streamViewModel.toggleStream(it) }
                                }
                            }

                            InputAction.ModActions -> {
                                inputState.activeChannel?.let { modActionsViewModel.show(it) }
                            }

                            InputAction.Fullscreen -> {
                                mainScreenViewModel.toggleFullscreen()
                            }

                            InputAction.Theater -> {
                                streamViewModel.toggleTheaterMode()
                            }

                            InputAction.HideInput -> {
                                mainScreenViewModel.toggleInput()
                                chatInputViewModel.setEmoteMenuOpen(false)
                            }

                            InputAction.TTS -> {
                                toggleTTS()
                            }

                            InputAction.Debug -> {
                                sheetNavigationViewModel.openDebugInfo()
                            }
                        }
                    }
                }
            // Shared by all channels, so switching channels keeps the menu open or closed
            var fabMenuExpanded by remember { mutableStateOf(false) }
            // The menu leaves with the hidden input, its dismiss scrim must not stay behind
            if (showInput) {
                fabMenuExpanded = false
            }
            val fabMenuCallbacks =
                FabMenuCallbacks(
                    onAction = fabActionHandler,
                    onAudioOnly = { streamViewModel.toggleAudioOnly() },
                    actionState =
                        InputActionsState(
                            isInputShown = showInput,
                            enabled = inputState.enabled,
                            hasLastMessage = inputState.hasLastMessage,
                            isStreamActive = currentStream != null,
                            hasStreamData = hasStreamData,
                            isFullscreen = isFullscreen,
                            isTTSEnabled = mainState.isTTSEnabled,
                            isTheaterMode = useTheaterLayout,
                            isModerator = mainScreenViewModel.isModeratorInChannel(inputState.activeChannel),
                            debugMode = mainState.debugMode,
                        ),
                    pinnedActions = mainState.inputActions,
                    isAudioOnly = isAudioOnly,
                    menuExpanded = fabMenuExpanded,
                    onMenuExpandedChange = { fabMenuExpanded = it },
                )

            val scaffoldContent: @Composable (PaddingValues, Dp, Boolean) -> Unit = { paddingValues, chatTopPadding, toolbarVisible ->
                MainScreenPagerContent(
                    paddingValues = paddingValues,
                    chatTopPadding = chatTopPadding,
                    tabState = tabState,
                    composePagerState = composePagerState,
                    pagerState = pagerState,
                    chatScrollStates = chatScrollStates,
                    isLoggedIn = isLoggedIn,
                    showInput = showInput,
                    isFullscreen = isFullscreen,
                    swipeNavigation = swipeNavigation,
                    isSheetOpen = isSheetOpen,
                    inputHeightDp = inputHeightDp,
                    helperTextHeightDp = helperTextHeightDp,
                    navBarHeightDp = navBarHeightDp,
                    effectiveRoundedCorner = effectiveRoundedCorner,
                    scrollTargets = scrollTargets.toImmutableMap(),
                    onClearScrollTarget = { scrollTargets.remove(it) },
                    callbacks = chatPagerCallbacks,
                    fabMenuCallbacks = fabMenuCallbacks,
                    showPinnedMessage = !mainState.gestureToolbarHidden && toolbarVisible,
                    isToolbarMenuOpen = isToolbarMenuOpen,
                    currentTourStep = featureTourState.currentTourStep,
                    recoveryFabTooltipState = featureTourViewModel.recoveryFabTooltipState,
                    onAddChannel = dialogViewModel::showAddChannel,
                    onLogin = onLogin,
                )
            }

            // Shared fullscreen sheet overlay
            val fullScreenSheetOverlay: @Composable () -> Unit = {
                // Per-frame ime read scoped to this overlay, and only while a sheet is visible
                val scaffoldBottomDp = when {
                    isSheetOpen -> with(density) { scaffoldBottomInsets.getBottom(this).toDp() }
                    else -> 0.dp
                }
                val bottomPadding = inputHeightDp + scaffoldBottomDp
                val effectiveBottomPadding =
                    when {
                        !showInput -> bottomPadding + max(navBarHeightDp, effectiveRoundedCorner)
                        else -> bottomPadding
                    }
                FullScreenSheetOverlay(
                    sheetState = fullScreenSheetState,
                    mentionViewModel = mentionViewModel,
                    uiStates = sheetUiStates,
                    onDismiss = sheetNavigationViewModel::closeFullScreenSheet,
                    onDismissReplies = {
                        sheetNavigationViewModel.closeFullScreenSheet()
                        chatInputViewModel.cancelReply()
                    },
                    onWhisperReply = chatInputViewModel::setWhisperTarget,
                    onReplyToMessage = { message ->
                        message.channel?.let { channel -> replyToMessage(message.messageId, channel, message.userName, message.message) }
                    },
                    bottomContentPadding = effectiveBottomPadding,
                )
            }

            // Collected inside the slot so suggestion updates only recompose the dropdown.
            // Gated on focus because floating and hardware keyboards report no ime insets
            val animateEmotes = inputState.animateEmotes
            val isEmoteMenuOpen = inputState.isEmoteMenuOpen
            val suggestionDropdown: @Composable (Modifier) -> Unit = { dropdownModifier ->
                if (isInputFocused && !isEmoteMenuOpen) {
                    val suggestions by chatInputViewModel.suggestions.collectAsStateWithLifecycle()
                    SuggestionDropdown(
                        suggestions = suggestions,
                        animateEmotes = animateEmotes,
                        onSuggestionClick = chatInputViewModel::applySuggestion,
                        availableMaxHeightDp = menuMaxHeightDp,
                        modifier = dropdownModifier,
                    )
                }
            }

            val onStreamClose = {
                keyboardController?.hide()
                focusManager.clearFocus()
                streamViewModel.closeStream()
            }
            val onAudioOnly = { streamViewModel.toggleAudioOnly() }

            // The theater chat follows the finger during drags and settles to the nearest edge
            // on release, with the settled position mirrored into the ViewModel. The panel width
            // is the drag range and depends on the theater chat mode, so the layout reports it.
            val theaterChatPanelWidthPx = remember { mutableFloatStateOf(with(density) { THEATER_CHAT_WIDTH.toPx() }) }
            val theaterChatOffset =
                remember {
                    Animatable(
                        when {
                            streamVmState.isTheaterChatVisible -> 0f
                            else -> theaterChatPanelWidthPx.floatValue
                        },
                    )
                }
            LaunchedEffect(streamVmState.isTheaterChatVisible, theaterChatPanelWidthPx.floatValue) {
                val target =
                    when {
                        streamVmState.isTheaterChatVisible -> 0f
                        else -> theaterChatPanelWidthPx.floatValue
                    }
                theaterChatOffset.animateTo(target)
            }
            val theaterChatTravelThresholdPx = remember(density) { with(density) { 32.dp.toPx() } }
            val (onTheaterChatDrag, onTheaterChatDragEnd) =
                remember {
                    // A short decisive drag settles in its direction, only ambiguous gestures
                    // fall back to the nearest edge
                    var gestureTravel = 0f
                    val onDrag: (Float) -> Unit = { delta ->
                        gestureTravel += delta
                        scope.launch {
                            theaterChatOffset.snapTo((theaterChatOffset.value + delta).coerceIn(0f, theaterChatPanelWidthPx.floatValue))
                        }
                    }
                    val onDragEnd: () -> Unit = {
                        val show =
                            when {
                                gestureTravel < -theaterChatTravelThresholdPx -> true
                                gestureTravel > theaterChatTravelThresholdPx -> false
                                else -> theaterChatOffset.value < theaterChatPanelWidthPx.floatValue / 2f
                            }
                        gestureTravel = 0f
                        scope.launch {
                            theaterChatOffset.animateTo(
                                when {
                                    show -> 0f
                                    else -> theaterChatPanelWidthPx.floatValue
                                },
                            )
                        }
                        streamViewModel.setTheaterChatVisible(show)
                    }
                    onDrag to onDragEnd
                }

            // Moving between layouts must not dispose the stream — a disposed StreamView rips
            // the WebView out of its new parent and kills playback
            val streamView =
                remember {
                    movableContentOf { config: StreamViewConfig, streamModifier: Modifier ->
                        StreamView(
                            channel = config.channel,
                            isInPipMode = config.isInPipMode,
                            fillPane = config.fillPane,
                            isTheaterMode = config.isTheaterMode,
                            isTheaterChatVisible = config.isTheaterChatVisible,
                            overlayEndPadding = config.overlayEndPadding,
                            webViewHorizontalInset = config.webViewHorizontalInset,
                            onClose = onStreamClose,
                            onAudioOnly = onAudioOnly,
                            onToggleTheater = streamViewModel::toggleTheaterMode,
                            onToggleTheaterChat = streamViewModel::toggleTheaterChat,
                            onTheaterChatDrag = onTheaterChatDrag,
                            onTheaterChatDragEnd = onTheaterChatDragEnd,
                            onTheaterDoubleTap = {
                                if (config.canDockTheaterChat && config.isTheaterChatVisible) {
                                    streamViewModel.toggleTheaterChatMode()
                                }
                            },
                            modifier = streamModifier,
                        )
                    }
                }

            if (theaterStream != null) {
                TheaterLayout(
                    currentStream = theaterStream,
                    chatScrollState = chatScrollStates.forKey(theaterStream.value),
                    isChatVisible = streamVmState.isTheaterChatVisible,
                    isChatDocked = streamVmState.isTheaterChatDocked,
                    dockedChatWidth = theaterDockedChatWidth,
                    maxDockedChatWidth = maxDockedTheaterChatWidth,
                    canDockChat = canDockTheaterChat,
                    onDockedChatWidthChange = { width ->
                        resizedTheaterChatWidth = width
                        streamViewModel.setDockedTheaterChatWidth(width.value)
                    },
                    onToggleChatMode = { streamViewModel.toggleTheaterChatMode() },
                    onChatPanelWidthChange = { theaterChatPanelWidthPx.floatValue = it },
                    showInput = showInput,
                    isKeyboardVisible = isKeyboardVisible,
                    isSheetOpen = isSheetOpen,
                    isInputMultiline = isInputMultiline,
                    isEmoteMenuOpen = inputState.isEmoteMenuOpen,
                    inputHeightDp = inputHeightDp,
                    helperTextHeightDp = helperTextHeightDp,
                    swipeDownThresholdPx = swipeDownThresholdPx,
                    scaffoldBottomInsets = scaffoldBottomInsets,
                    chatOffsetX = { theaterChatOffset.value },
                    onChatDrag = onTheaterChatDrag,
                    onChatDragEnd = onTheaterChatDragEnd,
                    onHideInput = { mainScreenViewModel.hideInput() },
                    onOpenReplies = sheetNavigationViewModel::openReplies,
                    onShowInput = { mainScreenViewModel.recoverInputAndFullscreen() },
                    streamView = streamView,
                    bottomBar = bottomBar,
                    emoteMenuLayer = emoteMenuLayer,
                    fullScreenSheetOverlay = fullScreenSheetOverlay,
                    suggestionDropdown = suggestionDropdown,
                    snackbarHostState = snackbarHostState,
                    modifier = modifier,
                )
            } else if (useWideSplitLayout) {
                WideSplitLayout(
                    currentStream = currentStream,
                    isAudioOnly = isAudioOnly,
                    streamView = streamView,
                    scaffoldContent = scaffoldContent,
                    floatingToolbar = floatingToolbar,
                    fullScreenSheetOverlay = fullScreenSheetOverlay,
                    bottomBar = bottomBar,
                    emoteMenuLayer = emoteMenuLayer,
                    snackbarHostState = snackbarHostState,
                    scaffoldBottomInsets = scaffoldBottomInsets,
                    inputHeightDp = inputHeightDp,
                    isFullscreen = isFullscreen,
                    gestureToolbarHidden = mainState.gestureToolbarHidden,
                    isKeyboardVisible = isKeyboardVisible,
                    isEmoteMenuOpen = inputState.isEmoteMenuOpen,
                    isSheetOpen = isSheetOpen,
                    isToolbarMenuOpen = isToolbarMenuOpen,
                    showInput = showInput,
                    isInputMultiline = isInputMultiline,
                    inputPopupExpanded = inputOverflowExpanded || recentMessagesExpanded,
                    forceOverflowOpen = featureTourState.forceOverflowOpen,
                    swipeDownThresholdPx = swipeDownThresholdPx,
                    suggestionDropdown = suggestionDropdown,
                    onHideInput = { mainScreenViewModel.hideInput() },
                    onDismissInputPopup = {
                        inputOverflowExpanded = false
                        recentMessagesExpanded = false
                    },
                    modifier = modifier,
                )
            } else {
                NormalStackedLayout(
                    currentStream = currentStream,
                    isAudioOnly = isAudioOnly,
                    isInputMultiline = isInputMultiline,
                    streamView = streamView,
                    hasWebViewBeenAttached = streamViewModel.hasWebViewBeenAttached,
                    streamState = streamState,
                    scaffoldContent = scaffoldContent,
                    floatingToolbar = floatingToolbar,
                    fullScreenSheetOverlay = fullScreenSheetOverlay,
                    bottomBar = bottomBar,
                    emoteMenuLayer = emoteMenuLayer,
                    snackbarHostState = snackbarHostState,
                    scaffoldBottomInsets = scaffoldBottomInsets,
                    scaffoldBottomTargetDp = scaffoldBottomTargetDp,
                    inputHeightDp = inputHeightDp,
                    singleLineInputHeightDp = singleLineInputHeightDp,
                    isFullscreen = isFullscreen,
                    gestureToolbarHidden = mainState.gestureToolbarHidden,
                    isKeyboardVisible = isKeyboardVisible,
                    isEmoteMenuOpen = inputState.isEmoteMenuOpen,
                    isSheetOpen = isSheetOpen,
                    isInPipMode = isInPipMode,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    fontSize = mainState.fontSize,
                    keepStreamWhileTyping = mainState.keepStreamWhileTyping,
                    showInput = showInput,
                    inputPopupExpanded = inputOverflowExpanded || recentMessagesExpanded,
                    forceOverflowOpen = featureTourState.forceOverflowOpen,
                    swipeDownThresholdPx = swipeDownThresholdPx,
                    suggestionDropdown = suggestionDropdown,
                    onHideInput = { mainScreenViewModel.hideInput() },
                    onDismissInputPopup = {
                        inputOverflowExpanded = false
                        recentMessagesExpanded = false
                    },
                    modifier = modifier,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MainScreenPagerEffects(
    composePagerState: PagerState,
    pagerState: ChannelPagerUiState,
    onSetActivePage: (Int) -> Unit,
    onClearNotifications: (Int) -> Unit,
    onShowToolbar: () -> Unit,
) {
    // The ViewModel owns the active page, the pager follows it
    var isFollowingViewModel by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage, pagerState.channels.size) {
        if (!composePagerState.isScrollInProgress &&
            composePagerState.currentPage != pagerState.currentPage &&
            pagerState.currentPage in 0 until composePagerState.pageCount
        ) {
            isFollowingViewModel = true
            try {
                composePagerState.scrollToPage(pagerState.currentPage)
            } finally {
                isFollowingViewModel = false
            }
        }
    }

    // Only swipes update the active channel, eagerly for snappy UI (room state, stream info).
    // A restored or not yet synced page must never overwrite the ViewModel.
    SideEffect(composePagerState.currentPage) {
        if (composePagerState.isScrollInProgress && !isFollowingViewModel && composePagerState.currentPage != pagerState.currentPage) {
            onSetActivePage(composePagerState.currentPage)
        }
    }

    // Clear unread/mention indicators when page settles
    SideEffect(composePagerState.settledPage) {
        onClearNotifications(composePagerState.settledPage)
    }

    // Pager swipe reveals toolbar. Vertical chat scrolls can start a pager scroll that never moves the page.
    val isPageMoving by remember { derivedStateOf { abs(composePagerState.currentPageOffsetFraction) > PAGE_MOVING_THRESHOLD } }
    SideEffect(isPageMoving) {
        if (isPageMoving) {
            onShowToolbar()
        }
    }

    // Channel switches without a visible page move, like notification jumps, reveal it as well
    LaunchedEffect(composePagerState) {
        snapshotFlow { composePagerState.settledPage }
            .drop(1)
            .collect { onShowToolbar() }
    }
}

@Composable
private fun MainScreenTourEffects(
    featureTourViewModel: FeatureTourViewModel,
    featureTourState: FeatureTourUiState,
    mainScreenViewModel: MainScreenViewModel,
    mainState: MainScreenUiState,
    channelsReady: Boolean,
    channelsEmpty: Boolean,
) {
    // Notify tour VM when channel state changes
    SideEffect(channelsReady, channelsEmpty) {
        featureTourViewModel.onChannelsChanged(empty = channelsEmpty, ready = channelsReady)
    }

    // Drive tooltip dismissals and tour start from the typed step
    SideEffect(featureTourState.postOnboardingStep) {
        when (featureTourState.postOnboardingStep) {
            PostOnboardingStep.FeatureTour -> {
                featureTourViewModel.addChannelTooltipState.dismiss()
                featureTourViewModel.startTour()
            }

            PostOnboardingStep.Complete, PostOnboardingStep.Idle -> {
                featureTourViewModel.addChannelTooltipState.dismiss()
            }

            PostOnboardingStep.ToolbarPlusHint -> Unit
        }
    }

    // Sync tour's input hidden state with MainScreenViewModel
    SideEffect(featureTourState.gestureInputHidden, featureTourState.isTourActive) {
        if (featureTourState.isTourActive) {
            when {
                featureTourState.gestureInputHidden -> mainScreenViewModel.hideInput()
                else -> mainScreenViewModel.recoverInputAndFullscreen()
            }
        }
    }

    // Auto-advance tour when input is hidden during the SwipeGesture step
    SideEffect(mainState.showInput, featureTourState.currentTourStep) {
        if (!mainState.showInput && featureTourState.currentTourStep == TourStep.SwipeGesture) {
            featureTourViewModel.advance()
        }
    }

    // Keep toolbar visible during tour
    SideEffect(featureTourState.isTourActive, mainState.gestureToolbarHidden) {
        if (featureTourState.isTourActive && mainState.gestureToolbarHidden) {
            mainScreenViewModel.setGestureToolbarHidden(false)
        }
    }
}

@Composable
private fun MainScreenFocusEffects(
    imeHeight: () -> Int,
    isEmoteMenuOpen: Boolean,
    currentStream: UserName?,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val emoteMenuOpenState = rememberUpdatedState(isEmoteMenuOpen)
    val configuration = LocalConfiguration.current
    val hasHardwareKeyboard = rememberUpdatedState(configuration.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO)

    // Clear focus when keyboard fully reaches the bottom and emote menu is closed.
    // Uses rememberUpdatedState so snapshotFlow reads the latest emote menu state.
    // Debounced to avoid premature focus loss during transitions.
    // A connecting hardware keyboard also hides the soft keyboard, typing continues in the input then.
    LaunchedEffect(Unit) {
        snapshotFlow { imeHeight() == 0 && !emoteMenuOpenState.value }
            .debounce(150)
            .distinctUntilChanged()
            .collect { shouldClearFocus ->
                if (shouldClearFocus && !hasHardwareKeyboard.value) {
                    focusManager.clearFocus()
                }
            }
    }

    // Clear focus after stream closes — the layout shift from removing StreamView
    // can cause the TextField to regain focus and open the keyboard.
    SideEffect(currentStream) {
        if (currentStream == null) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }
}
