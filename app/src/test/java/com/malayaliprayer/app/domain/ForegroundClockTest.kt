package com.malayaliprayer.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ForegroundClockTest {
    @Test
    fun delayAlignsToNextWallClockSecond() {
        assertEquals(1_000L, ForegroundClock.nextDelayMillis(10_000L))
        assertEquals(999L, ForegroundClock.nextDelayMillis(10_001L))
        assertEquals(1L, ForegroundClock.nextDelayMillis(10_999L))
    }

    @Test
    fun delayHandlesNegativeEpochValues() {
        assertEquals(1L, ForegroundClock.nextDelayMillis(-1L))
    }
}
