package com.flxrs.dankchat.ui.main.dialog

import android.icu.text.CompactDecimalFormat
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.channel.ChannelLiveStatus
import com.flxrs.dankchat.ui.theme.LocalAdaptiveColors
import com.flxrs.dankchat.utils.compose.SearchField
import com.flxrs.dankchat.utils.compose.SmallCircularWavyProgressIndicator
import com.flxrs.dankchat.utils.compose.rememberModalSheetState
import com.flxrs.dankchat.utils.compose.rememberWhileOpen
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AddChannelSheet(
    state: AddChannelUiState,
    searchFieldState: TextFieldState,
    channelsToAdd: () -> List<UserName>,
    onOpenChannels: (List<UserName>) -> Unit,
    onToggleChannel: (UserName) -> Unit,
    onToggleSection: (AddChannelSectionType) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Half of a low window has no space for the list
    val opensAtHalfHeight = LocalWindowInfo.current.containerDpSize.height >= MIN_HALF_HEIGHT_WINDOW
    val sheetState = rememberModalSheetState(opensAtHalfHeight)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val showsAddButton = state.newChannelCount > 0

    // The keyboard would cover the list at half height
    LaunchedEffect(sheetState.targetValue) {
        if (sheetState.targetValue != SheetValue.Expanded) {
            focusManager.clearFocus()
        }
    }

    val openChannels: (List<UserName>) -> Unit = { channels ->
        onOpenChannels(channels)
        scope.launch {
            sheetState.hide()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // The content pads the navigation bar itself, so the keyboard inset must not count it twice
        contentWindowInsets = { WindowInsets.statusBars.union(WindowInsets.ime.exclude(WindowInsets.navigationBars)) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        // Always the full height, so results never resize the sheet
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                SearchField(
                    state = searchFieldState,
                    hint = stringResource(R.string.add_channels_hint),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = {
                        val channels = channelsToAdd()
                        when {
                            channels.isEmpty() -> focusManager.clearFocus()
                            else -> openChannels(channels)
                        }
                    },
                    modifier = Modifier
                        .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
                        .onFocusChanged {
                            if (it.isFocused) {
                                scope.launch { sheetState.expand() }
                            }
                        },
                )
                SelectedChannels(
                    channels = state.selectedChannels,
                    onRemove = onToggleChannel,
                )

                when (val content = state.content) {
                    is AddChannelContent.Loading -> SheetPlaceholder { CircularWavyProgressIndicator() }

                    is AddChannelContent.NoFollowedChannels -> SheetPlaceholder {
                        Text(
                            text = stringResource(R.string.add_channel_no_followed),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is AddChannelContent.Channels -> ChannelSections(
                        state = content,
                        isSelecting = state.selectedChannels.isNotEmpty(),
                        bottomPadding = if (showsAddButton) ADD_BUTTON_SPACE else 0.dp,
                        onOpenChannel = { openChannels(listOf(it)) },
                        onToggleChannel = onToggleChannel,
                        onToggleSection = onToggleSection,
                        onRetry = onRetry,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            FloatingAddButton(
                channelCount = state.newChannelCount,
                isVisible = showsAddButton,
                onAdd = { openChannels(channelsToAdd()) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    // The lower part of the sheet is off screen at half height, below that the button leaves with the sheet
                    .offset { IntOffset(x = 0, y = -sheetState.requireOffset().roundToInt().coerceIn(0, windowHeight / 2)) },
            )
        }
    }
}

@Composable
private fun SelectedChannels(
    channels: ImmutableList<AddChannelItem>,
    onRemove: (UserName) -> Unit,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides CHIP_ROW_HEIGHT) {
        FlowRow(
            modifier = modifier
                .animateContentSize()
                .fillMaxWidth()
                // Cuts through the last visible row to show that there are more
                .heightIn(max = CHIP_ROW_HEIGHT * 2.5f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            channels.forEach { channel ->
                key(channel.name) {
                    InputChip(
                        selected = true,
                        onClick = { onRemove(channel.name) },
                        label = { Text(channel.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        shapes = InputChipDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(R.string.confirm_channel_removal_positive_button),
                                modifier = Modifier.size(InputChipDefaults.IconSize),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingAddButton(
    channelCount: Int,
    isVisible: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shownCount = rememberWhileOpen(isOpen = isVisible, value = channelCount)
    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
    ) {
        Button(
            onClick = onAdd,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(WindowInsets.navigationBars.asPaddingValues())
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 12.dp),
        ) {
            Text(pluralStringResource(R.plurals.add_channel_count, shownCount, shownCount))
        }
    }
}

@Composable
private fun SheetPlaceholder(content: @Composable () -> Unit) {
    // Centered in the part of the sheet that is visible at half height
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(PLACEHOLDER_HEIGHT_FRACTION),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun ChannelSections(
    state: AddChannelContent.Channels,
    isSelecting: Boolean,
    bottomPadding: Dp,
    onOpenChannel: (UserName) -> Unit,
    onToggleChannel: (UserName) -> Unit,
    onToggleSection: (AddChannelSectionType) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Every input starts at the top of its results
    val listState = key(state.query) { rememberLazyListState() }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = listState,
        contentPadding = WindowInsets.navigationBars.add(WindowInsets(bottom = bottomPadding)).asPaddingValues(),
    ) {
        state.sections.forEach { section ->
            section.type.titleRes?.let { titleRes ->
                stickyHeader(key = section.type.name, contentType = "title") {
                    SectionTitle(
                        titleRes = titleRes,
                        expansion = section.expansion,
                        onToggle = {
                            listState.scrollBackTo(titleKey = section.type.name)
                            onToggleSection(section.type)
                        },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            items(
                items = section.channels,
                key = { "${section.type.name}-${it.name.value}" },
                contentType = { "channel" },
            ) { channel ->
                ChannelRow(
                    channel = channel,
                    onClick = {
                        when {
                            isSelecting -> onToggleChannel(channel.name)
                            else -> onOpenChannel(channel.name)
                        }
                    },
                    isEnabled = !isSelecting || channel.selection != AddChannelSelection.Added,
                    onToggle = { onToggleChannel(channel.name) },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        when (state.footer) {
            AddChannelFooter.None -> Unit

            AddChannelFooter.Loading -> item(key = "footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SmallCircularWavyProgressIndicator()
                }
            }

            AddChannelFooter.Failed -> item(key = "footer") { LoadingFailedRow(onRetry) }
        }
    }
}

// The rows a pinned title belongs to can disappear, the list would stay at their position otherwise
private fun LazyListState.scrollBackTo(titleKey: String) {
    val titleIndex = layoutInfo.visibleItemsInfo.find { it.key == titleKey }?.index ?: return
    if (titleIndex < firstVisibleItemIndex) {
        requestScrollToItem(titleIndex)
    }
}

@Composable
private fun SectionTitle(
    @StringRes titleRes: Int,
    expansion: AddChannelSectionExpansion,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toggleModifier = when (expansion) {
        AddChannelSectionExpansion.None -> Modifier

        AddChannelSectionExpansion.Collapsed ->
            Modifier
                .clickable(onClick = onToggle)
                .semantics {
                    expand {
                        onToggle()
                        true
                    }
                }

        AddChannelSectionExpansion.Expanded ->
            Modifier
                .clickable(onClick = onToggle)
                .semantics {
                    collapse {
                        onToggle()
                        true
                    }
                }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            // Rows scroll below the pinned title
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(toggleModifier)
            .semantics { heading() }
            .heightIn(min = 40.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (expansion != AddChannelSectionExpansion.None) {
            // As wide as the add buttons, so the icons line up
            Box(
                modifier = Modifier.width(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (expansion) {
                        AddChannelSectionExpansion.Expanded -> Icons.Default.ExpandLess
                        else -> Icons.Default.ExpandMore
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChannelRow(
    channel: AddChannelItem,
    isEnabled: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liveStatus = channel.status as? ChannelLiveStatus.Live
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = isEnabled, onClick = onClick)
                .heightIn(min = if (liveStatus?.category != null) 52.dp else 48.dp)
                .padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChannelAvatar(channel.avatarUrl)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (liveStatus?.category != null) {
                    Text(
                        text = liveStatus.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (liveStatus != null) {
                LiveIndicator(liveStatus.viewerCount)
            }
        }
        SelectionIcon(channel = channel, onToggle = onToggle)
    }
}

@Composable
private fun ChannelAvatar(url: String?) {
    var isLoaded by remember(url) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (!isLoaded) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                onSuccess = { isLoaded = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun LiveIndicator(viewerCount: Int?) {
    val description = when (viewerCount) {
        null -> stringResource(R.string.add_channel_section_live)
        else -> pluralStringResource(R.plurals.stream_viewer_count, viewerCount, viewerCount)
    }
    val liveColor = if (LocalAdaptiveColors.current.isDark) LIVE_COLOR_DARK else LIVE_COLOR_LIGHT
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(liveColor, CircleShape),
        )
        if (viewerCount != null) {
            Text(
                text = remember(viewerCount) { formatViewerCount(viewerCount) },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SelectionIcon(
    channel: AddChannelItem,
    onToggle: () -> Unit,
) {
    when (channel.selection) {
        AddChannelSelection.None -> IconButton(onClick = onToggle) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.add_channel_named, channel.displayName),
            )
        }

        AddChannelSelection.Selected -> IconButton(onClick = onToggle) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.confirm_channel_removal_positive_button),
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        AddChannelSelection.Added -> Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.add_channel_already_added),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LoadingFailedRow(onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.add_channel_followed_failed),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = onRetry, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(R.string.snackbar_retry))
        }
    }
}

private val AddChannelSectionType.titleRes: Int?
    get() = when (this) {
        AddChannelSectionType.Typed -> null
        AddChannelSectionType.Live -> R.string.add_channel_section_live
        AddChannelSectionType.Offline -> R.string.add_channel_section_offline
        AddChannelSectionType.Followed -> R.string.add_channel_section_followed
        AddChannelSectionType.More -> R.string.add_channel_section_more
    }

private fun formatViewerCount(count: Int): String = when {
    count < MIN_ABBREVIATED_VIEWERS -> count.toString()

    else ->
        CompactDecimalFormat
            .getInstance(Locale.getDefault(), CompactDecimalFormat.CompactStyle.SHORT)
            .apply { maximumFractionDigits = 1 }
            .format(count)
}

private const val MIN_ABBREVIATED_VIEWERS = 10_000
private const val PLACEHOLDER_HEIGHT_FRACTION = 0.4f
private val MIN_HALF_HEIGHT_WINDOW = 480.dp
private val ADD_BUTTON_SPACE = 60.dp
private val CHIP_ROW_HEIGHT = 40.dp
private val LIVE_COLOR_DARK = Color(0xFFFF5C5C)
private val LIVE_COLOR_LIGHT = Color(0xFFC62828)
