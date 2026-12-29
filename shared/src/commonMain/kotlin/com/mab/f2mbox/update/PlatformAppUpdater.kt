package com.mab.f2mbox.update

import java.io.File

/**
 * Platform hook: where release files are stored and how the OS installs them.
 */
expect class PlatformAppUpdater() {
    val channel: ReleaseChannel
    fun downloadedFile(fileName: String): File
    fun installDownloaded(file: File): Result<Unit>
}