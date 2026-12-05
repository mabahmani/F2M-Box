package com.mab.f2mbox.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mab.f2mbox.data.PlaybackProgress
import com.mab.f2mbox.ui.common.F2mButton
import com.mab.f2mbox.ui.common.RequestInitialFocusOnEnter
import java.util.Locale

/** Do not offer resume below this position. */
const val PlaybackResumeMinPositionMs = 30_000L

/** Treat this close to the end as finished. */
const val PlaybackResumeEndSlackMs = 60_000L

const val PlaybackResumeEndFraction = 0.92f

data class PlaybackResumeStrings(
    val title: String,
    val continueLabel: String,
    val startOverLabel: String,
    val message: (resumeTime: String) -> String,
)

object PlaybackResumeText {
    const val title = "Continue watching?\u200E"
    const val continueLabel = "Continue"
    const val startOverLabel = "Start over"
    fun message(resumeTime: String) = "You stopped at $resumeTime"
}

val DefaultPlaybackResumeStrings = PlaybackResumeStrings(
    title = PlaybackResumeText.title,
    continueLabel = PlaybackResumeText.continueLabel,
    startOverLabel = PlaybackResumeText.startOverLabel,
    message = PlaybackResumeText::message,
)

fun shouldOfferResume(progress: PlaybackProgress): Boolean {
    val positionMs = progress.positionMs
    if (positionMs < PlaybackResumeMinPositionMs) return false
    val durationMs = progress.durationMs
    if (durationMs > 0) {
        if (positionMs >= durationMs - PlaybackResumeEndSlackMs) return false
        if (positionMs.toFloat() / durationMs >= PlaybackResumeEndFraction) return false
    }
    return true
}

/** Formats a resume timestamp as m:ss or h:mm:ss (LTR digits). */
fun formatPlaybackResumeTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

@Composable
fun PlaybackResumePrompt(
    savedPositionMs: Long,
    strings: PlaybackResumeStrings,
    onContinue: () -> Unit,
    onStartOver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val continueFocus = remember { FocusRequester() }
    val resumeTime = formatPlaybackResumeTime(savedPositionMs)
    RequestInitialFocusOnEnter { continueFocus.requestFocus() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(
                    text = strings.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = strings.message(resumeTime),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    F2mButton(
                        onClick = onContinue,
                        modifier = Modifier.focusRequester(continueFocus),
                    ) {
                        Text(strings.continueLabel)
                    }
                    F2mButton(onClick = onStartOver) {
                        Text(strings.startOverLabel)
                    }
                }
            }
        }
    }
}