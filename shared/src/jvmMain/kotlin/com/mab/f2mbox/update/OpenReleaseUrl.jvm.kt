package com.mab.f2mbox.update

actual fun openReleaseUrl(url: String): Boolean {
    val os = System.getProperty("os.name", "")
    val command = when {
        os.lowercase().contains("mac") -> listOf("open", url)
        os.lowercase().contains("win") ->
            listOf("rundll32", "url.dll,FileProtocolHandler", url)
        else -> listOf("xdg-open", url)
    }
    return runCatching {
        ProcessBuilder(command).start()
        true
    }.getOrDefault(false)
}