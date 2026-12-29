package com.mab.f2mbox.update

import android.content.Intent
import androidx.core.net.toUri

actual fun openReleaseUrl(url: String): Boolean {
    val context = AppUpdaterContextHolder.context ?: return false
  return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}