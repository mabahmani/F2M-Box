package com.mab.f2mbox.desktop.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.mab.f2mbox.ui.common.F2mLazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionOff
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.awt.SwingPanel
import com.mab.f2mbox.desktop.platform.LocalWindowFullscreen
import com.mab.f2mbox.desktop.platform.Strings
import com.mab.f2mbox.desktop.platform.defaultAppSupportDir
import com.mab.f2mbox.subdl.SubDlSubtitle
import com.mab.f2mbox.subdl.menuLabel
import com.mab.f2mbox.subdl.normalizeDownloadedSrt
import com.mab.f2mbox.ui.player.DefaultOnlineSubtitleSearchStrings
import com.mab.f2mbox.ui.player.OnlineSubtitleSearchPanel
import com.mab.f2mbox.desktop.player.EngineEvent
import com.mab.f2mbox.desktop.player.SubtitleCue
import com.mab.f2mbox.desktop.player.SubtitleStyle
import com.mab.f2mbox.desktop.player.TrackInfo
import com.mab.f2mbox.desktop.player.ExternalPlay
import com.mab.f2mbox.desktop.player.VlcDiscovery
import com.mab.f2mbox.desktop.player.VlcPlayerEngine
import com.mab.f2mbox.desktop.ui.common.LocalSubtitleStyleStore
import com.mab.f2mbox.ui.common.rememberCardHighlight
import java.awt.BorderLayout
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import javax.swing.JPanel
import javax.swing.SwingUtilities
import kotlin.math.roundToInt
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.mab.f2mbox.ui.player.ActivationSeekHold
import com.mab.f2mbox.ui.player.DpadHorizontalSeekHold
import com.mab.f2mbox.data.PlaybackProgress
import com.mab.f2mbox.ui.player.LocalPlaybackProgressStore
import com.mab.f2mbox.ui.player.LocalPlaybackResumeStrings
import com.mab.f2mbox.ui.player.PlaybackResumeMinPositionMs
import com.mab.f2mbox.ui.player.PlaybackResumePrompt
import com.mab.f2mbox.ui.player.dpadSeekDeltaForHold
import com.mab.f2mbox.ui.player.shouldOfferResume

/** How long the overlay stays up after the last interaction. */
private const val ControlsHideDelayMs = 4_000L

/** Minimum distance between two seeks, so key auto-repeat doesn't spam. */
private const val SeekThrottleMs = 120L

/** How long the hidden-mode seek OSD stays up. */
private const val SeekOsdDelayMs = 900L

private const val OneHourMs = 3_600_000L
private const val UnknownDurationLabel = "--:--"

/** libvlc's "no track selected" marker. */
private const val TrackOff = -1

/**
 * In-app player, desktop: the Android TV chrome (top scrim, transport row,
 * seek bar, speed/track menus, subtitle-customize panel, seek OSD, error
 * card) drives a [VlcPlayerEngine] whose video surface is an AWT component
 * under a [SwingPanel]; the Compose overlay draws on top of it.
 *
 * Subtitles are rendered by libvlc itself (both embedded text tracks and
 * styling), so there is no custom SubtitleView layer as on Android. The
 * subtitle look is applied as global freetype args when the engine is built
 * — see [SubtitleStyle] and the customize panel; saving a change rebuilds
 * the engine at the current position. Backspace/ESC walk the same layered
 * Back chain: cancel a menu/panel, exit window fullscreen, hide the controls,
 * then leave the screen. **F** toggles window fullscreen.
 */
