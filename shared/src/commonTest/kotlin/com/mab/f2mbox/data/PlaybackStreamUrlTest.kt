package com.mab.f2mbox.data

import com.mab.f2mbox.data.remote.EpisodeLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaybackStreamUrlTest {

    @Test
    fun `prefers mkv download over playit page`() {
        val ep = EpisodeLink(
            downloadUrl = "https://cdn.example/a.mkv?v=1",
            playUrl = "https://site.example/x?playit=f123",
        )
        assertEquals("https://cdn.example/a.mkv?v=1", ep.streamUrlForPlayback())
    }

    @Test
    fun `does not play playit-only entries`() {
        val ep = EpisodeLink(
            downloadUrl = null,
            playUrl = "https://site.example/x?playit=f123",
        )
        assertNull(ep.streamUrlForPlayback())
    }
}