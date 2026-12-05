package com.mab.f2mbox.data

import com.mab.f2mbox.data.remote.EpisodeLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PlaybackContentKeyTest {

    @Test
    fun episodeKeysIncludeSeasonAndEpisode() {
        val ep1 = EpisodeLink(label = "قسمت 01", downloadUrl = "https://cdn/a.mp4")
        val ep2 = EpisodeLink(label = "قسمت 02", downloadUrl = "https://cdn/b.mp4")
        val key1 = playbackEpisodeKey("https://site/s/1", "فصل 1", ep1)
        val key2 = playbackEpisodeKey("https://site/s/1", "فصل 1", ep2)
        assertNotEquals(key1, key2)
        assertEquals("https://site/s/1#فصل 1#قسمت 01", key1)
    }

    @Test
    fun sameEpisodeDifferentSeasonsDoNotCollide() {
        val ep = EpisodeLink(label = "قسمت 01")
        val s1 = playbackEpisodeKey("https://site/s/1", "فصل 1", ep)
        val s2 = playbackEpisodeKey("https://site/s/1", "فصل 2", ep)
        assertNotEquals(s1, s2)
    }

}