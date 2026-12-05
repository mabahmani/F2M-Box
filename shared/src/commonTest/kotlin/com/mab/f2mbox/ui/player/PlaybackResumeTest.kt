package com.mab.f2mbox.ui.player

import com.mab.f2mbox.data.PlaybackProgress
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaybackResumeTest {

    @Test
    fun skipsResumeNearStart() {
        assertFalse(
            shouldOfferResume(
                PlaybackProgress(contentKey = "u", positionMs = 10_000, durationMs = 3_600_000),
            ),
        )
    }

    @Test
    fun offersResumeMidVideo() {
        assertTrue(
            shouldOfferResume(
                PlaybackProgress(contentKey = "u", positionMs = 600_000, durationMs = 3_600_000),
            ),
        )
    }

    @Test
    fun skipsResumeNearEnd() {
        assertFalse(
            shouldOfferResume(
                PlaybackProgress(contentKey = "u", positionMs = 3_500_000, durationMs = 3_600_000),
            ),
        )
    }
}