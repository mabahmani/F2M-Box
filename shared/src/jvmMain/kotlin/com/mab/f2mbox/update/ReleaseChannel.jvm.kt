package com.mab.f2mbox.update

actual fun currentReleaseChannel(): ReleaseChannel {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    return when {
        os.contains("mac") -> ReleaseChannel.DesktopMac
        os.contains("win") -> ReleaseChannel.DesktopWindows
        os.contains("linux") || os.contains("nix") || os.contains("nux") ->
            ReleaseChannel.DesktopLinux
        else -> ReleaseChannel.DesktopLinux
    }
}