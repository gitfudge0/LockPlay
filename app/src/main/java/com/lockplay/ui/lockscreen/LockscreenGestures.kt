package com.lockplay.ui.lockscreen

import kotlin.math.abs

internal enum class SwipeAxis { Horizontal, Vertical }

internal fun swipeAxis(x: Float, y: Float, slop: Float): SwipeAxis? {
    val width = abs(x)
    val height = abs(y)
    return when {
        width > slop && width > height * 1.25f -> SwipeAxis.Horizontal
        height > slop && height > width * 1.25f -> SwipeAxis.Vertical
        else -> null
    }
}

internal fun shouldDismiss(offsetDp: Float, velocityDpPerSecond: Float): Boolean =
    offsetDp <= -72f || (offsetDp <= -16f && velocityDpPerSecond <= -700f)
