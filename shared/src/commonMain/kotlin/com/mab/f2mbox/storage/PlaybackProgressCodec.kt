package com.mab.f2mbox.storage

import com.mab.f2mbox.data.PlaybackProgress
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

object PlaybackProgressCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val serializer = ListSerializer(PlaybackProgress.serializer())

    fun encode(items: List<PlaybackProgress>): String = json.encodeToString(serializer, items)

    fun decode(text: String?): List<PlaybackProgress> =
        if (text.isNullOrBlank()) {
            emptyList()
        } else {
            try {
                json.decodeFromString(serializer, text)
            } catch (_: Exception) {
                emptyList()
            }
        }
}