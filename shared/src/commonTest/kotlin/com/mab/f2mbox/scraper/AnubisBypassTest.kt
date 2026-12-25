package com.mab.f2mbox.scraper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AnubisBypassTest {

    @Test
    fun `known fast pow sample`() {
        val (nonce, hex) = AnubisBypass.solveFastPow("deadbeef", 4)
        assertTrue(hex.startsWith("0000"))
        assertEquals(hex, sha256("deadbeef$nonce"))
    }

    @Test
    fun `parses challenge block from fixture`() {
        val html = javaClass.classLoader
            .getResourceAsStream("scraper/anubis-challenge.html")!!
            .bufferedReader()
            .readText()
        val payload = AnubisBypass.parseChallengePayload(html)
        assertNotNull(payload)
        assertEquals(2, payload.challenge.difficulty)
        assertNotNull(payload.challenge.randomData)
    }

    @Test
    fun `fixture challenge is detected`() {
        val html = javaClass.classLoader
            .getResourceAsStream("scraper/anubis-challenge.html")!!
            .bufferedReader()
            .readText()
        assertTrue(AnubisBypass.isChallengeHtml(html))
        assertFalse(AnubisBypass.isChallengeHtml("<html><body>ok</body></html>"))
    }

    private fun sha256(text: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(text.toByteArray(Charsets.UTF_8))
        val hex = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            hex.append("%02x".format(b))
        }
        return hex.toString()
    }
}