@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.mab.f2mbox.ui.player

import android.app.Activity
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionOff
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.mab.f2mbox.ui.common.LocalUsesTouchInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.Cue
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import android.net.Uri
import com.mab.f2mbox.data.CdnPlayback
import com.mab.f2mbox.subdl.SubDlSubtitle
import com.mab.f2mbox.subdl.menuLabel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.mab.f2mbox.R
import com.mab.f2mbox.ui.player.ActivationSeekHold
import com.mab.f2mbox.ui.player.DpadHorizontalSeekHold
import com.mab.f2mbox.data.PlaybackProgress
import com.mab.f2mbox.ui.player.LocalPlaybackProgressStore
import com.mab.f2mbox.ui.player.DefaultOnlineSubtitleSearchStrings
import com.mab.f2mbox.ui.player.LocalPlaybackResumeStrings
import com.mab.f2mbox.ui.player.OnlineSubtitleSearchPanel
import com.mab.f2mbox.ui.player.PlaybackResumeMinPositionMs
import com.mab.f2mbox.ui.player.PlaybackResumePrompt
import com.mab.f2mbox.ui.player.dpadSeekDeltaForHold
import com.mab.f2mbox.ui.player.shouldOfferResume
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import java.util.Locale

/** How long the controls stay on screen after the last interaction. */
private const val ControlsHideDelayMs = 4_000L

/** How often the progress read-out is refreshed from the player. */
private const val PositionPollMs = 500L

/** Minimum gap between two seeks, so key auto-repeat doesn't thrash the player. */
private const val SeekThrottleMs = 120L

/** How long the seek OSD stays up after the last seek key. */
private const val SeekOsdDelayMs = 900L

/** One hour: past this the time read-out switches to h:mm:ss. */
private const val OneHourMs = 3_600_000L

/** Shown instead of a total time when the video has no known duration. */
private const val UnknownDurationLabel = "--:--"

/**
 * Full-screen video player built for the D-pad, with two input modes like
 * mainstream TV players:
 *
 * - **Controls hidden** (normal viewing): Left/Right seek in 10s steps with a
 *   small progress OSD; holding the key repeats and each step grows the
 *   longer the key is held; Center/Up/Down open the controls
 *   (focus lands on play/pause); Back exits.
 * - **Controls visible**: Left/Right move focus across the transport row
 *   (skip back, play/pause, skip forward), Up/Down move between the rows
 *   (transport ↔ seek bar ↔ back button), Center activates the focused
 *   control. Holding Center on a skip button keeps seeking with steps that
 *   grow the longer the key is held; on the seek bar Left/Right scrub with
 *   the same ramp. The speed button opens a modal speed menu,
 *   the CC button opens a modal subtitle menu (Off + every text track
 *   embedded in the video) and the audio button opens a modal audio menu
 *   (Auto + every audio track) — all use Left/Right to choose, Center to
 *   apply, Back to close. Back hides the controls, and a second press exits.
 *
 * The overlay auto-hides after [ControlsHideDelayMs] while playing, the
 * screen is kept on during playback, and playback pauses when the activity
 * stops. The player chrome is laid out LTR even though the app is RTL:
 * timelines read left-to-right on every platform.
 *
 * [onNavigateBack] leaves the player.
 */
