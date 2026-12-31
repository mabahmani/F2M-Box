package com.mab.f2mbox.data

import com.mab.f2mbox.data.remote.EpisodeLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SubtitleSearchContextTest {

    @Test
    fun fromEpisode_parsesSeasonEpisodeFromFileName() {
        val episode = EpisodeLink(
            label = "قسمت 3",
            filename = "Show.S02E03.720p.mkv",
            downloadUrl = null,
            playUrl = null,
        )
        val ctx = SubtitleSearchContexts.fromEpisode(episode, seasonName = "فصل 2")
        assertNotNull(ctx)
        assertEquals(SubtitleMediaType.TV, ctx.mediaType)
        assertEquals(2, ctx.season)
        assertEquals(3, ctx.episode)
    }

    @Test
    fun fromStreamUrl_movieUsesFileNameOnly() {
        val ctx = SubtitleSearchContexts.fromStreamUrl(
            "https://cdn.example/files/Inception.2010.1080p.mkv?token=1",
            downloadsType = "movie",
        )
        assertNotNull(ctx)
        assertEquals(SubtitleMediaType.MOVIE, ctx.mediaType)
        assertEquals("Inception.2010.1080p.mkv", ctx.fileName)
    }
}