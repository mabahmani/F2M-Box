package com.mab.f2mbox.scraper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DetailExtractorFdlTest {

    @Test
    fun `movie fdl box yields download and play urls per variant`() {
        val html = fixture("scraper/movie-fdl.html")
        val data = DetailExtractor.extractDetail(
            "https://www.f2mn.top/92033/ray-gunn-2026/",
            html,
        )
        assertEquals("movie", data.contentType)
        val variants = data.downloads?.variants.orEmpty()
        assertTrue(variants.size >= 2, "expected dub and sub tabs, got ${variants.size}")
        val dubbed = variants.first { it.variant == "dub" }
        assertTrue(dubbed.qualities.size >= 3, "expected multiple dubbed qualities")
        val link = dubbed.qualities.first().links.first()
        assertNotNull(link.downloadUrl)
        assertTrue(link.downloadUrl!!.contains(".mkv"))
        assertNotNull(link.playUrl)
        assertTrue(link.playUrl!!.contains("playit="))
    }

    @Test
    fun `multi-season series exposes each season with dub and sub variants`() {
        val html = fixture("scraper/series2-fdl.html")
        val data = DetailExtractor.extractDetail(
            "https://www.f2mn.top/series/dexter-resurrection/",
            html,
        )
        assertEquals("series", data.contentType)
        val seasons = data.downloads?.seasons.orEmpty()
        assertEquals(2, seasons.size)
        assertEquals("فصل ۱", seasons[0].name)
        assertEquals("فصل ۲", seasons[1].name)
        assertEquals("به اتمام رسیده", seasons[0].status)
        val season1Variants = seasons[0].variants.map { it.variant }.toSet()
        assertTrue("dub" in season1Variants && "sub" in season1Variants)
        val dubbedS1 = seasons[0].variants.first { it.variant == "dub" }
        assertEquals(10, dubbedS1.qualities.first { it.quality?.startsWith("1080p") == true }.episodes.size)
        val dubbedS2 = seasons[1].variants.first { it.variant == "dub" }
        assertEquals(6, dubbedS2.qualities.first { it.quality?.startsWith("1080p") == true }.episodes.size)
    }

    @Test
    fun `series fdl json yields all quality tiers and episodes`() {
        val html = fixture("scraper/series-fdl.html")
        val data = DetailExtractor.extractDetail(
            "https://www.tejaratban.top/series/harry-potter/",
            html,
        )
        assertEquals("series", data.contentType)
        val seasons = data.downloads?.seasons.orEmpty()
        assertEquals(1, seasons.size)
        val subVariant = seasons.first().variants.first { it.variant == "sub" }
        assertTrue(
            subVariant.qualities.size >= 8,
            "expected every quality button in JSON, got ${subVariant.qualities.size}",
        )
        val episodes = subVariant.qualities.first { it.quality?.contains("720p") == true }.episodes
        assertEquals(2, episodes.size)
        assertNotNull(episodes.first().downloadUrl)
        assertTrue(episodes.first().downloadUrl!!.contains("Harry.Potter.S01E01"))
        assertNotNull(episodes.first().playUrl)
        assertTrue(episodes.first().playUrl!!.contains("playit=f"))
    }

    private fun fixture(name: String): String {
        val stream = checkNotNull(javaClass.classLoader.getResourceAsStream(name)) {
            "missing test resource $name"
        }
        return stream.bufferedReader().readText()
    }
}