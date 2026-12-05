package com.mab.f2mbox.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class PlaybackProgress(
    @JsonNames("contentKey", "videoUrl")
    val contentKey: String,
    val positionMs: Long,
    val durationMs: Long = 0L,
    val updatedAt: Long = 0L,
)