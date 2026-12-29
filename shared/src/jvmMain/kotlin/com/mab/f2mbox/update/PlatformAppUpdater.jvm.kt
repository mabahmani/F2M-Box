package com.mab.f2mbox.update

import java.io.File

actual class PlatformAppUpdater actual constructor() {
    actual val channel: ReleaseChannel = currentReleaseChannel()

    actual fun downloadedFile(fileName: String): File {
        val base = System.getenv("XDG_CACHE_HOME")
            ?.let { File(it) }
            ?.takeIf { it.isDirectory }
            ?: File(System.getProperty("user.home"), ".cache")
        return File(base, "F2MBox/updates/$fileName")
    }

    actual fun installDownloaded(file: File): Result<Unit> = runCatching {
        val path = file.absolutePath
        val os = System.getProperty("os.name", "")
        val command = when {
            os.lowercase().contains("mac") -> listOf("open", path)
            os.lowercase().contains("win") ->
                listOf("rundll32", "url.dll,FileProtocolHandler", path)
            else -> listOf("xdg-open", path)
        }
        try {
            ProcessBuilder(command).start()
        } catch (_: Exception) {
            // Best-effort: installer may still need user action in the folder.
        }
    }
}