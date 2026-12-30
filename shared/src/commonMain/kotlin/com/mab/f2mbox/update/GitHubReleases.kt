package com.mab.f2mbox.update

import com.mab.f2mbox.F2mVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

/** Published F2M Box releases on GitHub. */
object GitHubReleaseConfig {
    const val OWNER = "mabahmani"
    const val REPO = "F2M-Box"
    const val LATEST_URL = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"
    val LATEST_PAGE_URL = "https://github.com/$OWNER/$REPO/releases/latest"
    val LATEST_TV_APK_URL =
        "https://github.com/$OWNER/$REPO/releases/latest/download/F2MBox-TV-release.apk"
}

@Serializable
data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    @SerialName("name") val name: String? = null,
    val assets: List<GitHubReleaseAsset> = emptyList(),
) {
    fun displayName(): String = name?.takeIf { it.isNotBlank() } ?: tagName
}

@Serializable
data class GitHubReleaseAsset(
    val name: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String,
    val size: Long = 0L,
)

enum class ReleaseChannel {
    AndroidTv,
    DesktopMac,
    DesktopWindows,
    DesktopLinux,
}

expect fun currentReleaseChannel(): ReleaseChannel

/** Picks the GitHub release asset for this app's channel. */
fun pickReleaseAsset(release: GitHubRelease, channel: ReleaseChannel): GitHubReleaseAsset? {
    val preferred = when (channel) {
        ReleaseChannel.AndroidTv -> listOf(
            "f2mbox-tv-release.apk",
            "f2mbox-tv-debug.apk",
        )
        ReleaseChannel.DesktopMac -> listOf(".dmg")
        ReleaseChannel.DesktopWindows -> listOf(".msi", ".exe")
        ReleaseChannel.DesktopLinux -> listOf(".deb", ".rpm", ".tar.gz")
    }
    for (hint in preferred) {
        val match = release.assets.firstOrNull { asset ->
            val lower = asset.name.lowercase()
            if (hint.startsWith('.')) lower.endsWith(hint) else lower == hint
        }
        if (match != null) return match
    }
    return null
}

/** Strips a leading `v` and compares numeric dot segments. */
fun isRemoteVersionNewer(remoteTag: String, installedName: String): Boolean {
    fun parse(label: String): List<Int> =
        label.trim().removePrefix("v").removePrefix("V")
            .split('.', '-', '_')
            .mapNotNull { part -> part.filter { it.isDigit() }.toIntOrNull() }
            .ifEmpty { listOf(0) }

    val remote = parse(remoteTag)
    val local = parse(installedName)
    val length = maxOf(remote.size, local.size)
    for (index in 0 until length) {
        val r = remote.getOrElse(index) { 0 }
        val l = local.getOrElse(index) { 0 }
        if (r != l) return r > l
    }
    return false
}

/** URLs we publish on each GitHub release when the API is unreachable. */
fun syntheticReleaseAssets(tag: String): List<GitHubReleaseAsset> {
    val encodedTag = tag.trim()
    val base = "https://github.com/${GitHubReleaseConfig.OWNER}/${GitHubReleaseConfig.REPO}/releases/download/$encodedTag"
    val desktopVersion = desktopPackageVersionLabel()
    val arch = System.getProperty("os.arch").orEmpty().lowercase()
    val macArch = if (arch.contains("aarch64") || arch.contains("arm64")) "arm64" else "x64"
    return listOf(
        GitHubReleaseAsset(
            "F2MBox-TV-release.apk",
            "$base/F2MBox-TV-release.apk",
        ),
        GitHubReleaseAsset("F2MBox-$desktopVersion-$macArch.dmg", "$base/F2MBox-$desktopVersion-$macArch.dmg"),
        GitHubReleaseAsset("F2MBox-$desktopVersion-x64.dmg", "$base/F2MBox-$desktopVersion-x64.dmg"),
        GitHubReleaseAsset("F2MBox-$desktopVersion-x64.msi", "$base/F2MBox-$desktopVersion-x64.msi"),
        GitHubReleaseAsset("F2MBox-$desktopVersion-x64.exe", "$base/F2MBox-$desktopVersion-x64.exe"),
        GitHubReleaseAsset("f2mbox-$desktopVersion-amd64.deb", "$base/f2mbox-$desktopVersion-amd64.deb"),
        GitHubReleaseAsset("F2MBox-$desktopVersion-amd64.deb", "$base/F2MBox-$desktopVersion-amd64.deb"),
    ).distinctBy { it.name.lowercase() }
}

/** Matches desktop `f2mDesktopPackageVersion()` (MAJOR.MINOR.BUILD). */
internal fun desktopPackageVersionLabel(): String {
    val segments = F2mVersion.NAME.split('.').mapNotNull { it.toIntOrNull() }
    val major = segments.getOrElse(0) { 1 }
    val minor = segments.getOrElse(1) { 0 }
    return "$major.$minor.${F2mVersion.CODE}"
}

fun parseReleaseTagFromGithubUrl(url: String): String? {
    val marker = "/releases/tag/"
    val index = url.indexOf(marker)
    if (index < 0) return null
    val remainder = url.substring(index + marker.length)
    return remainder.substringBefore('?').substringBefore('#').trim().takeIf { it.isNotEmpty() }
}

