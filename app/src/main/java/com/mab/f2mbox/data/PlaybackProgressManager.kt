package com.mab.f2mbox.data

import android.content.Context
import androidx.core.content.edit
import com.mab.f2mbox.storage.PlaybackProgressCodec
import com.mab.f2mbox.storage.PlaybackProgressStorage
import com.mab.f2mbox.ui.player.PlaybackProgressStore

object PlaybackProgressManager {

    fun store(context: Context): PlaybackProgressStore =
        PlaybackProgressStore(AndroidPlaybackProgressStorage(context))
}

class AndroidPlaybackProgressStorage(context: Context) : PlaybackProgressStorage {

    private val prefs =
        context.getSharedPreferences("f2mbox_watched_prefs", Context.MODE_PRIVATE)

    override fun loadAll(): List<PlaybackProgress> =
        PlaybackProgressCodec.decode(prefs.getString("playback_progress", null))

    override fun saveAll(items: List<PlaybackProgress>) {
        prefs.edit { putString("playback_progress", PlaybackProgressCodec.encode(items)) }
    }
}