package com.mab.f2mbox.ui.player

import androidx.compose.runtime.Stable
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type

/** Default one-tap D-pad seek step. */
const val DpadSeekBaseStepMs = 10_000L

/** How long the user must hold Left/Right before the seek step bumps up. */
private const val HoldTierMs = 800L

/** Highest tier multiplier (6× base → 60s with a 10s base step). */
private const val MaxHoldTier = 5

/**
 * Seek distance for one repeat tick while Left or Right is held.
 * Starts at [baseStepMs] and increases by one base step per [HoldTierMs].
 */
fun dpadSeekDeltaForHold(
    holdDurationMs: Long,
    baseStepMs: Long = DpadSeekBaseStepMs,
): Long {
    val tier = (holdDurationMs / HoldTierMs).toInt().coerceIn(0, MaxHoldTier)
    return baseStepMs * (tier + 1)
}

/**
 * Tracks how long a horizontal D-pad key has been held so repeated
 * [KeyEventType.KeyDown] ticks can use [dpadSeekDeltaForHold].
 */
@Stable
class DpadHorizontalSeekHold {
    private var directionSign: Int = 0
    private var startedAtMs: Long = 0L

    fun reset() {
        directionSign = 0
        startedAtMs = 0L
    }

    /**
     * @param directionSign `-1` for Left, `1` for Right
     * @param onSeekDelta Invoked with a signed delta in milliseconds on each KeyDown
     * @return Whether the key event was consumed
     */
    fun handle(
        directionSign: Int,
        event: KeyEvent,
        nowMs: Long,
        onSeekDelta: (Long) -> Unit,
    ): Boolean {
        when (event.type) {
            KeyEventType.KeyDown -> {
                if (this.directionSign != directionSign) {
                    this.directionSign = directionSign
                    startedAtMs = nowMs
                }
                val delta = dpadSeekDeltaForHold(nowMs - startedAtMs)
                onSeekDelta(directionSign.toLong() * delta)
                return true
            }
            KeyEventType.KeyUp -> {
                if (this.directionSign == directionSign) {
                    reset()
                }
                return true
            }
            else -> return false
        }
    }
}

/**
 * Tracks how long Center/Enter has been held on a skip button. Reset on KeyUp.
 */
@Stable
class ActivationSeekHold {
    private var startedAtMs: Long = 0L

    fun reset() {
        startedAtMs = 0L
    }

    /**
     * @param onHoldTick Invoked with how long Center has been held, in ms
     */
    fun onKeyDown(nowMs: Long, onHoldTick: (holdDurationMs: Long) -> Unit) {
        if (startedAtMs == 0L) {
            startedAtMs = nowMs
        }
        onHoldTick(nowMs - startedAtMs)
    }
}