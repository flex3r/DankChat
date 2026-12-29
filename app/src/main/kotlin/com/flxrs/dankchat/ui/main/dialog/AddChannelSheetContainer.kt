package com.flxrs.dankchat.ui.main.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flxrs.dankchat.data.UserName
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AddChannelSheetContainer(
    onOpenChannels: (List<UserName>) -> Unit,
    onDismiss: () -> Unit,
) {
    val viewModel: AddChannelViewModel = koinViewModel()
    LaunchedEffect(viewModel) { viewModel.show() }

    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val currentState = uiState ?: return

    AddChannelSheet(
        state = currentState,
        searchFieldState = viewModel.searchFieldState,
        channelsToAdd = { viewModel.channelsToAdd },
        onOpenChannels = onOpenChannels,
        onToggleChannel = viewModel::toggleChannel,
        onToggleSection = viewModel::toggleSection,
        onRetry = viewModel::retry,
        onDismiss = {
            viewModel.dismiss()
            onDismiss()
        },
    )
}
