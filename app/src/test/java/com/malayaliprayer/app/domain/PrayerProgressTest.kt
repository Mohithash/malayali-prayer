package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerProgressTest {
    @Test
    fun keyUsesDateOnly() {
        assertEquals("2026-07-10", PrayerProgress.key(LocalDate.of(2026, 7, 10)))
    }

    @Test
    fun toggleIgnoresSunriseAndPersistsPrayerToggles() {
        val afterFajr = PrayerProgress.toggle(emptySet(), PrayerName.FAJR)
        assertTrue(PrayerName.FAJR in afterFajr)

        val afterSunrise = PrayerProgress.toggle(afterFajr, PrayerName.SUNRISE)
        assertEquals(afterFajr, afterSunrise)

        val afterSecondFajr = PrayerProgress.toggle(afterSunrise, PrayerName.FAJR)
        assertFalse(PrayerName.FAJR in afterSecondFajr)
    }

    @Test
    fun ratioExcludesSunrise() {
        val completed = setOf(PrayerName.FAJR, PrayerName.SUNRISE, PrayerName.DHUHR)
        assertEquals(2 / 5f, PrayerProgress.ratio(completed), 0.0001f)
    }

    @Test
    fun summaryUsesDateOnlyKeysAndExcludesSunrise() {
        val today = LocalDate.of(2026, 7, 10)
        val completed = mapOf(
            "2026-07-10" to setOf(PrayerName.FAJR, PrayerName.SUNRISE, PrayerName.ISHA),
            "2026-07-09" to setOf(PrayerName.DHUHR)
        )

        val summary = PrayerProgress.summary(completed, today, 2)
        val days = PrayerProgress.daysEndingOn(completed, today, 2)

        assertEquals(3, summary.completedCount)
        assertEquals(10, summary.possibleCount)
        assertEquals(2, days.first().completedCount)
    }
}
