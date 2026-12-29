package com.mab.f2mbox.update

import com.mab.f2mbox.ui.home.defaultHomeStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GitHubReleasesTest {

    @Test
    fun `pick apk on android channel`() {
        val release = GitHubRelease(
            tagName = "v1.8",
            name = "F2M Box v1.8",
            assets = listOf(
                GitHubReleaseAsset("F2MBox-TV-release.apk", "https://example/apk"),
            ),
        )
        val asset = pickReleaseAsset(release, ReleaseChannel.AndroidTv)
        assertNotNull(asset)
        assertEquals("F2MBox-TV-release.apk", asset.name)
    }

    @Test
    fun `version compare ignores leading v`() {
        assertTrue(isRemoteVersionNewer("v1.9", "1.8"))
        assertFalse(isRemoteVersionNewer("v1.8", "1.8"))
        assertFalse(isRemoteVersionNewer("v1.7", "1.8.0"))
    }

    @Test
    fun `parse tag from release page url`() {
        assertEquals(
            "v1.8",
            parseReleaseTagFromGithubUrl("https://github.com/mabahmani/F2M-Box/releases/tag/v1.8"),
        )
    }

    @Test
    fun `parse tag from download redirect url`() {
        assertEquals(
            "v1.8",
            parseReleaseTagFromDownloadUrl(
                "https://github.com/mabahmani/F2M-Box/releases/download/v1.8/F2MBox-TV-release.apk",
            ),
        )
    }

    @Test
    fun `detects chain validation as tls failure`() {
        val error = javax.net.ssl.SSLHandshakeException("Chain validation failed")
        assertTrue(isTlsFailure(error))
    }

    @Test
    fun `download progress shows one percent sign`() {
        val line = defaultHomeStrings().formatUpdateDownloading("F2MBox-TV-release.apk", 45)
        assertEquals("Downloading F2MBox-TV-release.apk (45%)…\u200E", line)
    }

    @Test
    fun `synthetic assets include apk`() {
        val apk = syntheticReleaseAssets("v1.8")
            .first { it.name == "F2MBox-TV-release.apk" }
        assertTrue(apk.browserDownloadUrl.contains("F2MBox-TV-release.apk"))
    }
}