fun parseReleaseTagFromDownloadUrl(url: String): String? {
    val marker = "/releases/download/"
    val index = url.indexOf(marker)
    if (index < 0) return null
    val remainder = url.substring(index + marker.length)
    return remainder.substringBefore('/').trim().takeIf { it.isNotEmpty() }
}

class GitHubReleasesClient(
    private val http: OkHttpClient = defaultHttp(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchLatest(): Result<GitHubRelease> = withContext(Dispatchers.IO) {
        fetchViaApi().recoverCatching {
            fetchViaGithubWeb().getOrThrow()
        }
    }

    private fun fetchViaApi(): Result<GitHubRelease> = runCatching {
        val request = apiRequest(GitHubReleaseConfig.LATEST_URL).get().build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("GitHub API ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            json.decodeFromString<GitHubRelease>(body)
        }
    }

    private fun fetchViaGithubWeb(): Result<GitHubRelease> = runCatching {
        val tag = resolveLatestTagViaRedirects() ?: throw IOException("No release tag")
        GitHubRelease(
            tagName = tag,
            name = null,
            assets = syntheticReleaseAssets(tag),
        )
    }

    /**
     * Follows GitHub's web redirects (works when [api.github.com] is filtered
     * but [github.com] is reachable).
     */
    private fun resolveLatestTagViaRedirects(): String? {
        val pageRequest = webRequest(GitHubReleaseConfig.LATEST_PAGE_URL).get().build()
        http.newCall(pageRequest).execute().use { response ->
            if (!response.isSuccessful) throw IOException("GitHub web ${response.code}")
            parseReleaseTagFromGithubUrl(response.request.url.toString())?.let { return it }
        }
        val apkLatest =
            "https://github.com/${GitHubReleaseConfig.OWNER}/${GitHubReleaseConfig.REPO}/releases/latest/download/F2MBox-TV-release.apk"
        val apkRequest = webRequest(apkLatest).get().build()
        http.newCall(apkRequest).execute().use { response ->
            response.body?.close()
            if (response.isSuccessful || response.code in 300..399) {
                parseReleaseTagFromDownloadUrl(response.request.url.toString())?.let { return it }
            }
        }
        return null
    }

    suspend fun downloadAsset(
        asset: GitHubReleaseAsset,
        destination: java.io.File,
        onProgress: (loaded: Long, total: Long?) -> Unit = { _, _ -> },
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val request = webRequest(asset.browserDownloadUrl).get().build()
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Download ${response.code}")
                val body = response.body ?: throw IOException("Empty body")
                val total = asset.size.takeIf { it > 0 } ?: body.contentLength().takeIf { it >= 0 }
                destination.parentFile?.mkdirs()
                destination.outputStream().use { out ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        var loaded = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                            loaded += read
                            onProgress(loaded, total)
                        }
                    }
                }
            }
        }
    }

    private fun apiRequest(url: String): Request.Builder = Request.Builder()
        .url(url)
        .header("Accept", "application/vnd.github+json")
        .header("X-GitHub-Api-Version", "2022-11-28")
        .header("User-Agent", userAgent())

    private fun webRequest(url: String): Request.Builder = Request.Builder()
        .url(url)
        .header("User-Agent", userAgent())
        .header("Accept", "text/html,application/json")

    companion object {
        fun userAgent(): String =
            "F2M-Box/${installedVersionNameForUpdate()} (+https://github.com/${GitHubReleaseConfig.OWNER}/${GitHubReleaseConfig.REPO})"

        fun defaultHttp(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(45, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
            .build()
    }
}

fun isTlsFailure(error: Throwable): Boolean {
    var current: Throwable? = error
    while (current != null) {
        if (current is SSLException) return true
        val msg = current.message.orEmpty().lowercase()
        if (msg.contains("chain validation") || msg.contains("certificate")) return true
        current = current.cause
    }
    return false
}

/** Browser fallback when in-app TLS to GitHub fails on this device. */
fun releaseBrowserFallbackUrl(): String = when (currentReleaseChannel()) {
    ReleaseChannel.AndroidTv -> GitHubReleaseConfig.LATEST_TV_APK_URL
    else -> GitHubReleaseConfig.LATEST_PAGE_URL
}

fun describeUpdateCheckFailure(error: Throwable): String {
    val message = error.message?.trim().orEmpty()
    return when (error) {
        is UnknownHostException -> "DNS lookup failed${message.takeIf { it.isNotEmpty() }?.let { ": $it" } ?: ""}"
        is SocketTimeoutException -> "Timed out waiting for GitHub"
        is SSLException -> tlsFailureMessage(message)
        else -> when {
            message.contains("chain validation", ignoreCase = true) ||
                message.contains("Certificate", ignoreCase = true) ->
                tlsFailureMessage(message)
            else -> message.ifEmpty { error::class.simpleName ?: "unknown error" }
        }
    }
}

private fun tlsFailureMessage(detail: String): String {
    val suffix = detail.trim().takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
    return "Secure connection to GitHub failed$suffix. Check the device date, try a VPN, or open the release in a browser."
}