@Composable
fun PlayerScreen(
    url: String,
    title: String,
    contentKey: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitleSearch: com.mab.f2mbox.data.SubtitleSearchContext? = null,
    scraper: com.mab.f2mbox.scraper.F2MScraper? = null,
) {
    val progressStore = LocalPlaybackProgressStore.current
    val resumeStrings = LocalPlaybackResumeStrings.current
    var startPositionMs by remember(url) { mutableStateOf<Long?>(null) }
    var showResumePrompt by remember(url) { mutableStateOf(false) }
    var savedForPrompt by remember(url) { mutableStateOf<PlaybackProgress?>(null) }

    LaunchedEffect(contentKey) {
        val saved = progressStore.load(contentKey)
        if (saved != null && shouldOfferResume(saved)) {
            savedForPrompt = saved
            showResumePrompt = true
        } else {
            startPositionMs = 0L
        }
    }

    if (showResumePrompt && savedForPrompt != null) {
        PlaybackResumePrompt(
            savedPositionMs = savedForPrompt!!.positionMs,
            strings = resumeStrings,
            onContinue = {
                startPositionMs = savedForPrompt!!.positionMs
                showResumePrompt = false
            },
            onStartOver = {
                progressStore.clear(contentKey)
                startPositionMs = 0L
                showResumePrompt = false
            },
            modifier = modifier,
        )
        return
    }

    if (startPositionMs == null) {
        Box(
            modifier = modifier.fillMaxSize().background(Color.Black),
        )
        return
    }

    val initialPositionMs = startPositionMs!!
    val context = LocalContext.current

    var playbackUrl by remember(url) { mutableStateOf<String?>(null) }
    LaunchedEffect(url) {
        playbackUrl = withContext(Dispatchers.IO) {
            CdnPlayback.prepareStreamUrl(url)
        }
    }

    if (playbackUrl == null) {
        Box(
            modifier = modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(56.dp),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        return
    }

    val streamUrl = playbackUrl!!

    // Decoder fallback: if the device's preferred (hardware) HEVC or other
    // codec decoder fails to init, retry with any other registered decoder.
    val renderersFactory = remember {
        DefaultRenderersFactory(context).setEnableDecoderFallback(true)
    }
    // HTTP for the video stream; file/content for sidecar SRT in cache.
    val mediaSourceFactory = remember(context) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setDefaultRequestProperties(CdnPlayback.playbackRequestHeaders())
            .setAllowCrossProtocolRedirects(true)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        DefaultMediaSourceFactory(dataSourceFactory)
    }

    val player = remember(streamUrl, initialPositionMs) {
        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .build().apply {
            // Prefer Persian audio whenever the file carries it; otherwise
            // ExoPlayer's default rules decide (container default flag,
            // device locale, then quality).
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setPreferredAudioLanguages("fa")
                .build()
            setMediaItem(MediaItem.fromUri(streamUrl))
            prepare()
            if (initialPositionMs > 0) seekTo(initialPositionMs)
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }

    // Playback snapshot, polled: the few values the overlay needs, read on a
    // fixed cadence instead of wiring a Listener per field.
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var isEnded by remember { mutableStateOf(false) }

    // Why playback failed: null while healthy, otherwise the failure class
    // plus the display name of the codec that was being decoded (if known).
    var errorKind by remember { mutableStateOf<PlaybackErrorKind?>(null) }
    var errorCodec by remember { mutableStateOf<String?>(null) }
    // Subtitle (text) and audio tracks embedded in the video, rebuilt
    // whenever the player reports a new set of tracks.
    var subtitleTracks by remember { mutableStateOf(listOf<MediaTrack>()) }
    var audioTracks by remember { mutableStateOf(listOf<MediaTrack>()) }
    var externalSubtitles by remember(streamUrl) { mutableStateOf(listOf<CachedExternalSubtitle>()) }
    var pendingAttachNId by remember { mutableStateOf<String?>(null) }
    var subtitleDownloadInProgress by remember { mutableStateOf(false) }
    var subtitleDownloadError by remember { mutableStateOf<String?>(null) }
    val subtitleAttachScope = rememberCoroutineScope()
    // Active subtitle cues, rewritten to force bottom-center placement.
    var subtitleCues by remember { mutableStateOf(emptyList<Cue>()) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // Grab the codec while it's still known: a decode failure
                // usually means the device lacks a working decoder for it.
                errorCodec = player.videoFormat?.sampleMimeType?.let(::codecDisplayName)
                errorKind = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_DECODING_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED,
                    PlaybackException.ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED,
                    PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ->
                        PlaybackErrorKind.Decode
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                    PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
                    PlaybackException.ERROR_CODE_IO_UNSPECIFIED ->
                        PlaybackErrorKind.Network
                    else -> PlaybackErrorKind.Generic
                }
            }

            override fun onCues(cues: List<Cue>) {
                subtitleCues = forceBottomCues(cues)
            }

            override fun onTracksChanged(tracks: Tracks) {
                subtitleTracks = tracksOfType(tracks, C.TRACK_TYPE_TEXT)
                audioTracks = tracksOfType(tracks, C.TRACK_TYPE_AUDIO)
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player) {
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.takeIf { it > 0 } ?: 0L
            isPlaying = player.isPlaying
            isBuffering = player.playbackState == Player.STATE_BUFFERING
            isEnded = player.playbackState == Player.STATE_ENDED
            delay(PositionPollMs)
        }
    }

    val persistPlaybackProgress: () -> Unit = {
        when {
            isEnded -> progressStore.clear(contentKey)
            positionMs >= PlaybackResumeMinPositionMs ->
                progressStore.save(
                    PlaybackProgress(
                        contentKey = contentKey,
                        positionMs = positionMs,
                        durationMs = durationMs,
                    ),
                )
        }
    }

    DisposableEffect(contentKey) {
        onDispose { persistPlaybackProgress() }
    }

    val leavePlayer: () -> Unit = {
        persistPlaybackProgress()
        onNavigateBack()
    }

    // Pause when the activity goes to the background so audio doesn't leak.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep the screen on only while actually playing.
    val view = LocalView.current
    LaunchedEffect(isPlaying) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        if (isPlaying) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    // Bumped on every interaction so the auto-hide timer restarts.
    var interaction by remember { mutableIntStateOf(0) }
    val touchInput = LocalUsesTouchInput.current

    // Playback speed and its selector menu. Hoisted here so the auto-hide
    // timer can pause while the menu is open.
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var speedMenuVisible by remember { mutableStateOf(false) }
    var subtitleMenuVisible by remember { mutableStateOf(false) }
    var audioMenuVisible by remember { mutableStateOf(false) }
    // Subtitle look, loaded from SharedPreferences. While the settings
    // panel is open, tweaks are draft (live preview only); Save persists
    // them, Cancel (or Back) reverts to the snapshot taken on open.
    var subtitleSettings by remember { mutableStateOf(loadSubtitleSettings(context)) }
    var subtitlePanelVisible by remember { mutableStateOf(false) }
    var onlineSubtitlePanelVisible by remember { mutableStateOf(false) }
    var subtitleSettingsBackup by remember { mutableStateOf<SubtitleSettings?>(null) }
    val onlineSubtitleStrings = DefaultOnlineSubtitleSearchStrings
    val subtitleTypeface = remember {
        ResourcesCompat.getFont(context, R.font.vazirmatn_rd_regular)
    }
    LaunchedEffect(playbackSpeed) {
        player.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(
        controlsVisible, isPlaying, interaction,
        speedMenuVisible, subtitleMenuVisible, audioMenuVisible, subtitlePanelVisible,
        onlineSubtitlePanelVisible,
    ) {
        if (controlsVisible && isPlaying &&
            !speedMenuVisible && !subtitleMenuVisible && !audioMenuVisible &&
            !subtitlePanelVisible && !onlineSubtitlePanelVisible
        ) {
            delay(ControlsHideDelayMs)
            controlsVisible = false
        }
    }

    // Seek OSD: shown while seeking from the hidden-controls mode, so the
    // user sees the position move without the controls stealing Left/Right
    // for focus navigation.
    var seekOsdVisible by remember { mutableStateOf(false) }
    var seekOsdNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(seekOsdVisible, seekOsdNonce) {
        if (seekOsdVisible) {
            delay(SeekOsdDelayMs)
            seekOsdVisible = false
        }
    }

    // All seeks funnel through one throttled entry point: key auto-repeat
    // fires far faster than a player should re-seek.
    val lastSeekAt = remember { mutableLongStateOf(0L) }
    val seek: (Long) -> Unit = { deltaMs ->
        val now = SystemClock.uptimeMillis()
        if (now - lastSeekAt.longValue >= SeekThrottleMs) {
            lastSeekAt.longValue = now
            seekBy(player, deltaMs)
        }
    }
    val horizontalSeekHold = remember { DpadHorizontalSeekHold() }
    LaunchedEffect(controlsVisible) {
        if (controlsVisible) horizontalSeekHold.reset()
    }

    // Applies a subtitle selection: null turns subtitles off, otherwise the
    // given embedded text track is forced on.
    val selectSubtitle: (MediaTrack?) -> Unit = { track ->
        val builder = player.trackSelectionParameters.buildUpon()
        if (track == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            builder
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .addOverride(
                    TrackSelectionOverride(
                        track.group.mediaTrackGroup,
                        listOf(track.trackIndex),
                    ),
                )
        }
        player.trackSelectionParameters = builder.build()
    }

    LaunchedEffect(subtitleTracks, pendingAttachNId) {
        val nId = pendingAttachNId ?: return@LaunchedEffect
        val track = subtitleTracks.find { it.trackId == nId }
            ?: subtitleTracks.lastOrNull()
        if (track != null) {
            selectSubtitle(track)
            pendingAttachNId = null
            subtitleDownloadInProgress = false
            onlineSubtitlePanelVisible = false
            subtitleMenuVisible = false
        }
    }

    // Applies an audio selection: null resets to Auto (the player picks),
    // otherwise the given embedded audio track is forced on.
    val selectAudio: (MediaTrack?) -> Unit = { track ->
        val builder = player.trackSelectionParameters.buildUpon()
        builder.setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
        if (track == null) {
            builder.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        } else {
            builder.setOverrideForType(
                TrackSelectionOverride(track.group.mediaTrackGroup, track.trackIndex)
            )
        }
        player.trackSelectionParameters = builder.build()
    }

    // Closes the subtitle settings panel, persisting the draft tweaks.
    val saveSubtitlePanel: () -> Unit = {
        subtitleSettingsBackup = null
        subtitlePanelVisible = false
        saveSubtitleSettings(context, subtitleSettings)
        interaction++
    }
    // Closes the subtitle settings panel, reverting the draft tweaks to
    // the settings from when the panel was opened.
    val cancelSubtitlePanel: () -> Unit = {
        subtitleSettingsBackup?.let { subtitleSettings = it }
        subtitleSettingsBackup = null
        subtitlePanelVisible = false
        interaction++
    }

    val playPauseFocus = remember { FocusRequester() }
    val surfaceFocus = remember { FocusRequester() }
    val speedButtonFocus = remember { FocusRequester() }
    val subtitleButtonFocus = remember { FocusRequester() }
    val audioButtonFocus = remember { FocusRequester() }

    // When a selector menu closes, focus returns to the button that opened
    // it (guarded so the initial composition doesn't steal focus).
    var wasMenuOpen by remember { mutableStateOf(false) }
    var menuReturnFocus by remember { mutableStateOf<FocusRequester?>(null) }
    LaunchedEffect(
        speedMenuVisible, subtitleMenuVisible, audioMenuVisible, subtitlePanelVisible,
        onlineSubtitlePanelVisible,
    ) {
        val anyOpen = speedMenuVisible || subtitleMenuVisible || audioMenuVisible ||
            subtitlePanelVisible || onlineSubtitlePanelVisible
        if (anyOpen && !wasMenuOpen) {
            menuReturnFocus = when {
                speedMenuVisible -> speedButtonFocus
                audioMenuVisible -> audioButtonFocus
                onlineSubtitlePanelVisible || subtitlePanelVisible -> subtitleButtonFocus
                else -> subtitleButtonFocus
            }
        }
        if (wasMenuOpen && !anyOpen) {
            menuReturnFocus?.let { target -> while (!target.requestFocus()) delay(50) }
        }
        wasMenuOpen = anyOpen
    }

    // Focus follows the overlay: controls take it when they appear, the
    // surface takes it back when they hide, so key events always land
    // somewhere that handles them.
    LaunchedEffect(controlsVisible) {
        if (touchInput) return@LaunchedEffect
        if (controlsVisible) {
            while (!playPauseFocus.requestFocus()) delay(50)
        } else {
            while (!surfaceFocus.requestFocus()) delay(50)
        }
    }

    // Back: cancel the settings panel, close any open menu, then hide the
    // overlay, then leave.
    BackHandler {
        when {
            onlineSubtitlePanelVisible -> onlineSubtitlePanelVisible = false
            subtitlePanelVisible -> cancelSubtitlePanel()
            speedMenuVisible || subtitleMenuVisible || audioMenuVisible -> {
                speedMenuVisible = false
                subtitleMenuVisible = false
                audioMenuVisible = false
            }
            controlsVisible -> controlsVisible = false
            else -> leavePlayer()
        }
    }

    // The player chrome is LTR: timelines read left-to-right everywhere.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .focusRequester(surfaceFocus)
                .focusable()
                .onPreviewKeyEvent { event ->
                    val now = SystemClock.uptimeMillis()
                    when (event.key) {
                        // Hidden mode: Left/Right belong to seeking.
                        Key.DirectionLeft -> {
                            if (!controlsVisible &&
                                horizontalSeekHold.handle(-1, event, now, seek)
                            ) {
                                if (event.type == KeyEventType.KeyDown) {
                                    seekOsdVisible = true
                                    seekOsdNonce++
                                }
                                true
                            } else {
                                false
                            }
                        }
                        Key.DirectionRight -> {
                            if (!controlsVisible &&
                                horizontalSeekHold.handle(1, event, now, seek)
                            ) {
                                if (event.type == KeyEventType.KeyDown) {
                                    seekOsdVisible = true
                                    seekOsdNonce++
                                }
                                true
                            } else {
                                false
                            }
                        }
                        else -> {
                            if (event.type != KeyEventType.KeyDown) {
                                return@onPreviewKeyEvent false
                            }
                            when (event.key) {
                                // Hidden mode: Center/Up/Down open the controls;
                                // visible mode: everything falls through to the
                                // focused control.
                                Key.DirectionCenter, Key.Enter, Key.Spacebar,
                                Key.DirectionUp, Key.DirectionDown -> {
                                    if (!controlsVisible) {
                                        controlsVisible = true
                                        true
                                    } else {
                                        false
                                    }
                                }
                                else -> false
                            }
                        }
                    }
                }
                // Bubble phase: any key the focused control didn't consume
                // (focus moves) still counts as interaction and keeps the
                // overlay up.
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) interaction++
                    false
                }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                        // Subtitles are rendered by our own SubtitleView
                        // (bottom-pinned, app font) — hide the built-in one.
                        subtitleView?.visibility = android.view.View.GONE
                    }
                },
                update = { it.player = player },
                modifier = Modifier.fillMaxSize()
            )

            // Bottom-pinned subtitle layer: rewritten cues (embedded
            // positioning stripped), styled by the user's subtitle settings.
            AndroidView(
                factory = { ctx ->
                    SubtitleView(ctx).apply {
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                    }
                },
                update = {
                    applySubtitleSettings(it, subtitleSettings, subtitleTypeface)
                    it.setCues(subtitleCues)
                },
                modifier = Modifier.fillMaxSize()
            )

            if (isBuffering && errorKind == null) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center).size(56.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            errorKind?.let { kind ->
                PlayerError(
                    kind = kind,
                    codec = errorCodec,
                    onRetry = {
                        errorKind = null
                        errorCodec = null
                        player.setMediaItem(
                            buildPlaybackMediaItem(streamUrl, externalSubtitles, pendingAttachNId),
                        )
                        player.prepare()
                        player.playWhenReady = true
                    },
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            PlayerControls(
                player = player,
                title = title,
                visible = controlsVisible,
                positionMs = positionMs,
                durationMs = durationMs,
                isPlaying = isPlaying,
                isEnded = isEnded,
                playbackSpeed = playbackSpeed,
                speedMenuVisible = speedMenuVisible,
                onToggleSpeedMenu = {
                    speedMenuVisible = !speedMenuVisible
                    if (speedMenuVisible) subtitleMenuVisible = false
                    interaction++
                },
                onSpeedSelect = {
                    playbackSpeed = it
                    speedMenuVisible = false
                    interaction++
                },
                subtitleTracks = subtitleTracks,
                subtitleMenuVisible = subtitleMenuVisible,
                onToggleSubtitleMenu = {
                    subtitleMenuVisible = !subtitleMenuVisible
                    if (subtitleMenuVisible) {
                        speedMenuVisible = false
                        audioMenuVisible = false
                    }
                    interaction++
                },
                onSubtitleSelect = {
                    selectSubtitle(it)
                    subtitleMenuVisible = false
                    interaction++
                },
                onOpenSubtitleSettings = {
                    subtitleMenuVisible = false
                    subtitleSettingsBackup = subtitleSettings
                    subtitlePanelVisible = true
                    interaction++
                },
                subtitleSearch = subtitleSearch,
                scraper = scraper,
                onOpenOnlineSubtitleSearch = {
                    subtitleMenuVisible = false
                    onlineSubtitlePanelVisible = true
                    interaction++
                },
                onlineSubtitlePanelVisible = onlineSubtitlePanelVisible,
                onOnlineSubtitlePicked = { picked ->
                    val nId = picked.nId?.takeIf { it.isNotBlank() }
                    val engine = scraper
                    if (nId == null || engine == null) {
                        subtitleDownloadError = "Subtitle id is missing"
                    } else {
                        subtitleDownloadError = null
                        subtitleDownloadInProgress = true
                        subtitleAttachScope.launch {
                            val outcome = runCatching {
                                val srt = engine.downloadSubtitleSrt(nId).getOrThrow()
                                val file = withContext(Dispatchers.IO) {
                                    val dir = File(context.cacheDir, "subdl").apply { mkdirs() }
                                    File(dir, "$nId.srt").apply {
                                        writeText(normalizeDownloadedSrt(srt), Charsets.UTF_8)
                                    }
                                }
                                val label = picked.menuLabel()
                                val lang = picked.language?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                                val updated = externalSubtitles.filter { it.nId != nId } +
                                    CachedExternalSubtitle(nId, label, lang, file)
                                externalSubtitles = updated
                                val position = player.currentPosition
                                val play = player.isPlaying
                                pendingAttachNId = nId
                                val item = buildPlaybackMediaItem(streamUrl, updated, nId)
                                player.setMediaItem(item)
                                player.prepare()
                                player.seekTo(position)
                                player.playWhenReady = play
                            }
                            if (outcome.isFailure) {
                                subtitleDownloadInProgress = false
                                pendingAttachNId = null
                                subtitleDownloadError = outcome.exceptionOrNull()?.message
                                    ?: "Subtitle download failed"
                            }
                            interaction++
                        }
                    }
                    interaction++
                },
                subtitleDownloadInProgress = subtitleDownloadInProgress,
                subtitleDownloadError = subtitleDownloadError,
                onlineSubtitleStrings = onlineSubtitleStrings,
                subtitleSettings = subtitleSettings,
                subtitlePanelVisible = subtitlePanelVisible,
                onSubtitleSettingsChange = { settings ->
                    subtitleSettings = settings
                    interaction++
                },
                onSubtitleSettingsSave = saveSubtitlePanel,
                onSubtitleSettingsCancel = cancelSubtitlePanel,
                audioTracks = audioTracks,
                audioMenuVisible = audioMenuVisible,
                onToggleAudioMenu = {
                    audioMenuVisible = !audioMenuVisible
                    if (audioMenuVisible) {
                        speedMenuVisible = false
                        subtitleMenuVisible = false
                    }
                    interaction++
                },
                onAudioSelect = {
                    selectAudio(it)
                    audioMenuVisible = false
                    interaction++
                },
                onSeek = {
                    seek(it)
                    interaction++
                },
                onInteraction = { interaction++ },
                onBack = leavePlayer,
                playPauseFocus = playPauseFocus,
                speedButtonFocus = speedButtonFocus,
                subtitleButtonFocus = subtitleButtonFocus,
                audioButtonFocus = audioButtonFocus,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (controlsVisible) 1f else 0f)
            )

            if (touchInput && !controlsVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f)
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                        ) {
                            controlsVisible = true
                            interaction++
                        },
                )
            }

            if (!controlsVisible && seekOsdVisible) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                            )
                        )
                        .padding(horizontal = 48.dp, vertical = 24.dp)
                ) {
                    SeekBar(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        onSeek = seek,
                        onTogglePlayPause = {},
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * The overlay chrome: a top scrim with the back button and title, a bottom
 * scrim with the transport controls and seek bar. Always composed so the
 * focus requesters stay attached; [visible] only fades it in and out.
 */
@Composable
private fun PlayerControls(
    player: Player,
    title: String,
    visible: Boolean,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isEnded: Boolean,
    playbackSpeed: Float,
    speedMenuVisible: Boolean,
    onToggleSpeedMenu: () -> Unit,
    onSpeedSelect: (Float) -> Unit,
    subtitleTracks: List<MediaTrack>,
    subtitleMenuVisible: Boolean,
    onToggleSubtitleMenu: () -> Unit,
    onSubtitleSelect: (MediaTrack?) -> Unit,
    onOpenSubtitleSettings: () -> Unit,
    subtitleSearch: com.mab.f2mbox.data.SubtitleSearchContext?,
    scraper: com.mab.f2mbox.scraper.F2MScraper?,
    onOpenOnlineSubtitleSearch: () -> Unit,
    onlineSubtitlePanelVisible: Boolean,
    onOnlineSubtitlePicked: (SubDlSubtitle) -> Unit,
    subtitleDownloadInProgress: Boolean,
    subtitleDownloadError: String?,
    onlineSubtitleStrings: com.mab.f2mbox.ui.player.OnlineSubtitleSearchStrings,
    subtitleSettings: SubtitleSettings,
    subtitlePanelVisible: Boolean,
    onSubtitleSettingsChange: (SubtitleSettings) -> Unit,
    onSubtitleSettingsSave: () -> Unit,
    onSubtitleSettingsCancel: () -> Unit,
    audioTracks: List<MediaTrack>,
    audioMenuVisible: Boolean,
    onToggleAudioMenu: () -> Unit,
    onAudioSelect: (MediaTrack?) -> Unit,
    onSeek: (Long) -> Unit,
    onInteraction: () -> Unit,
    onBack: () -> Unit,
    playPauseFocus: FocusRequester,
    speedButtonFocus: FocusRequester,
    subtitleButtonFocus: FocusRequester,
    audioButtonFocus: FocusRequester,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // Shared play/pause/replay action: the play button and the focused
        // seek bar (Center key) both trigger it.
        val togglePlayPause = {
            if (isEnded) {
                player.seekTo(0)
                player.play()
            } else if (player.isPlaying) {
                player.pause()
            } else {
                player.play()
            }
            onInteraction()
        }

        // Top scrim: back button + title.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)
                    )
                )
                .padding(horizontal = 32.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PlayerButton(onClick = onBack, description = stringResource(R.string.back)) {
                Icon(Icons.Default.ArrowBack, null, tint = Color.White)
            }
            Text(
                text = title.ifBlank { stringResource(R.string.trailer) },
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Bottom scrim: transport row + seek bar + times.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                    )
                )
                .padding(horizontal = 48.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (speedMenuVisible) {
                val speeds = remember { listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f) }
                ChoiceMenu(
                    options = speeds.map { speedLabel(it) },
                    selectedIndex = speeds.indexOf(playbackSpeed).coerceAtLeast(0),
                    onSelect = { onSpeedSelect(speeds[it]) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (subtitleMenuVisible) {
                val showOnlineSearch = subtitleSearch != null && scraper != null
                val offIndex = 0
                val onlineIndex = if (showOnlineSearch) 1 else -1
                val customizeIndex = if (showOnlineSearch) 2 else 1
                val tracksStartIndex = customizeIndex + 1
                val options = buildList {
                    add(stringResource(R.string.player_subtitles_off))
                    if (showOnlineSearch) {
                        add(stringResource(R.string.player_subtitles_online))
                    }
                    add(stringResource(R.string.player_subtitle_customize))
                    subtitleTracks.forEach { add(it.label) }
                }
                val selected = subtitleTracks.indexOfFirst {
                    it.group.isTrackSelected(it.trackIndex)
                }
                ChoiceMenu(
                    options = options,
                    selectedIndex = when {
                        selected < 0 -> offIndex
                        else -> tracksStartIndex + selected
                    },
                    onSelect = { index ->
                        when {
                            index == offIndex -> onSubtitleSelect(null)
                            onlineIndex >= 0 && index == onlineIndex -> onOpenOnlineSubtitleSearch()
                            index == customizeIndex -> onOpenSubtitleSettings()
                            index >= tracksStartIndex -> {
                                onSubtitleSelect(subtitleTracks[index - tracksStartIndex])
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (onlineSubtitlePanelVisible && subtitleSearch != null && scraper != null) {
                OnlineSubtitleSearchPanel(
                    context = subtitleSearch,
                    scraper = scraper,
                    strings = onlineSubtitleStrings,
                    onPicked = onOnlineSubtitlePicked,
                    isDownloading = subtitleDownloadInProgress,
                    downloadError = subtitleDownloadError,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (subtitlePanelVisible) {
                SubtitleSettingsPanel(
                    settings = subtitleSettings,
                    onChange = onSubtitleSettingsChange,
                    onSave = onSubtitleSettingsSave,
                    onCancel = onSubtitleSettingsCancel,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (audioMenuVisible) {
                val options = buildList {
                    add(stringResource(R.string.player_audio_auto))
                    audioTracks.forEach { add(it.label) }
                }
                val selected = audioTracks.indexOfFirst {
                    it.group.isTrackSelected(it.trackIndex)
                }
                ChoiceMenu(
                    options = options,
                    selectedIndex = if (selected >= 0) selected + 1 else 0,
                    onSelect = { index ->
                        onAudioSelect(if (index == 0) null else audioTracks[index - 1])
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerButton(
                    onClick = { onSeek(-dpadSeekDeltaForHold(0)) },
                    description = stringResource(R.string.player_skip_back),
                    repeatable = true,
                    onRepeatableSeek = { holdMs -> onSeek(-dpadSeekDeltaForHold(holdMs)) },
                ) {
                    Icon(Icons.Default.Replay10, null, tint = Color.White)
                }
                PlayerButton(
                    onClick = togglePlayPause,
                    description = stringResource(
                        when {
                            isEnded -> R.string.player_replay
                            isPlaying -> R.string.player_pause
                            else -> R.string.player_play
                        }
                    ),
                    modifier = Modifier.focusRequester(playPauseFocus),
                    emphasized = true
                ) {
                    Icon(
                        when {
                            isEnded -> Icons.Default.Replay
                            isPlaying -> Icons.Default.Pause
                            else -> Icons.Default.PlayArrow
                        },
                        null,
                        tint = Color.White
                    )
                }
                PlayerButton(
                    onClick = { onSeek(dpadSeekDeltaForHold(0)) },
                    description = stringResource(R.string.player_skip_forward),
                    repeatable = true,
                    onRepeatableSeek = { holdMs -> onSeek(dpadSeekDeltaForHold(holdMs)) },
                ) {
                    Icon(Icons.Default.Forward10, null, tint = Color.White)
                }
                PlayerButton(
                    onClick = onToggleSpeedMenu,
                    description = stringResource(R.string.player_speed),
                    modifier = Modifier.focusRequester(speedButtonFocus)
                ) {
                    Text(
                        text = speedLabel(playbackSpeed),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                }
                if (subtitleTracks.isNotEmpty() || subtitleSearch != null) {
                    val subtitlesOn = subtitleTracks.any {
                        it.group.isTrackSelected(it.trackIndex)
                    }
                    PlayerButton(
                        onClick = onToggleSubtitleMenu,
                        description = stringResource(R.string.player_subtitles),
                        modifier = Modifier.focusRequester(subtitleButtonFocus)
                    ) {
                        Icon(
                            if (subtitlesOn) {
                                Icons.Default.ClosedCaption
                            } else {
                                Icons.Default.ClosedCaptionOff
                            },
                            null,
                            tint = Color.White
                        )
                    }
                }
                // Only offered when there's more than one audio track to pick.
                if (audioTracks.size > 1) {
                    PlayerButton(
                        onClick = onToggleAudioMenu,
                        description = stringResource(R.string.player_audio),
                        modifier = Modifier.focusRequester(audioButtonFocus)
                    ) {
                        Icon(Icons.Default.Audiotrack, null, tint = Color.White)
                    }
                }
                Spacer(Modifier.weight(1f))
            }

            SeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                onSeek = onSeek,
                onTogglePlayPause = togglePlayPause,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * The seek bar. Focusable in the controls mode: Left/Right scrub in 10s
 * steps that grow while the key is held; Up/Down fall through so focus
 * returns to the transport row, and Center toggles play/pause. Also
 * tap-to-seek for touch devices.
 */
@Composable
private fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val horizontalSeekHold = remember { DpadHorizontalSeekHold() }
    val fraction = if (durationMs > 0) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    // Both times use the same shape (h:mm:ss once the video is an hour
    // long) so they line up and the bar stays centered between them.
    val showHours = durationMs >= OneHourMs
    val timeWidth = if (showHours) 92.dp else 60.dp
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Elapsed time: fixed width so the digits changing don't shift the
        // bar around.
        Text(
            text = formatTime(positionMs, showHours),
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(timeWidth)
        )
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .onFocusChanged { isFocused = it.isFocused }
                .focusable()
                .border(
                    width = if (isFocused) 1.dp else 0.dp,
                    color = if (isFocused) Color.White.copy(alpha = 0.7f) else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                )
                .onKeyEvent { event ->
                    val now = SystemClock.uptimeMillis()
                    when (event.key) {
                        Key.DirectionLeft -> {
                            horizontalSeekHold.handle(-1, event, now, onSeek)
                        }
                        Key.DirectionRight -> {
                            horizontalSeekHold.handle(1, event, now, onSeek)
                        }
                        // Center on the focused bar toggles play/pause
                        // (auto-repeat ignored so holding doesn't flicker).
                        Key.DirectionCenter, Key.Enter, Key.Spacebar -> {
                            if (event.nativeKeyEvent.repeatCount == 0) {
                                onTogglePlayPause()
                            }
                            true
                        }
                        else -> false
                    }
                }
                .pointerInput(durationMs, positionMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0 && size.width > 0f) {
                            val targetMs = (offset.x / size.width * durationMs)
                                .toLong()
                                .coerceIn(0L, durationMs)
                            // onSeek is relative (seekBy); tap picks an absolute time.
                            onSeek(targetMs - positionMs)
                        }
                    }
                }
        ) {
            val trackHeight = 6.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.3f))
                    .align(Alignment.CenterStart)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(trackHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .align(Alignment.CenterStart)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = maxWidth * fraction - 7.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        Text(
            text = if (durationMs > 0) {
                formatTime(durationMs, showHours)
            } else {
                UnknownDurationLabel
            },
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(timeWidth)
        )
    }
}

/**
 * A circular transport button with the app's standard focus treatment:
 * scale up on focus and fill with the primary color. Activates on the
 * Center/Enter KeyDown so holding the key auto-repeats for [repeatable]
 * buttons (skip buttons); one-shot buttons ignore auto-repeat. When
 * [onRepeatableSeek] is set, each repeat tick uses [dpadSeekDeltaForHold].
 */
@Composable
private fun PlayerButton(
    onClick: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    repeatable: Boolean = false,
    onRepeatableSeek: ((holdDurationMs: Long) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val activationSeekHold = remember { ActivationSeekHold() }
    val currentRepeatableSeek by rememberUpdatedState(onRepeatableSeek)
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.15f else 1f,
        animationSpec = tween(150)
    )
    Box(
        modifier = modifier
            .size(if (emphasized) 64.dp else 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                when {
                    isFocused -> MaterialTheme.colorScheme.primary
                    emphasized -> Color.White.copy(alpha = 0.25f)
                    else -> Color.White.copy(alpha = 0.15f)
                }
            )
            .semantics { contentDescription = description }
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                val activationKey = event.key == Key.DirectionCenter ||
                    event.key == Key.Enter ||
                    event.key == Key.Spacebar
                if (!activationKey) return@onKeyEvent false
                if (repeatable && currentRepeatableSeek != null) {
                    return@onKeyEvent when (event.type) {
                        KeyEventType.KeyDown -> {
                            activationSeekHold.onKeyDown(SystemClock.uptimeMillis()) { holdMs ->
                                currentRepeatableSeek?.invoke(holdMs)
                            }
                            true
                        }
                        KeyEventType.KeyUp -> {
                            activationSeekHold.reset()
                            true
                        }
                        else -> false
                    }
                }
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                if (!repeatable && event.nativeKeyEvent.repeatCount > 0) {
                    // One-shot buttons ignore key auto-repeat.
                    return@onKeyEvent true
                }
                onClick()
                true
            }
            .pointerInput(Unit) {
                detectTapGestures {
                    if (repeatable && currentRepeatableSeek != null) {
                        currentRepeatableSeek?.invoke(0L)
                    } else {
                        onClick()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Generic selector menu: a row of option chips with TV-style roving
 * highlight. The row itself is the single focus target — Left/Right move the
 * highlight, Center picks the highlighted option and closes, and everything
 * else is consumed so the menu stays modal (Back is handled by the screen).
 */
@Composable
private fun ChoiceMenu(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val touch = LocalUsesTouchInput.current
    var highlighted by remember(selectedIndex) {
        mutableIntStateOf(selectedIndex.coerceIn(0, options.lastIndex))
    }
    val menuFocus = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    val bringIntoViewRequesters = remember(options.size) {
        List(options.size) { BringIntoViewRequester() }
    }
    LaunchedEffect(Unit) {
        if (touch) return@LaunchedEffect
        while (!menuFocus.requestFocus()) delay(50)
    }
    LaunchedEffect(highlighted) {
        bringIntoViewRequesters.getOrNull(highlighted)?.bringIntoView()
    }
    Row(
        modifier = modifier
            .horizontalScroll(scrollState)
            .focusRequester(menuFocus)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        highlighted = (highlighted - 1).coerceAtLeast(0)
                        true
                    }
                    Key.DirectionRight -> {
                        highlighted = (highlighted + 1).coerceAtMost(options.lastIndex)
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.Spacebar -> {
                        if (event.nativeKeyEvent.repeatCount == 0) {
                            onSelect(highlighted)
                        }
                        true
                    }
                    // Back falls through to the screen-level BackHandler,
                    // which closes the menu.
                    Key.Back -> false
                    // Consume everything else so the menu stays modal.
                    else -> true
                }
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { index, option ->
            val isHighlighted = index == highlighted
            val isCurrent = index == selectedIndex
            Box(
                modifier = Modifier
                    .bringIntoViewRequester(bringIntoViewRequesters[index])
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            isHighlighted -> MaterialTheme.colorScheme.primary
                            isCurrent -> Color.White.copy(alpha = 0.25f)
                            else -> Color.White.copy(alpha = 0.15f)
                        }
                    )
                    .then(
                        if (touch) {
                            Modifier.clickable {
                                highlighted = index
                                onSelect(index)
                            }
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = option,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 2,
                )
            }
        }
    }
}

/** One roving row of the subtitle settings panel. */
private sealed interface SubtitlePanelRow

/** A labeled group of option chips picked with Left/Right. */
private class SubtitleChipsRow(
    val label: String,
    val options: List<String>,
    val selectedIndex: Int,
    val apply: (Int) -> Unit
) : SubtitlePanelRow

/** A slider row scrubbed with Left/Right in [SubtitleSliderValue.step] steps. */
private class SubtitleSliderRow(
    val label: String,
    val value: SubtitleSliderValue,
    val apply: (Int) -> Unit
) : SubtitlePanelRow

/**
 * One panel slider's current value and range. [step] is the amount one
 * Left/Right press (or one −/+ tap) moves; [unit] is appended to the readout.
 */
private data class SubtitleSliderValue(
    val value: Int,
    val step: Int,
    val min: Int = 0,
    val max: Int = 100,
    val unit: String = "%"
) {
    /** This value moved by [steps] steps, clamped to [min]..[max]. */
    fun stepped(steps: Int): Int = (value + steps * step).coerceIn(min, max)

    /** The readout, e.g. `20sp` or `40%`. */
    val label: String get() = "$value$unit"

    /** Filled fraction of the track, 0..1. */
    val fraction: Float
        get() = if (max > min) {
            ((value - min).toFloat() / (max - min)).coerceIn(0f, 1f)
        } else {
            0f
        }
}

/**
 * Subtitle customization panel: one row per setting (a size slider, weight
 * chips, text color chips, a background-opacity slider, edge-type chips, an
 * edge strength slider and a bottom-offset slider) plus a Cancel/Save row,
 * rendered with TV-style roving highlight. The panel
 * is a single focus target: Up/Down
 * move between rows, Left/Right move the highlight within a row, Center
 * applies the highlighted option immediately (live preview, kept open for
 * more tweaks) or activates the highlighted button, and everything else is
 * consumed so it stays modal (Back is handled by the screen and cancels).
 */
@Composable
private fun SubtitleSettingsPanel(
    settings: SubtitleSettings,
    onChange: (SubtitleSettings) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = listOf<SubtitlePanelRow>(
        SubtitleSliderRow(
            label = stringResource(R.string.player_subtitle_size),
            value = SubtitleSliderValue(
                value = settings.textSizeSp.roundToInt()
                    .coerceIn(SubtitleSizeMinSp, SubtitleSizeMaxSp),
                step = SubtitleSizeStepSp,
                min = SubtitleSizeMinSp,
                max = SubtitleSizeMaxSp,
                unit = "sp"
            ),
            apply = { onChange(settings.copy(textSizeSp = it.toFloat())) }
        ),
        SubtitleChipsRow(
            label = stringResource(R.string.player_subtitle_weight),
            options = listOf(
                stringResource(R.string.player_subtitle_opt_normal),
                stringResource(R.string.player_subtitle_opt_bold)
            ),
            selectedIndex = SubtitleWeightOptions.indexOf(settings.fontWeight).coerceAtLeast(0),
            apply = { onChange(settings.copy(fontWeight = SubtitleWeightOptions[it])) }
        ),
        SubtitleChipsRow(
            label = stringResource(R.string.player_subtitle_color),
            options = listOf(
                stringResource(R.string.player_subtitle_opt_white),
                stringResource(R.string.player_subtitle_opt_yellow),
                stringResource(R.string.player_subtitle_opt_cyan),
                stringResource(R.string.player_subtitle_opt_green),
                stringResource(R.string.player_subtitle_opt_orange),
                stringResource(R.string.player_subtitle_opt_pink),
                stringResource(R.string.player_subtitle_opt_light_blue)
            ),
            selectedIndex = SubtitleColorOptions.indexOf(settings.colorArgb).coerceAtLeast(0),
            apply = { onChange(settings.copy(colorArgb = SubtitleColorOptions[it])) }
        ),
        SubtitleSliderRow(
            label = stringResource(R.string.player_subtitle_background),
            value = SubtitleSliderValue(
                value = android.graphics.Color.alpha(settings.backgroundArgb) * 100 / 255,
                step = 5
            ),
            apply = { onChange(settings.copy(backgroundArgb = blackWithAlpha(it * 255 / 100))) }
        ),
        SubtitleChipsRow(
            label = stringResource(R.string.player_subtitle_edge),
            options = listOf(
                stringResource(R.string.player_subtitle_opt_none),
                stringResource(R.string.player_subtitle_opt_shadow),
                stringResource(R.string.player_subtitle_opt_outline)
            ),
            selectedIndex = SubtitleEdgeOptions.indexOf(settings.edgeType).coerceAtLeast(0),
            apply = { onChange(settings.copy(edgeType = SubtitleEdgeOptions[it])) }
        ),
        SubtitleSliderRow(
            label = stringResource(R.string.player_subtitle_strength),
            value = SubtitleSliderValue(value = settings.edgeStrengthPercent, step = 5),
            apply = { onChange(settings.copy(edgeStrengthPercent = it)) }
        ),
        SubtitleSliderRow(
            label = stringResource(R.string.player_subtitle_offset),
            value = SubtitleSliderValue(
                value = (settings.bottomPaddingFraction / SubtitleOffsetMax * 100).roundToInt(),
                step = (SubtitleOffsetStep / SubtitleOffsetMax * 100).roundToInt()
            ),
            apply = { onChange(settings.copy(bottomPaddingFraction = it / 100f * SubtitleOffsetMax)) }
        )
    )

    var row by remember { mutableIntStateOf(0) }
    var col by remember {
        val first = rows.filterIsInstance<SubtitleChipsRow>().first()
        mutableIntStateOf(first.selectedIndex.coerceIn(0, first.options.lastIndex))
    }
    // The last roving row is the Cancel/Save buttons.
    val buttonRow = rows.size
    val maxCol: (Int) -> Int = { r ->
        when {
            r == buttonRow -> 1
            r < rows.size -> (rows[r] as? SubtitleChipsRow)?.options?.lastIndex ?: 0
            else -> 0
        }
    }
    val touch = LocalUsesTouchInput.current
    val panelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (touch) return@LaunchedEffect
        while (!panelFocus.requestFocus()) delay(50)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.85f))
            .padding(16.dp)
            .focusRequester(panelFocus)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionUp -> {
                        row = (row - 1).coerceAtLeast(0)
                        col = col.coerceIn(0, maxCol(row))
                        true
                    }
                    Key.DirectionDown -> {
                        row = (row + 1).coerceAtMost(buttonRow)
                        col = col.coerceIn(0, maxCol(row))
                        true
                    }
                    Key.DirectionLeft -> {
                        val panelRow = rows.getOrNull(row)
                        if (panelRow is SubtitleSliderRow) {
                            panelRow.apply(panelRow.value.stepped(-1))
                        } else {
                            col = (col - 1).coerceAtLeast(0)
                        }
                        true
                    }
                    Key.DirectionRight -> {
                        val panelRow = rows.getOrNull(row)
                        if (panelRow is SubtitleSliderRow) {
                            panelRow.apply(panelRow.value.stepped(1))
                        } else {
                            col = (col + 1).coerceAtMost(maxCol(row))
                        }
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.Spacebar -> {
                        if (event.nativeKeyEvent.repeatCount == 0) {
                            when {
                                row == buttonRow -> if (col == 0) onCancel() else onSave()
                                row < rows.size -> when (val panelRow = rows[row]) {
                                    is SubtitleChipsRow -> panelRow.apply(col)
                                    // Sliders scrub with Left/Right; OK does
                                    // nothing.
                                    is SubtitleSliderRow -> {}
                                }
                            }
                        }
                        true
                    }
                    // Back falls through to the screen-level BackHandler,
                    // which cancels the panel.
                    Key.Back -> false
                    // Consume everything else so the panel stays modal.
                    else -> true
                }
            },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEachIndexed { rowIndex, panelRow ->
            when (panelRow) {
                is SubtitleChipsRow -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = panelRow.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.width(110.dp)
                        )
                        // Chips wrap onto extra lines on narrow screens
                        // instead of clipping past the panel edge.
                        FlowRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            panelRow.options.forEachIndexed { optionIndex, option ->
                                val isHighlighted = rowIndex == row && optionIndex == col
                                val isCurrent = optionIndex == panelRow.selectedIndex
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isHighlighted -> MaterialTheme.colorScheme.primary
                                                isCurrent -> Color.White.copy(alpha = 0.25f)
                                                else -> Color.White.copy(alpha = 0.15f)
                                            }
                                        )
                                        .then(
                                            if (touch) {
                                                Modifier.clickable {
                                                    row = rowIndex
                                                    col = optionIndex
                                                    panelRow.apply(optionIndex)
                                                }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                is SubtitleSliderRow -> SubtitleSlider(
                    label = panelRow.label,
                    value = panelRow.value,
                    highlighted = rowIndex == row,
                    onDecrease = if (touch) {
                        { panelRow.apply(panelRow.value.stepped(-1)) }
                    } else {
                        null
                    },
                    onIncrease = if (touch) {
                        { panelRow.apply(panelRow.value.stepped(1)) }
                    } else {
                        null
                    },
                )
            }
        }

        // Cancel / Save row: Left/Right switch buttons, Center activates.
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SubtitlePanelButton(
                label = stringResource(R.string.player_subtitle_cancel),
                highlighted = row == buttonRow && col == 0,
                onClick = if (touch) onCancel else null,
            )
            SubtitlePanelButton(
                label = stringResource(R.string.player_subtitle_save),
                highlighted = row == buttonRow && col == 1,
                onClick = if (touch) onSave else null,
            )
        }
    }
}

/** One Cancel/Save chip of the subtitle settings panel. */
@Composable
private fun SubtitlePanelButton(
    label: String,
    highlighted: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (highlighted) MaterialTheme.colorScheme.primary
                else Color.White.copy(alpha = 0.15f)
            )
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            maxLines = 1
        )
    }
}

/**
 * Slider row: a track with a filled portion proportional to the value plus a
 * readout (percent, or sp for the text size). Scrubbed with Left/Right from
 * the panel's key handler; touch builds pass −/+ buttons.
 */
@Composable
private fun SubtitleSlider(
    label: String,
    value: SubtitleSliderValue,
    highlighted: Boolean,
    onDecrease: (() -> Unit)? = null,
    onIncrease: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.width(110.dp)
        )
        if (onDecrease != null) {
            SubtitlePanelButton(label = "−", highlighted = false, onClick = onDecrease)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value.fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (highlighted) MaterialTheme.colorScheme.primary
                        else Color.White.copy(alpha = 0.6f)
                    )
            )
        }
        Text(
            text = value.label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            textAlign = TextAlign.End,
            modifier = Modifier.width(40.dp)
        )
        if (onIncrease != null) {
            SubtitlePanelButton(label = "+", highlighted = false, onClick = onIncrease)
        }
    }
}

private data class CachedExternalSubtitle(
    val nId: String,
    val label: String,
    val language: String?,
    val file: File,
)

/** Drop BOM and ensure SubRip blocks end cleanly for the parser. */
private fun normalizeDownloadedSrt(raw: String): String =
    raw.removePrefix("\uFEFF").trimEnd() + "\n"

private fun buildPlaybackMediaItem(
    streamUrl: String,
    externalSubtitles: List<CachedExternalSubtitle>,
    selectNId: String?,
): MediaItem {
    val builder = MediaItem.Builder().setUri(streamUrl)
    if (externalSubtitles.isNotEmpty()) {
        val configurations = externalSubtitles.map { ext ->
            MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(ext.file))
                .setId(ext.nId)
                .setMimeType(MimeTypes.APPLICATION_SUBRIP)
                .setLabel(ext.label)
                .setLanguage(ext.language ?: "und")
                .setSelectionFlags(
                    if (ext.nId == selectNId) {
                        C.SELECTION_FLAG_DEFAULT or C.SELECTION_FLAG_AUTOSELECT
                    } else {
                        0
                    },
                )
                .build()
        }
        builder.setSubtitleConfigurations(configurations)
    }
    return builder.build()
}

