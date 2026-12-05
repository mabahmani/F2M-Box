package com.mab.f2mbox.desktop.platform

import com.mab.f2mbox.data.PlaybackProgress
import com.mab.f2mbox.storage.PlaybackProgressCodec
import com.mab.f2mbox.storage.PlaybackProgressStorage
import java.nio.file.Files
import java.nio.file.Path

class DesktopPlaybackProgressStorage(private val file: Path) : PlaybackProgressStorage {

    override fun loadAll(): List<PlaybackProgress> {
        if (!Files.exists(file)) return emptyList()
        return try {
            PlaybackProgressCodec.decode(Files.readString(file))
        } catch (_: Exception) {
            emptyList()
        }
    }

    override fun saveAll(items: List<PlaybackProgress>) {
        file.parent?.let { Files.createDirectories(it) }
        Files.writeString(file, PlaybackProgressCodec.encode(items))
    }
}