package com.mab.f2mbox.desktop.scraper

import com.mab.f2mbox.data.remote.ListData
import com.mab.f2mbox.data.remote.SectionItem
import com.mab.f2mbox.scraper.ScraperDefaults
import com.mab.f2mbox.scraper.SearchExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchExtractorTest {

    @Test
    fun extract_parsesTopLevelJsonArray() {
        val payload = """
            [
              {
                "post_id": 12380,
                "title": "<em>Da</em>rk Winds",
                "url": "/series/dark-winds/",
                "image": "/wp-content/uploads/poster.jpg",
                "year": 2022,
                "rating": 8,
                "votes": 21779,
                "meta_data": "سریال - 2022",
                "is_dubbled": false,
                "is_hardsub": true
              }
            ]
        """.trimIndent()
        val data = SearchExtractor.extract(
            baseUrlsafe = "https://www.f2mn.top/",
            query = "da",
            payload = payload,
            sort = ScraperDefaults.DEFAULT_SORT,
        )
        assertEquals(1, data.items.size)
        val hit = data.items.single()
        assertEquals("12380", hit.postId)
        assertEquals("Dark Winds", hit.title)
        assertEquals(listOf("زیرنویس چسبیده"), hit.formats)
    }

    @Test
    fun mergeQuickSearchAhead_putsQuickFirstAndDedupesByUrl() {
        val quick = SectionItem(title = "A", url = "https://site/a")
        val html = ListData(
            items = listOf(
                SectionItem(title = "A duplicate", url = "https://site/a"),
                SectionItem(title = "B", url = "https://site/b"),
            ),
        )
        val merged = SearchExtractor.mergeQuickSearchAhead(html, listOf(quick))
        assertEquals(listOf("https://site/a", "https://site/b"), merged.items.map { it.url })
        assertEquals("A", merged.items.first().title)
    }

    @Test
    fun toSectionItem_mapsPosterAndFormats() {
        val item = SearchExtractor.SearchItem(
            postId = "1",
            title = "Title",
            titleFa = "عنوان",
            url = "https://site/t",
            poster = SearchExtractor.ImageRefUrl(url = "https://site/p.jpg"),
            year = 2020,
            rating = 7.5,
            formats = listOf("دوبله فارسی"),
            statusText = "فیلم - 2020",
        )
        val section = SearchExtractor.toSectionItem(item)
        requireNotNull(section)
        assertEquals("Title", section.title)
        assertEquals("عنوان", section.linkTitle)
        assertEquals("https://site/p.jpg", section.poster?.url)
        assertTrue(section.formats.isNotEmpty())
    }
}