package com.mab.f2mbox.update

import android.content.Intent
import androidx.core.content.FileProvider
import com.mab.f2mbox.update.AppUpdaterContextHolder.context
import java.io.File

actual class PlatformAppUpdater actual constructor() {
    actual val channel: ReleaseChannel = ReleaseChannel.AndroidTv

    actual fun downloadedFile(fileName: String): File {
        val ctx = context ?: error("App not ready")
        return File(ctx.cacheDir, "updates/$fileName")
    }

    actual fun installDownloaded(file: File): Result<Unit> = runCatching {
        val ctx = context ?: error("App not ready")
        val uri = FileProvider.getUriForFile(
            ctx,
            "${ctx.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(intent)
    }
}

/** Set from [com.mab.f2mbox.MainActivity] before Compose runs updates. */
object AppUpdaterContextHolder {
    var context: android.content.Context? = null
}