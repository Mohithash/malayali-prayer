package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.PrayerTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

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

    @Test
    fun elapsedUncompletedPrayersAreRecordedAsMissedAndCompletionClearsThem() {
        val zone = ZoneId.of("Asia/Kolkata")
        val date = LocalDate.of(2026, 7, 10)
        val daily = DailyPrayerTimes(
            listOf(
                PrayerTime(PrayerName.FAJR, date.atTime(5, 0).atZone(zone)),
                PrayerTime(PrayerName.SUNRISE, date.atTime(6, 15).atZone(zone)),
                PrayerTime(PrayerName.DHUHR, date.atTime(12, 30).atZone(zone)),
                PrayerTime(PrayerName.ASR, date.atTime(15, 45).atZone(zone))
            )
        )

        val missed = PrayerProgress.reconcileMissed(
            existing = setOf(PrayerName.DHUHR),
            daily = daily,
            now = date.atTime(13, 0).atZone(zone),
            completed = setOf(PrayerName.DHUHR)
        )

        assertEquals(setOf(PrayerName.FAJR), missed)
    }

    @Test
    fun markingLaterPrayerDoesNotOverwriteEarlierCompletionAfterReconcile() {
        val zone = ZoneId.of("Asia/Kolkata")
        val date = LocalDate.of(2026, 7, 10)
        val daily = DailyPrayerTimes(
            listOf(
                PrayerTime(PrayerName.FAJR, date.atTime(5, 0).atZone(zone)),
                PrayerTime(PrayerName.SUNRISE, date.atTime(6, 15).atZone(zone)),
                PrayerTime(PrayerName.DHUHR, date.atTime(12, 30).atZone(zone)),
                PrayerTime(PrayerName.ASR, date.atTime(15, 45).atZone(zone)),
                PrayerTime(PrayerName.MAGHRIB, date.atTime(18, 45).atZone(zone)),
                PrayerTime(PrayerName.ISHA, date.atTime(20, 0).atZone(zone))
            )
        )

        var state = AppState(selectedLocationId = "kochi")
        state = PrayerProgress.markCompleted(state, date, PrayerName.FAJR)
        state = PrayerProgress.markCompleted(state, date, PrayerName.DHUHR)
        state = PrayerProgress.reconcileState(
            state = state,
            date = date,
            daily = daily,
            now = date.atTime(13, 0).atZone(zone)
        )

        val restored = state.copy(
            completedPrayers = state.completedPrayers.toMap(),
            missedPrayers = state.missedPrayers.toMap()
        )
        val day = PrayerProgress.dayState(restored, date)

        assertEquals(setOf(PrayerName.FAJR, PrayerName.DHUHR), day.completed)
        assertFalse(PrayerName.FAJR in day.missed)
    }

    @Test
    fun completedPrayerClearsMissedAndMigratesLegacyKey() {
        val date = LocalDate.of(2026, 7, 10)
        val legacyKey = PrayerProgress.legacyKey("kochi", date)
        val state = AppState(
            selectedLocationId = "kochi",
            completedPrayers = mapOf(legacyKey to setOf(PrayerName.DHUHR)),
            missedPrayers = mapOf(legacyKey to setOf(PrayerName.FAJR))
        )

        val updated = PrayerProgress.markCompleted(state, date, PrayerName.FAJR)
        val canonical = PrayerProgress.key(date)

        assertEquals(
            setOf(PrayerName.FAJR, PrayerName.DHUHR),
            updated.completedPrayers[canonical]
        )
        assertEquals(emptySet<PrayerName>(), updated.missedPrayers[canonical].orEmpty())
        assertFalse(updated.completedPrayers.containsKey(legacyKey))
        assertFalse(updated.missedPrayers.containsKey(legacyKey))
    }
}
