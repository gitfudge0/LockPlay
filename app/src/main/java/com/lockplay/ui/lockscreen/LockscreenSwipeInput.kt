package com.lockplay.ui.lockscreen

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import kotlin.math.abs

internal fun Modifier.lockscreenSwipes(
    skinId: String,
    overlayOpen: Boolean,
    flipEnabled: Boolean,
    onArtwork: (Offset) -> Boolean,
    inDismissArea: (Offset) -> Boolean,
    onDrag: (Float) -> Unit,
    onRelease: () -> Unit,
    onDismiss: () -> Unit,
    onFlip: () -> Unit,
): Modifier = pointerInput(skinId, overlayOpen, flipEnabled) {
    try {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val canDismiss = !overlayOpen || inDismissArea(down.position)
            val canFlip = flipEnabled && (overlayOpen || onArtwork(down.position))
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            var axis: SwipeAxis? = null
            // The list gets first refusal outside the overlay's dedicated dismissal strip.
            val pass = if (canDismiss) PointerEventPass.Initial else PointerEventPass.Main
            while (true) {
                val event = awaitPointerEvent(pass)
                val change = event.changes.singleOrNull()
                if (change == null || change.id != down.id || change.isConsumed) break
                val delta = change.position - down.position
                tracker.addPosition(change.uptimeMillis, change.position)
                if (axis == null) {
                    axis = swipeAxis(delta.x, delta.y, viewConfiguration.touchSlop)
                }
                when (axis) {
                    SwipeAxis.Vertical -> {
                        if (!canDismiss) break
                        change.consume()
                        if (change.pressed) {
                            onDrag(delta.y.coerceAtMost(0f))
                        } else if (shouldDismiss(delta.y / density, tracker.calculateVelocity().y / density)) {
                            onDismiss()
                        }
                    }

                    SwipeAxis.Horizontal -> {
                        if (!canFlip) break
                        change.consume()
                        if (!change.pressed && abs(delta.x) >= 32.dp.toPx()) onFlip()
                    }

                    null -> Unit
                }
                if (!change.pressed) break
            }
            onRelease()
        }
    } finally {
        onRelease()
    }
}
