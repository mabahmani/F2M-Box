package com.mab.f2mbox.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.mab.f2mbox.ui.theme.BgNavy
import com.mab.f2mbox.ui.theme.SurfaceNavy
import com.mab.f2mbox.ui.theme.TextBright
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mab.f2mbox.update.installedVersionNameForUpdate
import com.mab.f2mbox.scraper.ScraperLog
import com.mab.f2mbox.ui.common.F2mButton
import com.mab.f2mbox.ui.common.LocalUsesTouchInput
import com.mab.f2mbox.ui.home.HomeStrings
import com.mab.f2mbox.update.GitHubRelease
import com.mab.f2mbox.update.GitHubReleasesClient
import com.mab.f2mbox.update.describeUpdateCheckFailure
import com.mab.f2mbox.update.isTlsFailure
import com.mab.f2mbox.update.openReleaseUrl
import com.mab.f2mbox.update.PlatformAppUpdater
import com.mab.f2mbox.update.releaseBrowserFallbackUrl
import com.mab.f2mbox.update.currentReleaseChannel
import com.mab.f2mbox.update.isRemoteVersionNewer
import com.mab.f2mbox.update.pickReleaseAsset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed interface AppUpdateUiState {
    data object Hidden : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class Prompt(
        val release: GitHubRelease,
        val newerAvailable: Boolean,
    ) : AppUpdateUiState
    data class Downloading(val label: String, val percent: Int?) : AppUpdateUiState
    data class Message(
        val text: String,
        val browserUrl: String? = null,
    ) : AppUpdateUiState
}

class AppUpdateActions(
    val state: AppUpdateUiState,
    /** User-initiated check; shows progress and any errors. */
    val startCheck: () -> Unit,
    /** Once per call site per session: prompt only when GitHub has a newer release. */
    val offerUpdateIfNewerAvailable: () -> Unit,
    val dismiss: () -> Unit,
    val download: (GitHubRelease) -> Unit,
)

@Composable
fun rememberAppUpdateActions(strings: HomeStrings): AppUpdateActions {
    var state by remember { mutableStateOf<AppUpdateUiState>(AppUpdateUiState.Hidden) }
    val scope = rememberCoroutineScope()
    val client = remember { GitHubReleasesClient() }
    val updater = remember { PlatformAppUpdater() }

    fun setState(next: AppUpdateUiState) {
        state = next
    }

    fun message(text: String, error: Throwable? = null): AppUpdateUiState.Message {
        val browser = if (error != null && isTlsFailure(error)) releaseBrowserFallbackUrl() else null
        return AppUpdateUiState.Message(text, browserUrl = browser)
    }

    val download: (GitHubRelease) -> Unit = { release ->
        scope.launch {
            val asset = pickReleaseAsset(release, updater.channel) ?: run {
                setState(AppUpdateUiState.Message(strings.updateNoAsset))
                return@launch
            }
            val dest = updater.downloadedFile(asset.name)
            setState(AppUpdateUiState.Downloading(asset.name, null))
            client.downloadAsset(asset, dest) { loaded, total ->
                val percent = if (total != null && total > 0) {
                    ((loaded * 100) / total).toInt().coerceIn(0, 100)
                } else {
                    null
                }
                setState(AppUpdateUiState.Downloading(asset.name, percent))
            }.onFailure { error ->
                ScraperLog.log("Update download failed: ${error.message}")
                val text = if (isTlsFailure(error)) {
                    strings.updateDownloadTlsFailed
                } else {
                    strings.updateDownloadFailed
                }
                setState(message(text, error))
                return@launch
            }
            updater.installDownloaded(dest).onFailure { error ->
                ScraperLog.log("Update install failed: ${error.message}")
                setState(AppUpdateUiState.Message(strings.updateInstallFailed))
                return@launch
            }
            setState(AppUpdateUiState.Message(strings.updateInstallStarted))
        }
    }

    fun runUpdateCheck(interactive: Boolean) {
        scope.launch {
            if (!interactive && state !is AppUpdateUiState.Hidden) return@launch
            if (interactive) setState(AppUpdateUiState.Checking)
            client.fetchLatest().fold(
                onSuccess = { release ->
                    val asset = pickReleaseAsset(release, currentReleaseChannel())
                    when {
                        asset == null -> {
                            if (interactive) setState(AppUpdateUiState.Message(strings.updateNoAsset))
                        }
                        !interactive &&
                            !isRemoteVersionNewer(
                                release.tagName,
                                installedVersionNameForUpdate(),
                            ) -> Unit
                        else -> {
                            val installed = installedVersionNameForUpdate()
                            val newer = isRemoteVersionNewer(release.tagName, installed)
                            setState(AppUpdateUiState.Prompt(release, newer))
                        }
                    }
                },
                onFailure = { error ->
                    val detail = describeUpdateCheckFailure(error)
                    if (interactive) {
                        ScraperLog.log("Update check failed: $detail")
                        setState(message(strings.formatUpdateCheckFailed(detail), error))
                    } else {
                        ScraperLog.log("Background update check failed: $detail")
                    }
                },
            )
        }
    }

    return AppUpdateActions(
        state = state,
        startCheck = { runUpdateCheck(interactive = true) },
        offerUpdateIfNewerAvailable = { runUpdateCheck(interactive = false) },
        dismiss = { setState(AppUpdateUiState.Hidden) },
        download = download,
    )
}