/** One selectable embedded track (audio or subtitle text) in the video. */
private class MediaTrack(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
    val trackId: String? = null,
)

/** Collects every supported embedded track of one type from a [Tracks] snapshot. */
private fun tracksOfType(tracks: Tracks, type: Int): List<MediaTrack> = buildList {
    tracks.groups.forEach { group ->
        if (group.type == type) {
            repeat(group.length) { i ->
                if (group.isTrackSupported(i)) {
                    val format = group.getTrackFormat(i)
                    add(
                        MediaTrack(
                            group = group,
                            trackIndex = i,
                            label = trackLabel(format, i),
                            trackId = format.id,
                        ),
                    )
                }
            }
        }
    }
}

/** Human-readable label for an embedded track: its name, language, or index. */
private fun trackLabel(format: Format, index: Int): String {
    format.label?.takeIf { it.isNotBlank() }?.let { return it }
    format.language?.takeIf { it.isNotBlank() }?.let { lang ->
        Locale.forLanguageTag(lang).displayLanguage.takeIf {
            it.isNotBlank() && !it.equals(lang, ignoreCase = true)
        }?.let { return it }
        return lang.uppercase(Locale.US)
    }
    return "Track ${index + 1}"
}

/** Renders a playback speed as a compact label: 1x, 1.25x, 1.5x… */
private fun speedLabel(speed: Float): String =
    if (speed == speed.toInt().toFloat()) "${speed.toInt()}x" else "${speed}x"

