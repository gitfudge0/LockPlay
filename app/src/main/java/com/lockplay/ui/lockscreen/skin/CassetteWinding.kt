package com.lockplay.ui.lockscreen.skin

import kotlin.math.sqrt

/** Tape length is proportional to the cross-sectional area wound around the core. */
internal fun tapeRadius(fill: Float): Float {
    val core = 132f
    val full = 390f
    return sqrt(core * core + fill * (full * full - core * core))
}
