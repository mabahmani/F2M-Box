package com.mab.f2mbox.data

import com.mab.f2mbox.scraper.FdlDownloadExtractor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CdnPlaybackTest {

    @Test
    fun `verification token is appended once`() {
        val url = "https://cdn.example/file.mkv"
        assertEquals("$url?v=117060", FdlDownloadExtractor.appendCdnVerificationToken(url, 117060))
        assertEquals(
            "https://cdn.example/file.mkv?v=existing",
            FdlDownloadExtractor.appendCdnVerificationToken(
                "https://cdn.example/file.mkv?v=existing",
                99,
            ),
        )
    }

    @Test
    fun `prepare stream adds token helper`() {
        assertEquals(
            "https://cdn.example/a.mkv?v=5",
            CdnPlayback.withVerificationToken("https://cdn.example/a.mkv", 5L),
        )
    }

    @Test
    fun `playback headers include referer`() {
        assertTrue(CdnPlayback.playbackRequestHeaders()["Referer"]!!.contains("f2mn"))
    }
}