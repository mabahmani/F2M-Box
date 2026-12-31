package com.mab.f2mbox.subdl

import com.mab.f2mbox.data.SubtitleMediaType
import com.mab.f2mbox.data.SubtitleSearchContext
import com.mab.f2mbox.data.subDlType
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Thin client for SubDL subtitle search. Download is wired separately.
 */
class SubDlClient(
    private val http: OkHttpClient = defaultHttp(),
) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun search(
        context: SubtitleSearchContext,
        languages: List<String>,
        apiKey: String,
    ): SubDlSearchResponse = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "SubDL API key is missing" }
        require(languages.isNotEmpty()) { "At least one language is required" }

        val normalizedLanguages = languages
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
        require(normalizedLanguages.isNotEmpty()) { "At least one language is required" }

        val url = API_BASE.toHttpUrl().newBuilder()
            .addQueryParameter("file_name", context.fileName)
            .addQueryParameter("type", context.mediaType.subDlType())
            .addQueryParameter("languages", normalizedLanguages.joinToString(","))
            .addQueryParameter("unpack", "1")
            .apply {
                if (context.mediaType == SubtitleMediaType.TV) {
                    context.season?.let { addQueryParameter("season", it.toString()) }
                    context.episode?.let { addQueryParameter("episode", it.toString()) }
                }
            }
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "application/json")
            .get()
            .build()

        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw SubDlException(
                    "SubDL search failed (HTTP ${response.code}): ${body.take(200)}",
                )
            }
            val parsed = json.decodeFromString(SubDlSearchResponse.serializer(), body)
            if (!parsed.status) {
                throw SubDlException("SubDL search returned status=false")
            }
            parsed
        }
    }

    /**
     * Downloads one subtitle as plain SRT ([format] = `file`).
     * [nId] is the search result's `n_id`, not a `file_n_id`.
     */
    suspend fun downloadSrt(
        nId: String,
        apiKey: String,
    ): String = withContext(Dispatchers.IO) {
        require(nId.isNotBlank()) { "SubDL n_id is missing" }
        require(apiKey.isNotBlank()) { "SubDL API key is missing" }
        val url = "$DOWNLOAD_BASE/${nId.trim()}/download".toHttpUrl().newBuilder()
            .addQueryParameter("format", "file")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "text/plain, application/octet-stream, */*")
            .get()
            .build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw SubDlException(
                    "SubDL download failed (HTTP ${response.code}): ${body.take(200)}",
                )
            }
            if (body.isBlank()) {
                throw SubDlException("SubDL download returned an empty file")
            }
            body
        }
    }

    class SubDlException(message: String) : IOException(message)

    private companion object {
        const val API_BASE = "https://api.subdl.com/api/v2/subtitles/search"
        const val DOWNLOAD_BASE = "https://api.subdl.com/api/v2/subtitles"

        fun defaultHttp(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()
    }
}