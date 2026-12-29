package com.mab.f2mbox.ui.home

import androidx.compose.runtime.staticCompositionLocalOf

/** Copy for the home screen and its child widgets. */
data class HomeStrings(
    val back: String,
    val retry: String,
    val clearCacheRefresh: String,
    val topMenu: String,
    val viewLogs: String,
    val seeMore: String,
    val ratingFormat: String,
    val search: String,
    val searchHint: String,
    val searchHintDetail: String,
    val continueWatchingSectionTitle: String,
    val heroPreviousSlide: String,
    val heroNextSlide: String,
    val heroOpenSlide: String,
    val noResults: String,
    val pageFormat: String,
    val previous: String,
    val next: String,
    val personKindActor: String,
    val personKindDirector: String,
    val personKindWriter: String,
    val personKindCreator: String,
    val clearLogs: String,
    val logsEmpty: String,
    val logsLastCrash: String,
    val downloadLatestRelease: String,
    val updateChecking: String,
    val updateAvailableFormat: String,
    val updateUpToDateFormat: String,
    val updateDownload: String,
    val updateDownloadingFormat: String,
    val updateDownloadingIndeterminateFormat: String,
    val updateNoAsset: String,
    val updateDownloadFailed: String,
    val updateInstallFailed: String,
    val updateInstallStarted: String,
    val updateCheckFailed: String,
    val updateCheckFailedFormat: String,
    val updateOpenInBrowser: String,
    val updateDownloadTlsFailed: String,
) {
    fun formatUpdateAvailable(tag: String, installedVersion: String): String =
        updateAvailableFormat
            .replace("%1\$s", tag)
            .replace("%2\$s", installedVersion)
            .replace("%s", tag)

    fun formatUpdateUpToDate(tag: String): String =
        updateUpToDateFormat.replace("%1\$s", tag).replace("%s", tag)

    fun formatUpdateDownloading(fileName: String, percent: Int): String =
        updateDownloadingFormat
            .replace("%1\$s", fileName)
            .replace("%2\$d", percent.toString())
            .replace("%%", "%")
            .replace("%s", fileName)

    fun formatUpdateDownloadingIndeterminate(fileName: String): String =
        updateDownloadingIndeterminateFormat.replace("%1\$s", fileName).replace("%s", fileName)

    fun formatUpdateCheckFailed(detail: String): String =
        updateCheckFailedFormat.replace("%1\$s", detail).replace("%s", detail)
}

/** Defaults aligned with `app/src/main/res/values/strings.xml`. */
object HomeText {
    const val back = "Back"
    const val retry = "Retry"
    const val clearCacheRefresh = "Clear cache & refresh\u200E"
    const val topMenu = "Home menu"
    const val viewLogs = "Logs"
    const val seeMore = "See more"
    const val ratingFormat = "★ %1\$s"
    const val search = "Search"
    const val searchHint = "Movie or series name…\u200E"
    const val searchHintDetail = "Type a title and press Search.\u200E"
    const val continueWatchingSectionTitle = "ادامه تماشا"
    const val heroPreviousSlide = "Previous hero slide"
    const val heroNextSlide = "Next hero slide"
    const val heroOpenSlide = "Open featured title"
    const val noResults = "No results found"
    const val pageFormat = "Page %1\$d\u200E"
    const val previous = "Previous"
    const val next = "Next"
    const val personKindActor = "Actor"
    const val personKindDirector = "Director"
    const val personKindWriter = "Writer"
    const val personKindCreator = "Creator"
    const val clearLogs = "Clear logs"
    const val logsEmpty = "No logs yet."
    const val logsLastCrash = "Last crash (previous session)"
    const val downloadLatestRelease = "Download latest release"
    const val updateChecking = "Checking GitHub for the latest release…\u200E"
    const val updateAvailableFormat = "Update %1\$s is available (you are on %2\$s).\u200E"
    const val updateUpToDateFormat =
        "You are on the latest release (%1\$s). Download again anyway?\u200E"
    const val updateDownload = "Download"
    const val updateDownloadingFormat = "Downloading %1\$s (%2\$d%)…\u200E"
    const val updateDownloadingIndeterminateFormat = "Downloading %1\$s…\u200E"
    const val updateNoAsset =
        "This GitHub release has no installer for this device.\u200E"
    const val updateDownloadFailed = "Download failed. Try again later.\u200E"
    const val updateInstallFailed = "Could not open the installer.\u200E"
    const val updateInstallStarted = "Installer opened. Follow the prompts on screen.\u200E"
    const val updateCheckFailed = "Could not reach GitHub.\u200E"
    const val updateCheckFailedFormat = "Could not reach GitHub: %1\$s\u200E"
    const val updateOpenInBrowser = "Open in browser"
    const val updateDownloadTlsFailed =
        "In-app download could not verify GitHub’s certificate. Open the release in a browser instead.\u200E"
}

fun defaultHomeStrings(): HomeStrings = HomeStrings(
    back = HomeText.back,
    retry = HomeText.retry,
    clearCacheRefresh = HomeText.clearCacheRefresh,
    topMenu = HomeText.topMenu,
    viewLogs = HomeText.viewLogs,
    seeMore = HomeText.seeMore,
    ratingFormat = HomeText.ratingFormat,
    search = HomeText.search,
    searchHint = HomeText.searchHint,
    searchHintDetail = HomeText.searchHintDetail,
    continueWatchingSectionTitle = HomeText.continueWatchingSectionTitle,
    heroPreviousSlide = HomeText.heroPreviousSlide,
    heroNextSlide = HomeText.heroNextSlide,
    heroOpenSlide = HomeText.heroOpenSlide,
    noResults = HomeText.noResults,
    pageFormat = HomeText.pageFormat,
    previous = HomeText.previous,
    next = HomeText.next,
    personKindActor = HomeText.personKindActor,
    personKindDirector = HomeText.personKindDirector,
    personKindWriter = HomeText.personKindWriter,
    personKindCreator = HomeText.personKindCreator,
    clearLogs = HomeText.clearLogs,
    logsEmpty = HomeText.logsEmpty,
    logsLastCrash = HomeText.logsLastCrash,
    downloadLatestRelease = HomeText.downloadLatestRelease,
    updateChecking = HomeText.updateChecking,
    updateAvailableFormat = HomeText.updateAvailableFormat,
    updateUpToDateFormat = HomeText.updateUpToDateFormat,
    updateDownload = HomeText.updateDownload,
    updateDownloadingFormat = HomeText.updateDownloadingFormat,
    updateDownloadingIndeterminateFormat = HomeText.updateDownloadingIndeterminateFormat,
    updateNoAsset = HomeText.updateNoAsset,
    updateDownloadFailed = HomeText.updateDownloadFailed,
    updateInstallFailed = HomeText.updateInstallFailed,
    updateInstallStarted = HomeText.updateInstallStarted,
    updateCheckFailed = HomeText.updateCheckFailed,
    updateCheckFailedFormat = HomeText.updateCheckFailedFormat,
    updateOpenInBrowser = HomeText.updateOpenInBrowser,
    updateDownloadTlsFailed = HomeText.updateDownloadTlsFailed,
)

val LocalHomeStrings = staticCompositionLocalOf { defaultHomeStrings() }

fun HomeStrings.formatRating(rating: Float): String =
    ratingFormat.replace("%1\$s", rating.toString()).replace("%s", rating.toString())

fun HomeStrings.formatPage(page: Int): String =
    pageFormat.replace("%1\$d", page.toString())