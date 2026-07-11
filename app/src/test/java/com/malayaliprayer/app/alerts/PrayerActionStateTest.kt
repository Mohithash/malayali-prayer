package com.malayaliprayer.app.alerts

import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.domain.PrayerProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerActionStateTest {
    @Test
    fun markPrayedActionRetainsExistingDailyProgress() {
        val date = LocalDate.of(2026, 7, 10)
        val original = AppState(completedPrayers = mapOf(PrayerProgress.key(date) to setOf(PrayerName.FAJR)))

        val updated = PrayerActionState.markPrayed(original, date, PrayerName.DHUHR)

        assertEquals(setOf(PrayerName.FAJR, PrayerName.DHUHR), updated.completedPrayers[PrayerProgress.key(date)])
        assertTrue(PrayerName.SUNRISE !in updated.completedPrayers[PrayerProgress.key(date)].orEmpty())
    }
}
