package com.mab.f2mbox.data

import com.mab.f2mbox.data.remote.EpisodeLink
import com.mab.f2mbox.data.remote.MovieData

/** Detail page url used as the stable id for a movie (not the stream link). */
fun playbackDetailPageKey(data: MovieData): String =
    data.url?.trim()?.takeIf { it.isNotEmpty() }
        ?: data.canonicalUrl?.trim()?.takeIf { it.isNotEmpty() }
        ?: ""

/**
 * Resume id for one series episode: detail url, optional season name, then an
 * episode id (label, filename, or stream url only as a last resort). Movies
 * use [playbackDetailPageKey] alone.
 */
fun playbackEpisodeKey(
    detailKey: String,
    seasonName: String?,
    episode: EpisodeLink,
): String {
    val episodePart = episodeIdentity(episode)
        ?: return playbackContentKeyOrStream(
            detailKey,
            episode.downloadUrl ?: episode.playUrl.orEmpty(),
        )
    val parts = buildList {
        if (detailKey.isNotEmpty()) add(detailKey)
        seasonName?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
        add(episodePart)
    }
    return parts.joinToString("#")
}

private fun episodeIdentity(episode: EpisodeLink): String? =
    episode.label?.trim()?.takeIf { it.isNotEmpty() }
        ?: episode.filename?.trim()?.takeIf { it.isNotEmpty() }
        ?: episode.downloadUrl?.trim()?.takeIf { it.isNotEmpty() }
        ?: episode.playUrl?.trim()?.takeIf { it.isNotEmpty() }

fun playbackTrailerKey(detailKey: String): String =
    if (detailKey.isEmpty()) "" else "$detailKey#trailer"

fun playbackContentKeyOrStream(detailKey: String, streamUrl: String): String =
    detailKey.ifEmpty { streamUrl }