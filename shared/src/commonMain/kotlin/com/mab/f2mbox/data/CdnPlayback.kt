package com.mab.f2mbox.data

import com.mab.f2mbox.scraper.ScraperDefaults
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Normalises Film2Media CDN links before handing them to a player: optional
 * `?v=` token and resolving the abrtech → swiftcloud redirect to a direct URL.
 */
object CdnPlayback {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun withVerificationToken(url: String, verificationId: Long?): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return trimmed
        if (trimmed.contains("?v=", ignoreCase = true)) return trimmed
        val id = verificationId ?: return trimmed
        if (id <= 0) return trimmed
        val separator = if ('?' in trimmed) '&' else '?'
        return "$trimmed${separator}v=$id"
    }

    /**
     * Follows CDN redirects and returns the final stream URL. On failure
     * returns [url] unchanged so playback can still be attempted.
     */
    fun resolveRedirectUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return trimmed
        return runCatching {
            val request = Request.Builder()
                .url(trimmed)
                .header("User-Agent", ScraperDefaults.DEFAULT_USER_AGENT)
                .header("Referer", ScraperDefaults.PLAYBACK_REFERER)
                .header("Range", "bytes=0-0")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                    return trimmed
                }
                response.request.url.toString()
            }
        }.getOrDefault(trimmed)
    }

    fun prepareStreamUrl(rawUrl: String, verificationId: Long? = null): String {
        val withToken = withVerificationToken(rawUrl, verificationId)
        return resolveRedirectUrl(withToken)
    }

    /** Request headers players should send on every segment fetch. */
    fun playbackRequestHeaders(): Map<String, String> = mapOf(
        "User-Agent" to ScraperDefaults.DEFAULT_USER_AGENT,
        "Referer" to ScraperDefaults.PLAYBACK_REFERER,
    )
}