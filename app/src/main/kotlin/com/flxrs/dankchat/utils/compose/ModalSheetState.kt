package com.flxrs.dankchat.utils.compose

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest

/** [SheetState] for modal sheets. With [opensAtHalfHeight] the half stop is gone once the sheet was fully expanded. */
@ExperimentalMaterial3Api
@Composable
fun rememberModalSheetState(opensAtHalfHeight: Boolean = false): SheetState {
    val sheetValues = remember(opensAtHalfHeight) { ModalSheetValues(opensAtHalfHeight) }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = sheetValues,
    )
    LaunchedEffect(sheetState, sheetValues) {
        snapshotFlow { sheetState.currentValue }.collectLatest {
            if (it == SheetValue.Expanded && sheetValues.hasHalfHeight) {
                // Ends a swipe that is still settling, the sheet blocks taps if its stops change before that
                sheetState.expand()
                sheetValues.hasHalfHeight = false
            }
        }
    }
    return sheetState
}

/** Snapshot backed, a different set instance would recreate the [SheetState]. */
@ExperimentalMaterial3Api
private class ModalSheetValues(
    hasHalfHeight: Boolean,
) : AbstractSet<SheetValue>() {
    var hasHalfHeight by mutableStateOf(hasHalfHeight)

    private val values: Set<SheetValue>
        get() = when {
            hasHalfHeight -> setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded)
            else -> setOf(SheetValue.Hidden, SheetValue.Expanded)
        }

    override val size: Int
        get() = values.size

    override fun iterator(): Iterator<SheetValue> = values.iterator()
}
