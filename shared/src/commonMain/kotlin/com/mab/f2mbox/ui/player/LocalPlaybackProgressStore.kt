package com.mab.f2mbox.ui.player

import androidx.compose.runtime.staticCompositionLocalOf
import com.mab.f2mbox.data.PlaybackProgress
import com.mab.f2mbox.storage.PlaybackProgressHistory
import com.mab.f2mbox.storage.PlaybackProgressStorage

class PlaybackProgressStore(
    private val storage: PlaybackProgressStorage,
) {
    fun load(contentKey: String): PlaybackProgress? =
        PlaybackProgressHistory.load(storage, contentKey)

    fun save(progress: PlaybackProgress) =
        PlaybackProgressHistory.save(storage, progress)

    fun clear(contentKey: String) =
        PlaybackProgressHistory.clear(storage, contentKey)
}

val LocalPlaybackProgressStore = staticCompositionLocalOf<PlaybackProgressStore> {
    error("LocalPlaybackProgressStore not provided")
}

val LocalPlaybackResumeStrings = staticCompositionLocalOf {
    DefaultPlaybackResumeStrings
}