package com.lockplay.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class LyricsTest {

    @Test
    fun `EMPTY has no source`() {
        assertEquals(LyricsSource.None, Lyrics.EMPTY.source)
    }

    @Test
    fun `source defaults to None when not specified`() {
        val lyrics = Lyrics(LyricsStatus.NotFound, emptyList(), "")
        assertEquals(LyricsSource.None, lyrics.source)
    }

    @Test
    fun `different versions and local sources have distinct lookup identities`() {
        val recording = LyricsLookup("Song", "Artist", "Album", 180_000, "")
        assertNotEquals(recording, recording.copy(durationMs = 185_000))
        assertNotEquals(recording, recording.copy(album = "Live set"))
        assertNotEquals(recording, recording.copy(title = "Song (live)"))
        assertNotEquals(recording, recording.copy(folderUri = "content://lyrics"))
    }

    @Test
    fun `offline retries back off to a bounded interval`() {
        assertEquals(listOf(5_000L, 10_000L, 20_000L, 40_000L, 60_000L, 60_000L), (0..5).map(::lyricsRetryDelayMs))
        assertEquals(60_000L, lyricsRetryDelayMs(Int.MAX_VALUE))
    }
}
