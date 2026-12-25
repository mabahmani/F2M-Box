package com.mab.f2mbox.scraper

import com.mab.f2mbox.data.streamUrlForPlayback
import kotlinx.coroutines.runBlocking
import org.junit.Ignore
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Manual / CI smoke: needs outbound HTTPS to Film2Media.
 * Run: `./gradlew :shared:jvmTest --tests 'com.mab.f2mbox.scraper.Film2MediaAnubisLiveTest'`
 */
@Ignore("Live network test — remove @Ignore to verify production Anubis bypass")
class Film2MediaAnubisLiveTest {

    @Test
    fun `detail fetch unlocks fdl downloads`() = runBlocking {
        HtmlCache.clear()
        val client = Film2MediaClient()
        val url = "https://www.f2mn.top/series/dexter-resurrection/"
        val (_, html) = client.fetch(url, bypassCache = true)
        assertFalse(AnubisBypass.isChallengeHtml(html))
        val data = DetailExtractor.extractDetail(url, html)
        val hasEpisodes = data.downloads?.seasons.orEmpty().any { season ->
            season.variants.any { variant ->
                variant.qualities.any { it.episodes.isNotEmpty() }
            }
        }
        assertTrue(hasEpisodes, "expected series episodes after anubis unlock")
        val stream = data.downloads?.seasons?.firstOrNull()
            ?.variants?.firstOrNull()
            ?.qualities?.firstOrNull()
            ?.episodes?.firstOrNull()
            ?.streamUrlForPlayback()
        assertTrue(!stream.isNullOrBlank() && stream.contains(".mkv"))
    }
}