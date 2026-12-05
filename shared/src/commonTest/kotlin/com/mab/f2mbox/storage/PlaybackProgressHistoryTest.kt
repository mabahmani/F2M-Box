package com.mab.f2mbox.storage

import com.mab.f2mbox.data.PlaybackProgress
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackProgressHistoryTest {

    private class FakeStorage : PlaybackProgressStorage {
        var items: List<PlaybackProgress> = emptyList()
        override fun loadAll(): List<PlaybackProgress> = items
        override fun saveAll(items: List<PlaybackProgress>) {
            this.items = items
        }
    }

    @Test
    fun saveKeepsNewestAndCapsCount() {
        val storage = FakeStorage()
        val lastIndex = PlaybackProgressHistory.MAX_ITEMS + 4
        repeat(lastIndex + 1) { i ->
            PlaybackProgressHistory.save(
                storage,
                PlaybackProgress(contentKey = "u$i", positionMs = 60_000),
            )
        }
        assertEquals(PlaybackProgressHistory.MAX_ITEMS, storage.items.size)
        assertEquals("u$lastIndex", storage.items.first().contentKey)
    }

    @Test
    fun loadCompactsWhenOverLimitOnDisk() {
        val storage = FakeStorage()
        val now = 10_000L
        storage.items = (0 until 30).map { i ->
            PlaybackProgress(
                contentKey = "u$i",
                positionMs = 60_000,
                updatedAt = now - i,
            )
        }
        val loaded = PlaybackProgressHistory.load(storage, "u0")
        assertEquals(60_000L, loaded?.positionMs)
        assertEquals(PlaybackProgressHistory.MAX_ITEMS, storage.items.size)
        assertEquals("u0", storage.items.first().contentKey)
    }

    @Test
    fun pruneDropsOverLimitByUpdatedAt() {
        val now = 10_000L
        val items = (0 until 30).map { i ->
            PlaybackProgress(
                contentKey = "u$i",
                positionMs = 1,
                updatedAt = now - i,
            )
        }
        val pruned = PlaybackProgressHistory.prune(items)
        assertEquals(PlaybackProgressHistory.MAX_ITEMS, pruned.size)
        assertEquals("u0", pruned.first().contentKey)
    }
}