@Composable
fun AppUpdateOverlay(
    actions: AppUpdateActions,
    strings: HomeStrings,
) {
    val state = actions.state
    val primaryButtonFocus = remember { FocusRequester() }
    RequestUpdateDialogButtonFocus(state, primaryButtonFocus)

    when (state) {
        AppUpdateUiState.Hidden -> Unit
        else -> BoxedModal {
            when (state) {
                AppUpdateUiState.Checking -> {
                    UpdateDialogText(strings.updateChecking)
                }
                is AppUpdateUiState.Prompt -> {
                    val title = if (state.newerAvailable) {
                        strings.formatUpdateAvailable(
                            state.release.tagName,
                            installedVersionNameForUpdate(),
                        )
                    } else {
                        strings.formatUpdateUpToDate(state.release.tagName)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        UpdateDialogText(title)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            F2mButton(onClick = actions.dismiss) { Text(strings.back) }
                            F2mButton(
                                onClick = { actions.download(state.release) },
                                modifier = Modifier.focusRequester(primaryButtonFocus),
                            ) {
                                Text(strings.updateDownload)
                            }
                        }
                    }
                }
                is AppUpdateUiState.Downloading -> {
                    val line = state.percent?.let { strings.formatUpdateDownloading(state.label, it) }
                        ?: strings.formatUpdateDownloadingIndeterminate(state.label)
                    UpdateDialogText(line)
                }
                is AppUpdateUiState.Message -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        UpdateDialogText(state.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            F2mButton(
                                onClick = actions.dismiss,
                                modifier = if (state.browserUrl == null) {
                                    Modifier.focusRequester(primaryButtonFocus)
                                } else {
                                    Modifier
                                },
                            ) {
                                Text(strings.back)
                            }
                            state.browserUrl?.let { url ->
                                F2mButton(
                                    onClick = { openReleaseUrl(url) },
                                    modifier = Modifier.focusRequester(primaryButtonFocus),
                                ) {
                                    Text(strings.updateOpenInBrowser)
                                }
                            }
                        }
                    }
                }
                AppUpdateUiState.Hidden -> Unit
            }
        }
    }
}

@Composable
private fun RequestUpdateDialogButtonFocus(
    state: AppUpdateUiState,
    primaryButtonFocus: FocusRequester,
) {
    if (LocalUsesTouchInput.current) return
    val focusable = state is AppUpdateUiState.Prompt || state is AppUpdateUiState.Message
    LaunchedEffect(state) {
        if (!focusable) return@LaunchedEffect
        while (!primaryButtonFocus.requestFocus()) {
            delay(50)
        }
    }
}

@Composable
private fun UpdateDialogText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = TextBright,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun BoxedModal(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgNavy.copy(alpha = 0.72f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides TextBright) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .background(SurfaceNavy, MaterialTheme.shapes.large)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                content()
            }
        }
    }
}