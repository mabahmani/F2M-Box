package com.mab.f2mbox.ui.player

import kotlin.test.Test
import kotlin.test.assertEquals

class DpadSeekStepsTest {

    @Test
    fun holdStartsAtBaseStep() {
        assertEquals(10_000L, dpadSeekDeltaForHold(0))
        assertEquals(10_000L, dpadSeekDeltaForHold(799))
    }

    @Test
    fun holdStepsUpByTier() {
        assertEquals(20_000L, dpadSeekDeltaForHold(800))
        assertEquals(30_000L, dpadSeekDeltaForHold(1_600))
        assertEquals(60_000L, dpadSeekDeltaForHold(4_000))
    }

    @Test
    fun holdCapsAtMaxTier() {
        assertEquals(60_000L, dpadSeekDeltaForHold(10_000))
    }
}