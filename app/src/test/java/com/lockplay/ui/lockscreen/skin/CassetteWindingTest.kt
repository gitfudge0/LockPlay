package com.lockplay.ui.lockscreen.skin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CassetteWindingTest {
    @Test
    fun `transfer conserves wound area between the two reels`() {
        val full = tapeRadius(1f)
        val empty = tapeRadius(0f)
        assertTrue(full > empty)
        for (step in 0..100) {
            val progress = step / 100f
            val left = tapeRadius(1f - progress)
            val right = tapeRadius(progress)
            assertEquals(full * full + empty * empty, left * left + right * right, 0.05f)
        }
    }
}
