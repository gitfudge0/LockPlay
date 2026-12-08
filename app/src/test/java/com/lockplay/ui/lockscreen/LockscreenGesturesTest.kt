package com.lockplay.ui.lockscreen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockscreenGesturesTest {
    @Test
    fun `defer tiny and diagonal drags until a clear axis emerges`() {
        assertNull(swipeAxis(5f, 0f, 8f))
        assertNull(swipeAxis(20f, -21f, 8f))
        assertEquals(SwipeAxis.Horizontal, swipeAxis(-40f, -21f, 8f))
        assertEquals(SwipeAxis.Vertical, swipeAxis(20f, -40f, 8f))
    }

    @Test
    fun `deliberate upward drag or flick dismisses`() {
        assertTrue(shouldDismiss(-72f, 0f))
        assertTrue(shouldDismiss(-20f, -800f))
        assertFalse(shouldDismiss(-5f, -1000f))
        assertFalse(shouldDismiss(-20f, -100f))
    }

    @Test
    fun `reversing the drag below threshold cancels a dismissal`() {
        assertFalse(shouldDismiss(-30f, 700f))
        assertFalse(shouldDismiss(20f, 800f))
    }
}
