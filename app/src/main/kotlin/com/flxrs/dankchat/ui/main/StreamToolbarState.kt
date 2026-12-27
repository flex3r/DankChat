package com.flxrs.dankchat.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.flxrs.dankchat.data.UserName

@Stable
internal class StreamToolbarState {
    var heightDp by mutableStateOf(0.dp)
}

@Composable
internal fun rememberStreamToolbarState(currentStream: UserName?): StreamToolbarState {
    val state = remember { StreamToolbarState() }

    LaunchedEffect(currentStream) {
        if (currentStream == null) {
            state.heightDp = 0.dp
        }
    }

    return state
}