/** The classes of playback failure the error card can describe. */
private enum class PlaybackErrorKind {
    /** The device couldn't decode the media (codec unsupported/failing). */
    Decode,

    /** The stream couldn't be fetched (network/HTTP problem). */
    Network,

    /** Anything else. */
    Generic
}

/**
 * Strips embedded cue positioning (line/anchor/position/size and vertical
 * writing) so every cue renders at the default spot: bottom-center of the
 * [SubtitleView], offset by its bottom padding fraction.
 */
private fun forceBottomCues(cues: List<Cue>): List<Cue> = cues.map { cue ->
    cue.buildUpon()
        .setLine(Cue.DIMEN_UNSET, Cue.TYPE_UNSET)
        .setLineAnchor(Cue.TYPE_UNSET)
        .setPosition(Cue.DIMEN_UNSET)
        .setPositionAnchor(Cue.TYPE_UNSET)
        .setSize(Cue.DIMEN_UNSET)
        .setBitmapHeight(Cue.DIMEN_UNSET)
        .setVerticalType(Cue.TYPE_UNSET)
        .build()
}

/** Human-readable name for a video sample mime type, or null if unknown. */
private fun codecDisplayName(sampleMimeType: String?): String? = when (sampleMimeType) {    MimeTypes.VIDEO_H265 -> "HEVC (x265)"
    MimeTypes.VIDEO_H264 -> "H.264 (x264)"
    MimeTypes.VIDEO_H263 -> "H.263"
    MimeTypes.VIDEO_AV1 -> "AV1"
    MimeTypes.VIDEO_VP8 -> "VP8"
    MimeTypes.VIDEO_VP9 -> "VP9"
    MimeTypes.VIDEO_MPEG2 -> "MPEG-2"
    MimeTypes.VIDEO_MP4V -> "MPEG-4"
    null -> null
    else -> sampleMimeType
}

