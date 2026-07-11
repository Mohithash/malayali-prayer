package com.malayaliprayer.app.domain

object ForegroundClock {
    const val TICK_MILLIS: Long = 1_000L

    fun nextDelayMillis(epochMillis: Long): Long {
        val remainder = Math.floorMod(epochMillis, TICK_MILLIS)
        return if (remainder == 0L) TICK_MILLIS else TICK_MILLIS - remainder
    }
}
