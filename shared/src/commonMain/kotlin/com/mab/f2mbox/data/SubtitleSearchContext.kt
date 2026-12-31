package com.mab.f2mbox.data

import com.mab.f2mbox.data.remote.EpisodeLink

/**
 * Parameters passed into the player so SubDL search can use the same release
 * name and TV season/episode as the stream the user started.
 */
data class SubtitleSearchContext(
    val fileName: String,
    val mediaType: SubtitleMediaType,
    val season: Int? = null,
    val episode: Int? = null,
)

enum class SubtitleMediaType {
    MOVIE,
    TV,
}

fun SubtitleMediaType.subDlType(): String = when (this) {
    SubtitleMediaType.MOVIE -> "movie"
    SubtitleMediaType.TV -> "tv"
}

object SubtitleSearchContexts {
    private val seasonEpisodeInName =
        Regex("""(?i)(?:^|[.\-_ ])S(\d{1,2})E(\d{1,2})(?:[.\-_ ]|$)""")

    fun fromStreamUrl(
        streamUrl: String,
        downloadsType: String?,
    ): SubtitleSearchContext? {
        val fileName = fileNameFromUrl(streamUrl) ?: return null
        val fromName = seasonEpisodeInName.find(fileName)
        val isSeries = downloadsType.equals("series", ignoreCase = true) ||
            fromName != null
        return if (isSeries) {
            SubtitleSearchContext(
                fileName = fileName,
                mediaType = SubtitleMediaType.TV,
                season = fromName?.groupValues?.get(1)?.toIntOrNull(),
                episode = fromName?.groupValues?.get(2)?.toIntOrNull(),
            )
        } else {
            SubtitleSearchContext(
                fileName = fileName,
                mediaType = SubtitleMediaType.MOVIE,
            )
        }
    }

    fun fromEpisode(
        episode: EpisodeLink,
        seasonName: String?,
    ): SubtitleSearchContext? {
        val fileName = episode.filename?.takeIf { it.isNotBlank() }
            ?: episode.downloadUrl?.let { fileNameFromUrl(it) }
            ?: episode.playUrl?.let { fileNameFromUrl(it) }
            ?: return null
        val fromName = seasonEpisodeInName.find(fileName)
        return SubtitleSearchContext(
            fileName = fileName,
            mediaType = SubtitleMediaType.TV,
            season = fromName?.groupValues?.get(1)?.toIntOrNull()
                ?: firstIntIn(seasonName),
            episode = fromName?.groupValues?.get(2)?.toIntOrNull()
                ?: firstIntIn(episode.label),
        )
    }

    private fun fileNameFromUrl(url: String): String? =
        url.substringAfterLast('/').substringBefore('?').takeIf { it.isNotEmpty() }

    private fun firstIntIn(text: String?): Int? {
        if (text.isNullOrBlank()) return null
        val normalized = text.map { ch ->
            when (ch) {
                '۰', '٠' -> '0'
                '۱', '١' -> '1'
                '۲', '٢' -> '2'
                '۳', '٣' -> '3'
                '۴', '٤' -> '4'
                '۵', '٥' -> '5'
                '۶', '٦' -> '6'
                '۷', '٧' -> '7'
                '۸', '٨' -> '8'
                '۹', '٩' -> '9'
                else -> ch
            }
        }.joinToString("")
        return Regex("""(\d+)""").find(normalized)?.groupValues?.get(1)?.toIntOrNull()
    }
}