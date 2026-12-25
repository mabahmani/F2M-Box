package com.mab.f2mbox.scraper

import java.net.URLEncoder
import java.security.MessageDigest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Film2Media sits behind [Anubis](https://github.com/TecharoHQ/anubis) bot
 * protection. Plain HTTP clients get a short challenge page (often HTTP 403)
 * until they solve a SHA-256 proof-of-work and call `pass-challenge`.
 */
object AnubisBypass {

    private const val CHALLENGE_MARKER = "id=\"anubis_challenge\""
    private const val PASS_PATH = "/.within.website/x/cmd/anubis/api/pass-challenge"

    private val json = Json { ignoreUnknownKeys = true }

    fun isChallengeHtml(html: String): Boolean =
        html.contains(CHALLENGE_MARKER) ||
            (html.length < 32_000 && html.contains("anubis-main"))

    /**
     * Solves the embedded challenge and returns the real page HTML (same as a
     * browser after the check completes). Uses [client]'s cookie jar — the
     * verification cookie from the challenge response must be present.
     */
    fun unlockPage(client: OkHttpClient, pageUrl: String, challengeHtml: String): String {
        val payload = parseChallengePayload(challengeHtml)
            ?: throw ScrapeException("Anubis challenge JSON missing on $pageUrl")
        val challenge = payload.challenge
        val difficulty = challenge.difficulty ?: payload.rules?.difficulty
            ?: throw ScrapeException("Anubis challenge has no difficulty")
        val randomData = challenge.randomData
            ?: throw ScrapeException("Anubis challenge has no randomData")
        val id = challenge.id
            ?: throw ScrapeException("Anubis challenge has no id")

        val started = System.nanoTime()
        val (nonce, responseHex) = solveFastPow(randomData, difficulty)
        val elapsedMs = ((System.nanoTime() - started) / 1_000_000).coerceAtLeast(1)

        val origin = pageUrl.toHttpUrl().let { "${it.scheme}://${it.host}" }
        val passUrl = buildPassChallengeUrl(
            origin = origin,
            id = id,
            responseHex = responseHex,
            nonce = nonce,
            redir = pageUrl,
            elapsedMs = elapsedMs,
        )
        ScraperLog.log("anubis: solved difficulty=$difficulty nonce=$nonce (${elapsedMs}ms)")

        val request = Request.Builder()
            .url(passUrl)
            .header("User-Agent", ScraperDefaults.DEFAULT_USER_AGENT)
            .get()
            .build()
        client.newCall(request).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful && !isChallengeHtml(body)) {
                throw ScrapeException("Anubis pass-challenge HTTP ${res.code} for $pageUrl")
            }
            if (isChallengeHtml(body)) {
                throw ScrapeException("Anubis pass-challenge did not unlock $pageUrl")
            }
            ScraperLog.log("anubis: unlocked ${body.length} bytes for $pageUrl")
            return body
        }
    }

    internal fun parseChallengePayload(html: String): AnubisChallengePayload? {
        val start = html.indexOf(CHALLENGE_MARKER)
        if (start < 0) return null
        val jsonStart = html.indexOf('>', start)
        if (jsonStart < 0) return null
        val jsonEnd = html.indexOf("</script>", jsonStart)
        if (jsonEnd < 0) return null
        val raw = html.substring(jsonStart + 1, jsonEnd).trim()
        if (raw.isEmpty()) return null
        return runCatching { json.decodeFromString<AnubisChallengePayload>(raw) }.getOrNull()
    }

    internal fun solveFastPow(randomData: String, difficulty: Int): Pair<Long, String> {
        require(difficulty in 1..64) { "difficulty out of range: $difficulty" }
        val prefix = "0".repeat(difficulty)
        val digest = MessageDigest.getInstance("SHA-256")
        var nonce = 0L
        while (nonce < Long.MAX_VALUE) {
            digest.reset()
            digest.update(randomData.toByteArray(Charsets.UTF_8))
            digest.update(nonce.toString().toByteArray(Charsets.UTF_8))
            val hex = digest.digest().toHexString()
            if (hex.startsWith(prefix)) {
                return nonce to hex
            }
            nonce++
        }
        throw ScrapeException("Anubis PoW search exhausted")
    }

    private fun buildPassChallengeUrl(
        origin: String,
        id: String,
        responseHex: String,
        nonce: Long,
        redir: String,
        elapsedMs: Long,
    ): String {
        fun enc(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())
        val query = buildList {
            add("id=${enc(id)}")
            add("response=${enc(responseHex)}")
            add("nonce=${enc(nonce.toString())}")
            add("redir=${enc(redir)}")
            add("elapsedTime=${enc(elapsedMs.toString())}")
        }.joinToString("&")
        return origin.trimEnd('/') + PASS_PATH + '?' + query
    }

    private fun ByteArray.toHexString(): String {
        val out = CharArray(size * 2)
        val hex = "0123456789abcdef"
        for (i in indices) {
            val v = this[i].toInt() and 0xff
            out[i * 2] = hex[v ushr 4]
            out[i * 2 + 1] = hex[v and 0x0f]
        }
        return String(out)
    }

    @Serializable
    internal data class AnubisChallengePayload(
        val rules: AnubisRules? = null,
        val challenge: AnubisChallengeBody,
    )

    @Serializable
    internal data class AnubisRules(
        val algorithm: String? = null,
        val difficulty: Int? = null,
    )

    @Serializable
    internal data class AnubisChallengeBody(
        val id: String? = null,
        @SerialName("randomData") val randomData: String? = null,
        val difficulty: Int? = null,
        val method: String? = null,
    )
}