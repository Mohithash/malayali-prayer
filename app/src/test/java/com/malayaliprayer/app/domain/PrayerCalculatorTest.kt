package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.LocationProfile
import com.malayaliprayer.app.data.PrayerName
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PrayerCalculatorTest {
    @Test
    fun prayerTimesAreInExpectedOrderForKozhikode() {
        val location = LocationProfile("kozhikode", "Kozhikode", 11.2588, 75.7804)
        val times = PrayerCalculator.calculate(LocalDate.of(2026, 7, 4), location, CalculationMethod.SHAFI)
        val order = listOf(
            PrayerName.FAJR,
            PrayerName.SUNRISE,
            PrayerName.DHUHR,
            PrayerName.ASR,
            PrayerName.MAGHRIB,
            PrayerName.ISHA
        ).map { times[it]!!.time }

        assertTrue(order.zipWithNext().all { (first, second) -> first.isBefore(second) })
    }

    @Test
    fun hanafiAsrIsLaterThanShafiAsr() {
        val location = LocationProfile("kochi", "Kochi", 9.9312, 76.2673)
        val date = LocalDate.of(2026, 7, 4)

        val shafi = PrayerCalculator.calculate(date, location, CalculationMethod.SHAFI)[PrayerName.ASR]!!.time
        val hanafi = PrayerCalculator.calculate(date, location, CalculationMethod.HANAFI)[PrayerName.ASR]!!.time

        assertTrue(hanafi.isAfter(shafi))
    }

    @Test
    fun correctionOffsetsMovePrayerTimesButNeverSunrise() {
        val location = LocationProfile("test", "Test", 9.93, 76.27)
        val date = LocalDate.of(2026, 7, 4)
        val baseline = PrayerCalculator.calculate(date, location, CalculationMethod.SHAFI)
        val adjusted = PrayerCalculator.calculate(
            date,
            location,
            CalculationMethod.SHAFI,
            mapOf(PrayerName.FAJR to 7, PrayerName.MAGHRIB to -4, PrayerName.SUNRISE to 10)
        )

        assertEquals(7, java.time.Duration.between(baseline[PrayerName.FAJR]!!.time, adjusted[PrayerName.FAJR]!!.time).toMinutes())
        assertEquals(-4, java.time.Duration.between(baseline[PrayerName.MAGHRIB]!!.time, adjusted[PrayerName.MAGHRIB]!!.time).toMinutes())
        assertEquals(baseline[PrayerName.SUNRISE]!!.time, adjusted[PrayerName.SUNRISE]!!.time)
    }
}
