package com.mab.f2mbox.data

import com.mab.f2mbox.data.remote.DownloadLink
import com.mab.f2mbox.data.remote.EpisodeLink

/** Direct CDN file suitable for ExoPlayer / VLC — not the site's `playit=` page. */
fun directStreamUrl(downloadUrl: String?, playUrl: String? = null): String? {
    downloadUrl?.trim()?.takeIf { isDirectMediaUrl(it) }?.let { return it }
    return null
}

fun DownloadLink.streamUrlForPlayback(): String? = directStreamUrl(downloadUrl, playUrl)

fun EpisodeLink.streamUrlForPlayback(): String? = directStreamUrl(downloadUrl, playUrl)

private fun isDirectMediaUrl(url: String): Boolean {
    if (url.isEmpty() || url.contains("playit=", ignoreCase = true)) return false
    val lower = url.lowercase()
    return lower.contains(".mkv") ||
        lower.contains(".mp4") ||
        lower.contains(".m4v") ||
        lower.contains(".webm")
}