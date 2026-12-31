package com.mab.f2mbox.subdl

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SubDlSearchResponse(
    val status: Boolean = false,
    val results: List<SubDlTitleMatch> = emptyList(),
    val subtitles: List<SubDlSubtitle> = emptyList(),
)

@Serializable
data class SubDlTitleMatch(
    @SerialName("sd_id") val sdId: Long? = null,
    val name: String? = null,
    val type: String? = null,
    @SerialName("imdb_id") val imdbId: String? = null,
    @SerialName("tmdb_id") val tmdbId: Long? = null,
)

@Serializable
data class SubDlSubtitle(
    @SerialName("release_name") val releaseName: String? = null,
    val name: String? = null,
    val lang: String? = null,
    val author: String? = null,
    val url: String? = null,
    @SerialName("n_id") val nId: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val language: String? = null,
    @SerialName("unpack_files") val unpackFiles: List<SubDlUnpackFile> = emptyList(),
)

@Serializable
data class SubDlUnpackFile(
    @SerialName("file_n_id") val fileNId: String? = null,
    val name: String? = null,
    @SerialName("release_name") val releaseName: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val language: String? = null,
    val format: String? = null,
    val url: String? = null,
)