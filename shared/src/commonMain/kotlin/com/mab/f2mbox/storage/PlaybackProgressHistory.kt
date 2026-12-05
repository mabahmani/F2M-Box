package com.mab.f2mbox.storage

import com.mab.f2mbox.data.PlaybackProgress

/**
 * Saved in-player positions keyed by stream url. Newest updates stay at the
 * front; the list is capped on read and save.
 */
object PlaybackProgressHistory {

    /** Same cap as [WatchedHistory] — only the most recently touched videos. */
    const val MAX_ITEMS = 24

    fun load(storage: PlaybackProgressStorage, contentKey: String): PlaybackProgress? =
        compactIfNeeded(storage).firstOrNull { it.contentKey == contentKey }

    fun save(storage: PlaybackProgressStorage, progress: PlaybackProgress) {
        val current = storage.loadAll().toMutableList()
        current.removeAll { it.contentKey == progress.contentKey }
        current.add(0, progress.copy(updatedAt = System.currentTimeMillis()))
        storage.saveAll(prune(current))
    }

    fun clear(storage: PlaybackProgressStorage, contentKey: String) {
        val next = storage.loadAll().filterNot { it.contentKey == contentKey }
        storage.saveAll(prune(next))
    }

    internal fun prune(items: List<PlaybackProgress>): List<PlaybackProgress> =
        items
            .sortedByDescending { it.updatedAt }
            .take(MAX_ITEMS)

    private fun compactIfNeeded(storage: PlaybackProgressStorage): List<PlaybackProgress> {
        val raw = storage.loadAll()
        if (raw.isEmpty()) return raw
        val pruned = prune(raw)
        if (pruned != raw) {
            storage.saveAll(pruned)
        }
        return pruned
    }
}