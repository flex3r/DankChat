package com.flxrs.dankchat.ui.main.stream

import android.view.View
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.abs
import kotlin.math.roundToInt

private const val STREAM_ASPECT_RATIO = 16f / 9f

// Sizes the player to the largest 16:9 area of the pane and only scales it down to fit next to the docked chat,
// because the web player redraws resizes a few frames late.
// The view is scaled instead of a graphics layer, embedded views get wrong touch positions in scaled layers.
internal fun Modifier.fitTheaterStream(
    view: View,
    dockedChatInset: () -> Float,
): Modifier = layout { measurable, constraints ->
    val width = minOf(constraints.maxWidth, (constraints.maxHeight * STREAM_ASPECT_RATIO).roundToInt())
    val height = (width / STREAM_ASPECT_RATIO).roundToInt()
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(constraints.maxWidth, constraints.maxHeight) {
        val scale = ((constraints.maxWidth - dockedChatInset()) / width).coerceIn(0f, 1f)
        view.scaleX = scale
        view.scaleY = scale
        placeable.place(x = (constraints.maxWidth - width) / 2, y = (constraints.maxHeight - height) / 2)
    }
}

// Covers the bars around the player, touches on the player itself are consumed by the WebView
internal suspend fun PointerInputScope.detectTheaterBarGestures(
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    onChatDrag: (Float) -> Unit,
    onChatDragEnd: () -> Unit,
) {
    var lastTapTime: Long? = null
    awaitEachGesture {
        val down = awaitFirstDown()
        val dragStart = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
        val lifted = currentEvent.changes.firstOrNull { it.id == down.id && it.changedToUp() }
        when {
            dragStart != null -> {
                lastTapTime = null
                val travel = dragStart.position - down.position
                // Only drags starting on the chat's side of the stream move the chat
                if (down.position.x > size.width / 2f && abs(travel.x) > abs(travel.y)) {
                    horizontalDrag(dragStart.id) { change ->
                        onChatDrag(change.positionChange().x)
                        change.consume()
                    }
                    onChatDragEnd()
                }
            }

            lifted != null -> {
                onTap()
                val previousTapTime = lastTapTime
                when {
                    previousTapTime != null && lifted.uptimeMillis - previousTapTime < DOUBLE_TAP_TIMEOUT_MS -> {
                        lastTapTime = null
                        onDoubleTap()
                    }

                    else -> lastTapTime = lifted.uptimeMillis
                }
            }
        }
    }
}
