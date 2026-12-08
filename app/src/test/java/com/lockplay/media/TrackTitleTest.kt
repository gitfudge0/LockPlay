package com.lockplay.media

import android.media.session.PlaybackState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackTitleTest {
    private val titles = TrackTitle()

    @Test fun `identified tracks retain titles while same artist can advance to a new track`() {
        assertEquals("First", titles.resolve("a", null, null, "First"))
        assertEquals("First", titles.resolve("a", null, null, "Lyric"))
        assertEquals("Second", titles.resolve("b", null, null, "Second"))
    }

    @Test fun `queue transitions replace a title when the player reuses a media ID`() {
        assertEquals("First", titles.resolve("station", 1, null, "First"))
        assertEquals("Next", titles.resolve("station", 2, null, "Next"))
    }

    @Test fun `queue title repairs an initially missing or dynamic title`() {
        assertEquals("", titles.resolve(null, 7, null, ""))
        assertEquals("Song", titles.resolve(null, 7, "Song", "A line"))
        assertEquals("Song", titles.resolve(null, 7, null, "Another line"))
        assertEquals("Next", titles.resolve(null, 8, null, "Next"))
    }

    @Test fun `anonymous tracks and new sessions do not inherit a title`() {
        assertEquals("First", titles.resolve(null, null, null, "First"))
        assertEquals("Second", titles.resolve(null, null, null, "Second"))
        titles.resolve("1", null, null, "Old")
        titles.clear()
        assertEquals("New", titles.resolve("1", null, null, "New"))
    }

    @Test fun `pause and buffering remain active while terminal states close the screen`() {
        assertTrue(isSessionActive(PlaybackState.STATE_PAUSED))
        assertTrue(isSessionActive(PlaybackState.STATE_BUFFERING))
        assertFalse(isSessionActive(PlaybackState.STATE_STOPPED))
        assertFalse(isSessionActive(PlaybackState.STATE_ERROR))
        assertFalse(isSessionActive(PlaybackState.STATE_NONE))
        assertFalse(isSessionActive(null))
    }
}
