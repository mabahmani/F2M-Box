package com.mab.f2mbox.storage

import com.mab.f2mbox.data.PlaybackProgress

interface PlaybackProgressStorage {
    fun loadAll(): List<PlaybackProgress>
    fun saveAll(items: List<PlaybackProgress>)
}