package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerInsightsTest {
    @Test
    fun detectsImprovingTrendAndTopMissedPrayer() {
        val today = LocalDate.of(2026, 7, 11)
        val state = AppState(
            completedPrayers = buildMap {
                for (offset in 0..13) {
                    val date = today.minusDays(offset.toLong()).toString()
                    put(date, if (offset < 7) setOf(PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB) else setOf(PrayerName.DHUHR))
                }
            },
            missedPrayers = buildMap {
                for (offset in 0..6) {
                    put(today.minusDays(offset.toLong()).toString(), setOf(PrayerName.ISHA))
                }
                for (offset in 7..13) {
                    put(today.minusDays(offset.toLong()).toString(), setOf(PrayerName.FAJR, PrayerName.ISHA, PrayerName.MAGHRIB))
                }
            }
        )

        val insights = PrayerInsightsEngine.build(state, today)

        assertEquals(MissedTrend.IMPROVING, insights.missedTrend)
        assertEquals(PrayerName.ISHA, insights.missedBreakdown.first().first)
        assertTrue(insights.suggestion.en.isNotBlank())
    }

    @Test
    fun perfectWeekReturnsEncouragingSuggestion() {
        val today = LocalDate.of(2026, 7, 11)
        val state = AppState(
            completedPrayers = buildMap {
                for (offset in 0..6) {
                    put(today.minusDays(offset.toLong()).toString(), PrayerProgress.trackablePrayers.toSet())
                }
            }
        )

        val insights = PrayerInsightsEngine.build(state, today)

        assertEquals(35, insights.weekly.completedCount)
        assertTrue(insights.suggestion.en.contains("strong week"))
    }
}
