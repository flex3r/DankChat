package com.flxrs.dankchat.utils.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** Freezes [value] while [isOpen] is false, for exit animations. */
@Composable
fun <T> rememberWhileOpen(
    isOpen: Boolean,
    value: T,
): T {
    var lastOpenValue by remember { mutableStateOf(value) }
    SideEffect {
        if (isOpen) {
            lastOpenValue = value
        }
    }
    return when {
        isOpen -> value
        else -> lastOpenValue
    }
}