@Composable
fun PlayerScreen(
    url: String,
    title: String,
    contentKey: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitleUrl: String? = null,
    subtitleSearch: com.mab.f2mbox.data.SubtitleSearchContext? = null,
    scraper: com.mab.f2mbox.scraper.F2MScraper? = null,
    registerEsc: ((() -> Unit)?) -> Unit = {},
) {
    val discovery = remember { VlcDiscovery.findLibVlc() }
    val windowFullscreen = LocalWindowFullscreen.current

    if (discovery.isFailure) {
        VlcSetupCard(
            message = discovery.exceptionOrNull()?.message ?: Strings.playerError,
            url = url,
            onPlayExternally = { ExternalPlay.open(url) },
            onNavigateBack = onNavigateBack,
            modifier = modifier
        )
        return
    }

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

    // Playback snapshot, driven by the engine's events (no polling).
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var everPlayed by remember { mutableStateOf(false) }
    /** False while the engine is building or waiting for the first `playing` after a rebuild. */
    var playbackReady by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var bufferPercent by remember { mutableFloatStateOf(0f) }
    // Why playback failed: null while healthy. libvlc reports no codec
    // name in its error event, so the codec detail of the Android build
    // has no counterpart here.
    var errorKind by remember { mutableStateOf<EngineEvent.ErrorKind?>(null) }
    var audioTracks by remember { mutableStateOf(emptyList<TrackInfo>()) }
    var subtitleTracks by remember { mutableStateOf(emptyList<TrackInfo>()) }
    var currentAudioId by remember { mutableIntStateOf(TrackOff) }
    var currentSubtitleId by remember { mutableIntStateOf(TrackOff) }

    var engine by remember { mutableStateOf<VlcPlayerEngine?>(null) }
    // Bumped by the error card's retry: recreates the engine fresh.
    var retryNonce by remember { mutableIntStateOf(0) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }

    // Subtitle look. The saved style is loaded from the desktop store; the
    // panel edits a draft; Save persists it and bumps [styleRevision] so the
    // engine is rebuilt with the new global freetype args, resuming at the
    // current position. (libvlc only reads subtitle styling from global
    // factory args, not per-media options — see SubtitleStyle.)
    val styleStore = LocalSubtitleStyleStore.current
    var subtitleStyle by remember { mutableStateOf(styleStore.load()) }
    var subtitleDraft by remember { mutableStateOf(subtitleStyle) }
    var subtitlePanelVisible by remember { mutableStateOf(false) }
    var onlineSubtitlePanelVisible by remember { mutableStateOf(false) }
    val onlineSubtitleStrings = DefaultOnlineSubtitleSearchStrings
    var externalSubtitles by remember(url) { mutableStateOf(listOf<CachedExternalSubtitle>()) }
    var pendingAttachNId by remember { mutableStateOf<String?>(null) }
    var subtitleDownloadInProgress by remember { mutableStateOf(false) }
    var subtitleDownloadError by remember { mutableStateOf<String?>(null) }
    val subtitleAttachScope = rememberCoroutineScope()
    // Position to resume at when an engine rebuild interrupts playback.
    var resumeAtMs by remember(url, initialPositionMs) {
        mutableLongStateOf(initialPositionMs)
    }
    var styleRevision by remember { mutableIntStateOf(0) }

    // One persistent AWT host for the libvlc video surface. Tearing down and
    // recreating the Compose<->AWT interop (as keying a SwingPanel by engine
    // does) leaves a black frame and can strand playback; instead we mount
    // this host once and swap the engine's surface inside it when the engine
    // is rebuilt (e.g. after saving subtitle styling).
    // Dark, opaque AWT host: an empty default JPanel is light grey and would
    // flash white behind the spinner while the engine builds off-thread.
    val videoHost = remember {
        JPanel(BorderLayout()).apply {
            background = java.awt.Color.BLACK
            isOpaque = true
        }
    }

    // Build the engine off the UI thread: constructing libVLC's
    // MediaPlayerFactory (and its AWT component) is a multi-second native
    // initialisation. Building it inline during composition froze the window
    // and delayed the player from appearing; now navigation is instant and a
    // spinner shows until the first `playing` event. The engine's surface is
    // mounted/released by the DisposableEffect(engine) below.
    LaunchedEffect(url, retryNonce, styleRevision) {
        errorKind = null
        playbackReady = false
        isBuffering = false
        val startAt = resumeAtMs
        val holder = AtomicReference<VlcPlayerEngine?>(null)
        try {
            val created = withContext(Dispatchers.IO) {
                VlcPlayerEngine(
                    url = url,
                    extraArgs = emptyList(),
                    subtitleStyle = subtitleStyle,
                    startPositionMs = startAt,
                    nativeLocation = discovery.getOrNull(),
                    listener = { event ->
                        when (event) {
                            is EngineEvent.Playing -> {
                                isPlaying = true
                                everPlayed = true
                                playbackReady = true
                                isBuffering = false
                            }
                            is EngineEvent.Paused -> isPlaying = false
                            is EngineEvent.Buffering -> {
                                bufferPercent = event.percent
                                isBuffering = event.percent < 100f
                            }
                            is EngineEvent.Position -> {
                                positionMs = event.ms.coerceAtLeast(0L)
                                durationMs = event.durationMs.takeIf { it > 0 } ?: 0L
                            }
                            is EngineEvent.Rate -> playbackSpeed = event.rate
                            is EngineEvent.TracksReady -> {
                                audioTracks = event.audio.filter { it.id >= 0 }
                                subtitleTracks = event.subtitles.filter { it.id >= 0 }
                                currentAudioId = event.currentAudio
                                currentSubtitleId = event.currentSubtitle
                            }
                            is EngineEvent.Error -> errorKind = event.kind
                        }
                    },
                ).also { holder.set(it) }
            }
            // Hand ownership to the state; DisposableEffect(engine) releases it
            // on the next change or when this screen leaves composition.
            engine = created
            holder.set(null)
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            errorKind = EngineEvent.ErrorKind.Source
        } finally {
            // Cancelled/failed before hand-off (or after building but before
            // assignment): release whatever we built so the native resources
            // are not leaked.
            holder.getAndSet(null)?.releaseAsync()
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    // Bumped on every interaction so the auto-hide timer restarts.
    var interaction by remember { mutableIntStateOf(0) }

    var speedMenuVisible by remember { mutableStateOf(false) }
    var subtitleMenuVisible by remember { mutableStateOf(false) }
    var audioMenuVisible by remember { mutableStateOf(false) }

    LaunchedEffect(engine) {
        val bound = engine ?: return@LaunchedEffect
        externalSubtitles.forEach { cached ->
            bound.addSubtitleFile(cached.file.absolutePath, select = false)
        }
    }

    // Fallback: if VLC exposes the new track before attach returns, ensure it is selected.
    LaunchedEffect(subtitleTracks, currentSubtitleId, pendingAttachNId) {
        val nId = pendingAttachNId ?: return@LaunchedEffect
        val track = subtitleTracks.find { trackDescribesSubDlId(it.label, nId) }
            ?: subtitleTracks.lastOrNull { it.label.endsWith(".srt", ignoreCase = true) }
            ?: return@LaunchedEffect
        if (currentSubtitleId != track.id) {
            engine?.selectSubtitle(track.id)
        }
    }

    val isEnded = durationMs > 0 && positionMs >= durationMs - 1_000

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

    // Layered Back: cancel a menu, then hide the controls, then leave —
    // the desktop port of the Android BackHandler chain. ESC reaches it
    // through the app root's escHandler; Backspace is handled in-screen.
    // Mouse behavior over the video surface: movement/click reveals the
    // overlay (and resets the auto-hide timer). This runs on the Compose
    // side — with interop blending the AWT surface forwards its mouse
    // events into the Compose scene, so the root pointer handlers below
    // (not an AWT listener) wake the controls.
    val mouseWake: () -> Unit = {
        controlsVisible = true
        interaction++
    }

    val isWindowFullscreen = windowFullscreen?.isFullscreen == true
    val toggleWindowFullscreen: () -> Unit = {
        windowFullscreen?.toggle()
        interaction++
    }
    val layeredBack: () -> Unit = {
        when {
            onlineSubtitlePanelVisible -> onlineSubtitlePanelVisible = false
            subtitlePanelVisible -> {
                // Cancel the panel: discard the draft.
                subtitleDraft = subtitleStyle
                subtitlePanelVisible = false
            }
            speedMenuVisible || subtitleMenuVisible || audioMenuVisible -> {
                speedMenuVisible = false
                subtitleMenuVisible = false
                audioMenuVisible = false
            }
            windowFullscreen?.isFullscreen == true -> windowFullscreen.exit()
            controlsVisible -> controlsVisible = false
            else -> leavePlayer()
        }
    }
    SideEffect { registerEsc(layeredBack) }
    DisposableEffect(Unit) {
        onDispose { registerEsc(null) }
    }

    // Mount the current engine's surface into the stable host and keep it in
    // sync as the engine is rebuilt. Interop is created once (below); only
    // the child AWT component swaps here. The engine built asynchronously by
    // the LaunchedEffect above is owned here, so it is released when the
    // engine changes or the screen leaves composition.
    DisposableEffect(engine) {
        val boundEngine = engine
        val surface = boundEngine?.componentSurface
        // Deliberately no AWT mouse listeners here: the surface must stay
        // listener-free so Compose's interop event forwarding can deliver
        // clicks over the video to the overlay controls. All mouse handling
        // lives on the Compose side (see mouseWake / root pointer handlers).
        if (surface != null) {
            surface.isFocusable = false
            // Match the dark host so the brief gap before the first frame is
            // black rather than the component's default light background.
            surface.isOpaque = true
            surface.background = java.awt.Color.BLACK
            SwingUtilities.invokeLater {
                videoHost.removeAll()
                videoHost.add(surface, BorderLayout.CENTER)
                videoHost.revalidate()
                videoHost.repaint()
            }
        }
        onDispose {
            val bound = boundEngine ?: return@onDispose
            // Do not block composition on libVLC stop (HTTPS teardown can take
            // seconds). Detach the surface on the EDT; native release runs async.
            bound.releaseAsync()
            val surf = surface
            SwingUtilities.invokeLater {
                if (surf != null && surf.parent === videoHost) {
                    videoHost.remove(surf)
                    videoHost.revalidate()
                    videoHost.repaint()
                }
            }
        }
    }

    // Panel actions. Save persists the draft and rebuilds the engine (at the
    // current position) so the new global freetype args take effect; Cancel
    // drops the draft.
    val openSubtitleSettings: () -> Unit = {
        subtitleDraft = subtitleStyle
        subtitleMenuVisible = false
        subtitlePanelVisible = true
        interaction++
    }
    val saveSubtitlePanel: () -> Unit = {
        styleStore.save(subtitleDraft)
        subtitleStyle = subtitleDraft
        resumeAtMs = positionMs
        subtitlePanelVisible = false
        styleRevision++
        interaction++
    }
    val cancelSubtitlePanel: () -> Unit = {
        subtitleDraft = subtitleStyle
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
        if (controlsVisible) {
            while (!playPauseFocus.requestFocus()) delay(50)
        } else {
            while (!surfaceFocus.requestFocus()) delay(50)
        }
    }

    // Auto-hide: the overlay goes away after [ControlsHideDelayMs] without
    // interaction (the Android port's cadence). Every interaction bumps
    // [interaction], restarting this timer.
    LaunchedEffect(interaction) {
        if (controlsVisible) {
            delay(ControlsHideDelayMs)
            if (!speedMenuVisible && !subtitleMenuVisible && !audioMenuVisible &&
                !subtitlePanelVisible && !onlineSubtitlePanelVisible
            ) {
                controlsVisible = false
            }
        }
    }

    // Seek OSD: shown while seeking from the hidden-controls mode.
    var seekOsdVisible by remember { mutableStateOf(false) }
    var seekOsdNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(seekOsdVisible, seekOsdNonce) {
        if (seekOsdVisible) {
            delay(SeekOsdDelayMs)
            seekOsdVisible = false
        }
    }

    val currentEngine: VlcPlayerEngine? = engine

    // All seeks funnel through one throttled entry point: key auto-repeat
    // fires far faster than a player should re-seek.
    val lastSeekAt = remember { mutableLongStateOf(0L) }
    val seek: (Long) -> Unit = { deltaMs ->
        val now = System.currentTimeMillis()
        if (now - lastSeekAt.longValue >= SeekThrottleMs) {
            lastSeekAt.longValue = now
            currentEngine?.seekBy(deltaMs)
        }
    }
    val horizontalSeekHold = remember { DpadHorizontalSeekHold() }
    LaunchedEffect(controlsVisible) {
        if (controlsVisible) horizontalSeekHold.reset()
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
                    val now = System.currentTimeMillis()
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
                        // Hidden mode: Center/Up/Down/Enter/Space open the
                        // controls; visible mode: everything falls through
                        // to the focused control.
                        Key.DirectionCenter, Key.Enter, Key.Spacebar,
                        Key.DirectionUp, Key.DirectionDown -> {
                            if (!controlsVisible) {
                                controlsVisible = true
                                true
                            } else {
                                false
                            }
                        }
                        // ESC is layered-back at the app root; Backspace
                        // does the same thing here.
                        Key.Backspace -> {
                            layeredBack()
                            true
                        }
                        Key.F -> {
                            if (!subtitlePanelVisible) {
                                toggleWindowFullscreen()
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
                // Mouse movement over the video wakes the overlay. Compose
                // receives these events because the AWT video surface has no
                // mouse listeners of its own (see VlcPlayerEngine /
                // DisposableEffect above), so interop forwarding hands them to
                // the scene.
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Move) mouseWake()
                        }
                    }
                }
                // Single click (press) reveals/keeps the overlay; a double
                // click walks the Back chain (hide controls, then leave).
                // Interactive controls consume their own presses first, so
                // their clicks never reach this background handler.
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            mouseWake()
                            tryAwaitRelease()
                        },
                        onDoubleTap = { layeredBack() }
                    )
                }
        ) {
            // One persistent AWT host for the libvlc video surface. It is
            // mounted once (compose interop is stable across engine
            // rebuilds); the engine's surface is added/swapped inside it by
            // the DisposableEffect above. The surface is deliberately
            // listener-free so Compose's interop forwarding keeps delivering
            // mouse events to the overlay controls above it.
            SwingPanel(
                factory = { videoHost },
                modifier = Modifier.fillMaxSize()
            )

            val showLoadingOverlay = errorKind == null && (!playbackReady || isBuffering)
            if (showLoadingOverlay) {
                PlayerLoadingOverlay(
                    buffering = playbackReady && isBuffering,
                    bufferPercent = bufferPercent,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            errorKind?.let { kind ->
                PlayerError(
                    kind = kind,
                    onRetry = {
                        errorKind = null
                        everPlayed = false
                        playbackReady = false
                        positionMs = 0
                        resumeAtMs = 0
                        retryNonce++
                    },
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            PlayerControls(
                engine = currentEngine,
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
                    currentEngine?.setRate(it)
                    speedMenuVisible = false
                    interaction++
                },
                subtitleTracks = subtitleTracks,
                currentSubtitleId = currentSubtitleId,
                subtitleMenuVisible = subtitleMenuVisible,
                onToggleSubtitleMenu = {
                    subtitleMenuVisible = !subtitleMenuVisible
                    if (subtitleMenuVisible) {
                        speedMenuVisible = false
                        audioMenuVisible = false
                        engine?.refreshTracks()
                    }
                    interaction++
                },
                onSubtitleSelect = { trackId ->
                    currentEngine?.selectSubtitle(trackId)
                    subtitleMenuVisible = false
                    interaction++
                },
                onOpenSubtitleSettings = openSubtitleSettings,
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
                    val dlScraper = scraper
                    if (nId == null || dlScraper == null) {
                        subtitleDownloadError = "Subtitle id is missing"
                    } else {
                        subtitleDownloadError = null
                        subtitleDownloadInProgress = true
                        subtitleAttachScope.launch {
                            val outcome = runCatching {
                                val srt = dlScraper.downloadSubtitleSrt(nId).getOrThrow()
                                val file = withContext(Dispatchers.IO) {
                                    val dir = defaultAppSupportDir().resolve("subdl")
                                    Files.createDirectories(dir)
                                    dir.resolve("$nId.srt").toFile().apply {
                                        writeText(normalizeDownloadedSrt(srt), Charsets.UTF_8)
                                    }
                                }
                                val label = picked.menuLabel()
                                val lang = picked.language?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                                externalSubtitles = externalSubtitles.filter { it.nId != nId } +
                                    CachedExternalSubtitle(nId, label, lang, file)
                                pendingAttachNId = nId
                                val attached = withContext(Dispatchers.IO) {
                                    engine?.addSubtitleFile(file.absolutePath, select = true) == true
                                }
                                subtitleDownloadInProgress = false
                                if (attached) {
                                    pendingAttachNId = null
                                    onlineSubtitlePanelVisible = false
                                    subtitleMenuVisible = false
                                } else {
                                    pendingAttachNId = null
                                    subtitleDownloadError = "Could not attach subtitle to playback"
                                }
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
                audioTracks = audioTracks,
                currentAudioId = currentAudioId,
                audioMenuVisible = audioMenuVisible,
                onToggleAudioMenu = {
                    audioMenuVisible = !audioMenuVisible
                    if (audioMenuVisible) {
                        speedMenuVisible = false
                        subtitleMenuVisible = false
                    }
                    interaction++
                },
                onAudioSelect = { trackId ->
                    currentEngine?.selectAudio(trackId)
                    audioMenuVisible = false
                    interaction++
                },
                onSeek = {
                    seek(it)
                    interaction++
                },
                onSeekTo = { targetMs ->
                    currentEngine?.seekTo(targetMs)
                    interaction++
                },
                onInteraction = { interaction++ },
                onBack = leavePlayer,
                isWindowFullscreen = isWindowFullscreen,
                onToggleFullscreen = toggleWindowFullscreen,
                playPauseFocus = playPauseFocus,
                speedButtonFocus = speedButtonFocus,
                subtitleButtonFocus = subtitleButtonFocus,
                audioButtonFocus = audioButtonFocus,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (controlsVisible) 1f else 0f)
            )

            if (subtitlePanelVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    SubtitleSettingsPanel(
                        style = subtitleDraft,
                        onChange = { subtitleDraft = it },
                        onSave = saveSubtitlePanel,
                        onCancel = cancelSubtitlePanel
                    )
                }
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
                        onSeekTo = { targetMs -> currentEngine?.seekTo(targetMs) },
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
    engine: VlcPlayerEngine?,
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
    subtitleTracks: List<TrackInfo>,
    currentSubtitleId: Int,
    subtitleMenuVisible: Boolean,
    onToggleSubtitleMenu: () -> Unit,
    onSubtitleSelect: (Int) -> Unit,
    onOpenSubtitleSettings: () -> Unit,
    subtitleSearch: com.mab.f2mbox.data.SubtitleSearchContext?,
    scraper: com.mab.f2mbox.scraper.F2MScraper?,
    onOpenOnlineSubtitleSearch: () -> Unit,
    onlineSubtitlePanelVisible: Boolean,
    onOnlineSubtitlePicked: (SubDlSubtitle) -> Unit,
    subtitleDownloadInProgress: Boolean,
    subtitleDownloadError: String?,
    onlineSubtitleStrings: com.mab.f2mbox.ui.player.OnlineSubtitleSearchStrings,
    audioTracks: List<TrackInfo>,
    currentAudioId: Int,
    audioMenuVisible: Boolean,
    onToggleAudioMenu: () -> Unit,
    onAudioSelect: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    onInteraction: () -> Unit,
    onBack: () -> Unit,
    isWindowFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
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
            if (engine != null) {
                when {
                    isEnded -> {
                        engine.seekTo(0)
                        engine.play()
                    }
                    isPlaying -> engine.pause()
                    else -> engine.play()
                }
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
            PlayerButton(onClick = onBack, description = Strings.back, enabled = visible) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
            }
            Text(
                text = title.ifBlank { Strings.trailer },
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
                    add(Strings.playerSubtitlesOff)
                    if (showOnlineSearch) add(Strings.playerSubtitlesOnline)
                    add(Strings.playerSubtitleCustomize)
                    subtitleTracks.forEach { add(it.label) }
                }
                val selected = subtitleTracks.indexOfFirst { it.id == currentSubtitleId }
                ChoiceMenu(
                    options = options,
                    selectedIndex = when {
                        selected < 0 || currentSubtitleId == TrackOff -> offIndex
                        else -> tracksStartIndex + selected
                    },
                    onSelect = { index ->
                        when {
                            index == offIndex -> onSubtitleSelect(TrackOff)
                            onlineIndex >= 0 && index == onlineIndex -> onOpenOnlineSubtitleSearch()
                            index == customizeIndex -> onOpenSubtitleSettings()
                            index >= tracksStartIndex ->
                                onSubtitleSelect(subtitleTracks[index - tracksStartIndex].id)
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
            if (audioMenuVisible) {
                val options = buildList {
                    add(Strings.playerAudioAuto)
                    audioTracks.forEach { add(it.label) }
                }
                val selected = audioTracks.indexOfFirst { it.id == currentAudioId }
                ChoiceMenu(
                    options = options,
                    selectedIndex = if (selected >= 0) selected + 1 else 0,
                    onSelect = { index ->
                        onAudioSelect(
                            // "Auto" = the first track; libvlc has no explicit
                            // auto marker (-1 would mute entirely).
                            if (index == 0) audioTracks.firstOrNull()?.id ?: TrackOff
                            else audioTracks[index - 1].id
                        )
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
                    description = Strings.playerSkipBack,
                    repeatable = true,
                    onRepeatableSeek = { holdMs -> onSeek(-dpadSeekDeltaForHold(holdMs)) },
                    enabled = visible
                ) {
                    Icon(Icons.Default.Replay10, null, tint = Color.White)
                }
                PlayerButton(
                    onClick = togglePlayPause,
                    description = when {
                        isEnded -> Strings.playerReplay
                        isPlaying -> Strings.playerPause
                        else -> Strings.playerPlay
                    },
                    focusRequester = playPauseFocus,
                    emphasized = true,
                    enabled = visible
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
                    description = Strings.playerSkipForward,
                    repeatable = true,
                    onRepeatableSeek = { holdMs -> onSeek(dpadSeekDeltaForHold(holdMs)) },
                    enabled = visible
                ) {
                    Icon(Icons.Default.Forward10, null, tint = Color.White)
                }
                PlayerButton(
                    onClick = onToggleSpeedMenu,
                    description = Strings.playerSpeed,
                    focusRequester = speedButtonFocus,
                    enabled = visible
                ) {
                    Text(
                        text = speedLabel(playbackSpeed),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                }
                if (subtitleTracks.isNotEmpty() || subtitleSearch != null) {
                    val subtitlesOn = subtitleTracks.any { it.id == currentSubtitleId }
                    PlayerButton(
                        onClick = onToggleSubtitleMenu,
                        description = Strings.playerSubtitles,
                        focusRequester = subtitleButtonFocus,
                        enabled = visible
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
                        description = Strings.playerAudio,
                        focusRequester = audioButtonFocus,
                        enabled = visible
                    ) {
                        Icon(Icons.Default.Audiotrack, null, tint = Color.White)
                    }
                }
                PlayerButton(
                    onClick = onToggleFullscreen,
                    description = if (isWindowFullscreen) {
                        Strings.playerExitFullscreen
                    } else {
                        Strings.playerFullscreen
                    },
                    enabled = visible
                ) {
                    Icon(
                        if (isWindowFullscreen) {
                            Icons.Default.FullscreenExit
                        } else {
                            Icons.Default.Fullscreen
                        },
                        null,
                        tint = Color.White
                    )
                }
                Spacer(Modifier.weight(1f))
            }

            SeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                onSeek = onSeek,
                onSeekTo = onSeekTo,
                onTogglePlayPause = togglePlayPause,
                modifier = Modifier.fillMaxWidth(),
                enabled = visible
            )
        }
    }
}

/**
 * The seek bar. Focusable in the controls mode: Left/Right scrub in 10s
 * steps that grow while the key is held; Up/Down fall through so focus
 * returns to the transport row, and Center toggles play/pause. Also
 * tap-to-seek for mouse users ([onSeekTo]). Relative scrub uses [onSeek].
 * [enabled] is false while the overlay is hidden so the invisible bar does
 * not swallow clicks meant to reveal it.
 */
@Composable
private fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val highlight = rememberCardHighlight()
    val horizontalSeekHold = remember { DpadHorizontalSeekHold() }
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnSeekTo by rememberUpdatedState(onSeekTo)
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
                .then(highlight.modifier)
                .focusable(interactionSource = highlight.interactionSource)
                .border(
                    width = if (highlight.highlighted) 1.dp else 0.dp,
                    color = if (highlight.highlighted) {
                        Color.White.copy(alpha = 0.7f)
                    } else {
                        Color.Transparent
                    },
                    shape = RoundedCornerShape(8.dp)
                )
                .onKeyEvent { event ->
                    val now = System.currentTimeMillis()
                    when (event.key) {
                        Key.DirectionLeft -> {
                            horizontalSeekHold.handle(-1, event, now, currentOnSeek)
                        }
                        Key.DirectionRight -> {
                            horizontalSeekHold.handle(1, event, now, currentOnSeek)
                        }
                        Key.DirectionCenter, Key.Enter, Key.Spacebar -> {
                            if (event.type == KeyEventType.KeyDown) {
                                onTogglePlayPause()
                            }
                            true
                        }
                        else -> false
                    }
                }
                .pointerInput(durationMs, enabled) {
                    if (enabled) {
                        detectTapGestures { offset ->
                            if (durationMs > 0 && size.width > 0f) {
                                val targetMs = (offset.x / size.width * durationMs)
                                    .toLong()
                                    .coerceIn(0L, durationMs)
                                currentOnSeekTo(targetMs)
                            }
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
 * scale up on focus and fill with the primary color. A mouse click focuses
 * the button then runs the action. Activates on the Center/Enter KeyDown; one-shot buttons debounce the
 * auto-repeat key-downs (desktop has no repeat count, so a timestamp guards
 * them). [enabled] is false while the overlay is hidden, so the invisible
 * chrome does not swallow clicks meant to reveal it.
 */
@Composable
private fun PlayerButton(
    onClick: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    emphasized: Boolean = false,
    repeatable: Boolean = false,
    onRepeatableSeek: ((holdDurationMs: Long) -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var lastActivationAt by remember { mutableLongStateOf(0L) }
    val activationSeekHold = remember { ActivationSeekHold() }
    val currentRepeatableSeek by rememberUpdatedState(onRepeatableSeek)
    val localFocus = remember { FocusRequester() }
    val focusTarget = focusRequester ?: localFocus
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val showHighlight = isFocused || hovered
    // Keep the tap handler on a stable coroutine while always invoking the
    // latest action (the lambda captures playback state that changes often).
    val currentOnClick by rememberUpdatedState(onClick)
    val scale by animateFloatAsState(
        targetValue = if (showHighlight) 1.15f else 1f,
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
                    showHighlight -> MaterialTheme.colorScheme.primary
                    emphasized -> Color.White.copy(alpha = 0.25f)
                    else -> Color.White.copy(alpha = 0.15f)
                }
            )
            .semantics { contentDescription = description }
            .hoverable(interactionSource = hoverSource)
            .focusRequester(focusTarget)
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
                            activationSeekHold.onKeyDown(System.currentTimeMillis()) { holdMs ->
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
                if (!repeatable) {
                    val now = System.currentTimeMillis()
                    if (now - lastActivationAt < 250) return@onKeyEvent true
                    lastActivationAt = now
                }
                onClick()
                true
            }
            .pointerInput(enabled, focusTarget, repeatable, currentRepeatableSeek) {
                if (enabled) {
                    detectTapGestures {
                        focusTarget.requestFocus()
                        if (repeatable && currentRepeatableSeek != null) {
                            currentRepeatableSeek?.invoke(0L)
                        } else {
                            currentOnClick()
                        }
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
 * highlight. The row itself is the single focus target — Left/Right move
 * the highlight, Center picks the highlighted option and closes, and
 * everything else is consumed so the menu stays modal (ESC reaches the
 * app root's escHandler, which closes the menu).
 */
@Composable
private fun ChoiceMenu(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var highlighted by remember(selectedIndex) {
        mutableIntStateOf(selectedIndex.coerceIn(0, options.lastIndex))
    }
    val menuFocus = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    val bringIntoViewRequesters = remember(options.size) {
        List(options.size) { BringIntoViewRequester() }
    }
    LaunchedEffect(Unit) {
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
                        onSelect(highlighted)
                        true
                    }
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
                    .clickable { onSelect(index) }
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

/** Dimmed overlay while the engine builds or libVLC buffers after a seek. */
@Composable
private fun PlayerLoadingOverlay(
    buffering: Boolean,
    bufferPercent: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (buffering && bufferPercent > 0f) {
                CircularProgressIndicator(
                    progress = { bufferPercent / 100f },
                    modifier = Modifier.size(56.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(56.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = if (buffering) Strings.playerBuffering else Strings.playerLoading,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            if (buffering && bufferPercent > 0f) {
                Text(
                    text = "${bufferPercent.toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

/** Centered playback-failure card with a retry action. */
@Composable
private fun PlayerError(
    kind: EngineEvent.ErrorKind,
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
                EngineEvent.ErrorKind.Decode -> Strings.playerErrorDecode
                EngineEvent.ErrorKind.Network -> Strings.playerErrorNetwork
                EngineEvent.ErrorKind.Source -> Strings.playerError
            },
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 48.dp)
        )
        Button(onClick = onRetry) {
            Text(Strings.retry)
        }
    }
}

/**
 * The no-VLC machine path: the player can't run without the native
 * libvlc, so instead of a cryptic crash the user gets the discovery
 * message (with the install hint), a way back out, and the instant
 * fallback — hand the url to the system player. The card stays on
 * screen after the hand-off; Back remains the way out.
 */
@Composable
internal fun VlcSetupCard(
    message: String,
    url: String,
    onPlayExternally: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 64.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onPlayExternally) {
                    Text(Strings.playExternally)
                }
                Button(onClick = onNavigateBack) {
                    Text(Strings.back)
                }
            }
        }
    }
}

/** Formats a position as m:ss or h:mm:ss (latin digits for timecodes). */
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

private fun speedLabel(speed: Float): String =
    if (speed == speed.toInt().toFloat()) "${speed.toInt()}x" else "${speed}x"

private data class CachedExternalSubtitle(
    val nId: String,
    val label: String,
    val language: String?,
    val file: File,
)

/** VLC track descriptions usually contain the `.srt` file name, not our menu label. */
private fun trackDescribesSubDlId(description: String, nId: String): Boolean {
    val d = description.lowercase()
    val id = nId.lowercase()
    return d.contains(id) || d.contains("$id.srt")
}

// ---- Subtitle customize panel (desktop port of Android's SubtitleSettingsPanel) ----

/** The three edge treatments in display order. */
private val SubtitleEdgeChoices = SubtitleStyle.Edge.entries

/** The line shown in the customize panel's live preview (a Persian sample). */
internal const val SubtitlePreviewSample = "این یک نمونهٔ زیرنویس است."

/**
 * Live preview of the draft [style] over a dark, video-like band. It uses the
 * same [DesktopSubtitleView] a Compose subtitle layer would, so size, weight,
 * color, background, edge and bottom offset can be judged before saving.
 * libVLC still renders the real playback subtitles; this is a sample line.
 */
@Composable
internal fun SubtitlePreview(
    style: SubtitleStyle,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF101014), Color(0xFF1B1B23))
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp)
            )
    ) {
        DesktopSubtitleView(
            cue = SubtitleCue(startMs = 0L, endMs = 1L, text = SubtitlePreviewSample),
            style = style,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Modal editor for the player's subtitle look. Edits a [style] draft via
 * [onChange]; [onSave] persists it (and rebuilds playback) and [onCancel]
 * discards. Keyboard: Up/Down move between rows, Left/Right adjust a slider
 * or move between chips, Enter/Center pick the highlighted chip or a
 * Cancel/Save button. Mouse clicks pick directly. The panel grabs focus so
 * the chrome behind it stays inert while it is open.
 */
@Composable
internal fun SubtitleSettingsPanel(
    style: SubtitleStyle,
    onChange: (SubtitleStyle) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Rows: 0 size, 1 weight, 2 color, 3 background, 4 edge, 5 strength,
    // 6 offset; 7 = Cancel/Save buttons.
    val buttonRow = 7
    var row by remember { mutableIntStateOf(0) }
    var col by remember { mutableIntStateOf(0) }
    val panelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        while (!panelFocus.requestFocus()) delay(50)
    }

    val maxCol: (Int) -> Int = { r ->
        when (r) {
            1 -> 1
            2 -> SubtitleStyle.ColorOptions.lastIndex
            4 -> SubtitleEdgeChoices.lastIndex
            buttonRow -> 1 // Cancel (0) / Save (1)
            else -> 0
        }
    }
    val stepFor: (Int) -> Int = { r -> if (r == 0 || r == 6) 1 else 5 }
    // Rows 0, 3, 5, 6 are sliders (Left/Right scrubs them); the rest are
    // chip rows (Left/Right moves between chips). Row 4 (edge) is chips, so
    // it must NOT be treated as a slider.
    val isSliderRow: (Int) -> Boolean = { it == 0 || it == 3 || it == 5 || it == 6 }
    val adjustSlider: (Int, Int) -> Unit = { r, delta ->
        when (r) {
            0 -> onChange(
                style.copy(
                    textSizeSp = (style.textSizeSp + delta)
                        .coerceIn(SubtitleStyle.MinTextSizeSp, SubtitleStyle.MaxTextSizeSp)
                )
            )
            3 -> onChange(style.copy(backgroundOpacityPercent = (style.backgroundOpacityPercent + delta).coerceIn(0, 100)))
            5 -> onChange(style.copy(edgeStrengthPercent = (style.edgeStrengthPercent + delta).coerceIn(0, 100)))
            6 -> onChange(style.copy(bottomOffsetPercent = (style.bottomOffsetPercent + delta).coerceIn(0, 30)))
        }
    }
    val activate: (Int, Int) -> Unit = { r, c ->
        when (r) {
            1 -> onChange(style.copy(bold = c == 1))
            2 -> onChange(style.copy(colorRgb = SubtitleStyle.ColorOptions[c.coerceIn(0, SubtitleStyle.ColorOptions.lastIndex)]))
            3 -> onChange(style.copy(backgroundOpacityPercent = (style.backgroundOpacityPercent + 25).coerceIn(0, 100)))
            4 -> onChange(style.copy(edge = SubtitleEdgeChoices[c.coerceIn(0, SubtitleEdgeChoices.lastIndex)]))
            5 -> onChange(style.copy(edgeStrengthPercent = (style.edgeStrengthPercent + 25).coerceIn(0, 100)))
            6 -> onChange(style.copy(bottomOffsetPercent = (style.bottomOffsetPercent + 5).coerceIn(0, 30)))
            else -> {}
        }
    }


    Box(
        modifier = modifier
            .width(620.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.92f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(20.dp)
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
                        if (isSliderRow(row)) adjustSlider(row, -stepFor(row))
                        else col = (col - 1).coerceAtLeast(0)
                        true
                    }
                    Key.DirectionRight -> {
                        if (isSliderRow(row)) adjustSlider(row, stepFor(row))
                        else col = (col + 1).coerceAtMost(maxCol(row))
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.Spacebar -> {
                        if (row == buttonRow) {
                            if (col == 0) onCancel() else onSave()
                        } else {
                            activate(row, col)
                        }
                        true
                    }
                    // Backspace is handled by the screen (cancels the panel);
                    // let it through.
                    Key.Backspace -> false
                    else -> true
                }
            }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SubtitlePreview(style = style)
            SubtitleSliderPanelRow(
                label = Strings.playerSubtitleSize,
                fillFraction = (style.textSizeSp - SubtitleStyle.MinTextSizeSp) /
                    (SubtitleStyle.MaxTextSizeSp - SubtitleStyle.MinTextSizeSp),
                valueLabel = "${style.textSizeSp.roundToInt()}sp",
                highlighted = row == 0
            )
            SubtitleChipsPanelRow(
                label = Strings.playerSubtitleWeight,
                options = listOf(Strings.playerSubtitleOptNormal, Strings.playerSubtitleOptBold),
                selectedIndex = if (style.bold) 1 else 0,
                highlightedIndex = if (row == 1) col else -1,
                onPick = { onChange(style.copy(bold = it == 1)) }
            )
            SubtitleChipsPanelRow(
                label = Strings.playerSubtitleColor,
                options = listOf(
                    Strings.playerSubtitleOptWhite,
                    Strings.playerSubtitleOptYellow,
                    Strings.playerSubtitleOptCyan,
                    Strings.playerSubtitleOptGreen,
                    Strings.playerSubtitleOptOrange,
                    Strings.playerSubtitleOptPink,
                    Strings.playerSubtitleOptLightBlue
                ),
                selectedIndex = SubtitleStyle.ColorOptions.indexOf(style.colorRgb).coerceAtLeast(0),
                highlightedIndex = if (row == 2) col else -1,
                onPick = { onChange(style.copy(colorRgb = SubtitleStyle.ColorOptions[it])) }
            )
            SubtitleSliderPanelRow(
                label = Strings.playerSubtitleBackground,
                fillFraction = style.backgroundOpacityPercent / 100f,
                valueLabel = "${style.backgroundOpacityPercent}%",
                highlighted = row == 3
            )
            SubtitleChipsPanelRow(
                label = Strings.playerSubtitleEdge,
                options = listOf(
                    Strings.playerSubtitleOptNone,
                    Strings.playerSubtitleOptShadow,
                    Strings.playerSubtitleOptOutline
                ),
                selectedIndex = SubtitleEdgeChoices.indexOf(style.edge).coerceAtLeast(0),
                highlightedIndex = if (row == 4) col else -1,
                onPick = { onChange(style.copy(edge = SubtitleEdgeChoices[it])) }
            )
            SubtitleSliderPanelRow(
                // Only meaningful for Shadow/Outline; show it regardless.
                label = Strings.playerSubtitleStrength,
                fillFraction = style.edgeStrengthPercent / 100f,
                valueLabel = "${style.edgeStrengthPercent}%",
                highlighted = row == 5
            )
            SubtitleSliderPanelRow(
                label = Strings.playerSubtitleOffset,
                // Offset is 0..30% of height; the bar shows that range.
                fillFraction = style.bottomOffsetPercent / 30f,
                valueLabel = "${style.bottomOffsetPercent}%",
                highlighted = row == 6
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SubtitlePanelChip(
                    label = Strings.playerSubtitleCancel,
                    highlighted = row == buttonRow && col == 0,
                    onClick = onCancel
                )
                SubtitlePanelChip(
                    label = Strings.playerSubtitleSave,
                    highlighted = row == buttonRow && col == 1,
                    onClick = onSave
                )
            }
        }
    }
}

/** One label + horizontally-scrollable chip row of the subtitle panel. */
@Composable
private fun SubtitleChipsPanelRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    highlightedIndex: Int,
    onPick: (Int) -> Unit
) {
    val listState = rememberLazyListState()
    // Keyboard navigation moves the highlight; scroll it into view so the
    // wider rows (the seven colors) can reach the trailing off-screen chips.
    // A LazyRow also scrolls with the mouse wheel / trackpad on desktop.
    LaunchedEffect(highlightedIndex) {
        if (highlightedIndex !in options.indices) return@LaunchedEffect
        val info = listState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == highlightedIndex }
        val fullyVisible = item != null &&
            item.offset >= info.viewportStartOffset &&
            item.offset + item.size <= info.viewportEndOffset
        if (!fullyVisible) listState.animateScrollToItem(highlightedIndex)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.width(110.dp)
        )
        F2mLazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(options) { index, option ->
                val highlighted = index == highlightedIndex
                val current = index == selectedIndex
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                highlighted -> MaterialTheme.colorScheme.primary
                                current -> Color.White.copy(alpha = 0.25f)
                                else -> Color.White.copy(alpha = 0.15f)
                            }
                        )
                        .pointerInput(selectedIndex) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()

                                    if (event.changes.any { it.pressed }) {
                                        onPick(index)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        }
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

/** One slider row of the subtitle panel (scrubbed with Left/Right). */
@Composable
private fun SubtitleSliderPanelRow(
    label: String,
    fillFraction: Float,
    valueLabel: String,
    highlighted: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.width(110.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (highlighted) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f))
            )
        }
        Text(
            text = valueLabel,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            textAlign = TextAlign.End,
            modifier = Modifier.width(44.dp)
        )
    }
}

/** A Cancel/Save chip of the subtitle panel. */
@Composable
private fun SubtitlePanelChip(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlighted) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.15f))
            .pointerInput(label) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.pressed }) {
                            onClick()
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
    }
}
