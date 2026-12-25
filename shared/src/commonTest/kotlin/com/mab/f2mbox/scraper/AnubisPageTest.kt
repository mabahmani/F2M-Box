package com.mab.f2mbox.scraper

import kotlin.test.Test
import kotlin.test.assertTrue

class AnubisPageTest {
    @Test
    fun `anubis challenge html yields no download variants`() {
        val html = javaClass.classLoader.getResourceAsStream("scraper/anubis-challenge.html")!!.bufferedReader().readText()
        val data = DetailExtractor.extractDetail("https://www.f2mn.top/series/dexter-resurrection/", html)
        val empty = data.downloads?.variants.orEmpty().isEmpty() && data.downloads?.seasons.orEmpty().isEmpty()
        assertTrue(empty, "challenge page must not fake downloads")
        assertTrue(FdlDownloadExtractor.isAnubisChallenge(html))
    }
}