/** Centered playback-failure card with a retry action. */
@Composable
private fun PlayerError(
    kind: PlaybackErrorKind,
    codec: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = when (kind) {
                PlaybackErrorKind.Decode ->
                    codec?.let { stringResource(R.string.player_error_decode_codec, it) }
                        ?: stringResource(R.string.player_error_decode)
                PlaybackErrorKind.Network -> stringResource(R.string.player_error_network)
                PlaybackErrorKind.Generic -> stringResource(R.string.player_error)
            },
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Button(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

/** Seeks by [deltaMs], clamped to the stream's bounds. */
private fun seekBy(player: Player, deltaMs: Long) {
    val duration = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
    val target = (player.currentPosition + deltaMs).coerceIn(0L, duration)
    player.seekTo(target)
}

/**
 * Formats a position as m:ss or h:mm:ss (latin digits for timecodes).
 * [showHours] forces the hours field, so the elapsed and total times of a
 * video share one shape and stay aligned next to the seek bar.
 */
private fun formatTime(ms: Long, showHours: Boolean = false): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (showHours || hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

/**
 * User-customizable subtitle appearance, persisted in SharedPreferences so
 * the choice survives restarts. [edgeType] is a [CaptionStyleCompat] edge
 * constant; [fontWeight] is an OpenType weight (400 normal, 700 bold);
 * [edgeStrengthPercent] scales the edge (shadow/outline) visibility;
 * [bottomPaddingFraction] is the subtitle's distance from the screen bottom
 * as a fraction of the view height; the color fields are raw ARGB ints.
 */
private data class SubtitleSettings(
    val textSizeSp: Float = 20f,
    val fontWeight: Int = 400,
    val colorArgb: Int = android.graphics.Color.WHITE,
    val backgroundArgb: Int = android.graphics.Color.TRANSPARENT,
    val edgeType: Int = CaptionStyleCompat.EDGE_TYPE_NONE,
    val edgeStrengthPercent: Int = 100,
    val bottomPaddingFraction: Float = 0.02f
)

private const val SUBTITLE_PREFS_FILE = "player_subtitle_settings"

// Subtitle-size slider range in sp, tuned for 10-foot TV viewing, stepping
// [SubtitleSizeStepSp] per press.
private const val SubtitleSizeMinSp = 14
private const val SubtitleSizeMaxSp = 36
private const val SubtitleSizeStepSp = 2

/** Subtitle font-weight choices (OpenType weights). */
private val SubtitleWeightOptions = listOf(400, 700)

private val SubtitleColorOptions = listOf(
    android.graphics.Color.WHITE,
    android.graphics.Color.YELLOW,
    0xFF00E5FF.toInt(), // cyan
    0xFF9CCC65.toInt(), // soft green
    0xFFFF9800.toInt(), // orange
    0xFFFF4081.toInt(), // pink
    0xFF4FC3F7.toInt() // light blue
)

private val SubtitleEdgeOptions = listOf(
    CaptionStyleCompat.EDGE_TYPE_NONE,
    CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
    CaptionStyleCompat.EDGE_TYPE_OUTLINE
)

// Bottom-offset slider range, as a fraction of the video height. The slider
// works in percent of this range, stepping [SubtitleOffsetStep] per press.
private const val SubtitleOffsetMax = 0.3f
private const val SubtitleOffsetStep = 0.01f

/** Black with the given 0-255 alpha; the base for bg/edge colors. */
private fun blackWithAlpha(alpha: Int): Int = alpha.coerceIn(0, 255) shl 24

private fun loadSubtitleSettings(context: android.content.Context): SubtitleSettings {
    val prefs = context.getSharedPreferences(SUBTITLE_PREFS_FILE, android.content.Context.MODE_PRIVATE)
    return SubtitleSettings(
        textSizeSp = prefs.getFloat("size", 20f),
        fontWeight = prefs.getInt("weight", 400),
        colorArgb = prefs.getInt("color", android.graphics.Color.WHITE),
        backgroundArgb = prefs.getInt("background", android.graphics.Color.TRANSPARENT),
        edgeType = prefs.getInt("edge", CaptionStyleCompat.EDGE_TYPE_NONE),
        edgeStrengthPercent = prefs.getInt("edge_strength", 100),
        bottomPaddingFraction = prefs.getFloat("bottom", 0.02f)
    )
}

private fun saveSubtitleSettings(context: android.content.Context, settings: SubtitleSettings) {
    context.getSharedPreferences(SUBTITLE_PREFS_FILE, android.content.Context.MODE_PRIVATE)
        .edit()
        .putFloat("size", settings.textSizeSp)
        .putInt("weight", settings.fontWeight)
        .putInt("color", settings.colorArgb)
        .putInt("background", settings.backgroundArgb)
        .putInt("edge", settings.edgeType)
        .putInt("edge_strength", settings.edgeStrengthPercent)
        .putFloat("bottom", settings.bottomPaddingFraction)
        .apply()
}

/** Pushes [settings] onto [view]; [typeface] keeps the app's subtitle face. */
private fun applySubtitleSettings(
    view: SubtitleView,
    settings: SubtitleSettings,
    typeface: android.graphics.Typeface?
) {
    view.setStyle(
        CaptionStyleCompat(
            settings.colorArgb,
            settings.backgroundArgb,
            android.graphics.Color.TRANSPARENT,
            settings.edgeType,
            blackWithAlpha(settings.edgeStrengthPercent * 255 / 100),
            weightedTypeface(typeface, settings.fontWeight)
        )
    )
    view.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, settings.textSizeSp)
    view.setBottomPaddingFraction(settings.bottomPaddingFraction)
}

/** Applies the chosen weight on top of the base subtitle face. */
private fun weightedTypeface(
    base: android.graphics.Typeface?,
    weight: Int
): android.graphics.Typeface? {
    if (base == null || weight == SubtitleWeightOptions.first()) return base
    return android.graphics.Typeface.create(base, weight, false)
}
