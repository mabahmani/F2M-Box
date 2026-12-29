@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.mab.f2mbox.app.strings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.mab.f2mbox.R
import com.mab.f2mbox.ui.home.HomeStrings
import com.mab.f2mbox.ui.home.HomeText

@Composable
fun rememberAppHomeStrings(): HomeStrings = HomeStrings(
    back = stringResource(R.string.back),
    retry = stringResource(R.string.retry),
    clearCacheRefresh = stringResource(R.string.clear_cache_refresh),
    topMenu = stringResource(R.string.top_menu),
    viewLogs = stringResource(R.string.view_logs),
    seeMore = stringResource(R.string.see_more),
    ratingFormat = stringResource(R.string.rating_format),
    search = stringResource(R.string.search),
    searchHint = stringResource(R.string.search_hint),
    searchHintDetail = stringResource(R.string.search_hint_detail),
    continueWatchingSectionTitle = "ادامه تماشا",
    heroPreviousSlide = HomeText.heroPreviousSlide,
    heroNextSlide = HomeText.heroNextSlide,
    heroOpenSlide = HomeText.heroOpenSlide,
    noResults = stringResource(R.string.no_results),
    pageFormat = stringResource(R.string.page_format),
    previous = stringResource(R.string.previous),
    next = stringResource(R.string.next),
    personKindActor = stringResource(R.string.person_kind_actor),
    personKindDirector = stringResource(R.string.person_kind_director),
    personKindWriter = stringResource(R.string.person_kind_writer),
    personKindCreator = stringResource(R.string.person_kind_creator),
    clearLogs = stringResource(R.string.clear_logs),
    logsEmpty = stringResource(R.string.logs_empty),
    logsLastCrash = stringResource(R.string.logs_last_crash),
    downloadLatestRelease = stringResource(R.string.download_latest_release),
    updateChecking = stringResource(R.string.update_checking),
    updateAvailableFormat = stringResource(R.string.update_available),
    updateUpToDateFormat = stringResource(R.string.update_up_to_date),
    updateDownload = stringResource(R.string.update_download),
    updateDownloadingFormat = stringResource(R.string.update_downloading),
    updateDownloadingIndeterminateFormat = stringResource(R.string.update_downloading_indeterminate),
    updateNoAsset = stringResource(R.string.update_no_asset),
    updateDownloadFailed = stringResource(R.string.update_download_failed),
    updateInstallFailed = stringResource(R.string.update_install_failed),
    updateInstallStarted = stringResource(R.string.update_install_started),
    updateCheckFailed = stringResource(R.string.update_check_failed),
    updateCheckFailedFormat = stringResource(R.string.update_check_failed_detail),
    updateOpenInBrowser = stringResource(R.string.update_open_in_browser),
    updateDownloadTlsFailed = stringResource(R.string.update_download_tls_failed),
)