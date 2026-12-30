package com.mab.f2mbox.update

import android.os.Build
import com.mab.f2mbox.F2mVersion
import android.content.pm.PackageManager

actual fun installedVersionNameForUpdate(): String {
    val ctx = AppUpdaterContextHolder.context ?: return F2mVersion.NAME
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ctx.packageManager.getPackageInfo(
            ctx.packageName,
            PackageManager.PackageInfoFlags.of(0),
        )
    } else {
        @Suppress("DEPRECATION")
        ctx.packageManager.getPackageInfo(ctx.packageName, 0)
    }
    return info.versionName?.takeIf { it.isNotBlank() } ?: F2mVersion.NAME
}