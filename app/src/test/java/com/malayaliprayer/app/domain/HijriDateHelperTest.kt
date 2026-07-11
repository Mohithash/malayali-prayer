package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.HijriStatus
import com.malayaliprayer.app.data.HijriDate
import com.malayaliprayer.app.data.KeralaHijriOverride
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HijriDateHelperTest {
    @Test
    fun ramadanStart2026IsNearKnownCivilDate() {
        val hijri = HijriDateHelper.fromGregorian(LocalDate.of(2026, 2, 18))

        assertEquals(9, hijri.month)
        assertTrue(hijri.day in 1..3)
        assertEquals(HijriStatus.ESTIMATED, hijri.status)
    }

    @Test
    fun importantDatesHaveGregorianDatesForCurrentHijriYear() {
        val hijri = HijriDateHelper.fromGregorian(LocalDate.of(2026, 7, 4))
        val dates = ImportantDates.withGregorianForYear(hijri)

        assertEquals(10, dates.size)
        assertTrue(dates.all { it.gregorianDate.year in 2025..2027 })
    }

    @Test
    fun nextImportantDateSkipsPastMuharramEvents() {
        val today = HijriDateHelper.toGregorian(HijriDate(1447, 1, 11))

        val next = ImportantDates.nextUpcoming(today)

        assertEquals("Mawlid", next.date.titleEn)
        assertEquals(3, next.date.month)
        assertEquals(12, next.date.day)
        assertTrue(!next.gregorianDate.isBefore(today))
    }

    @Test
    fun nextImportantDateIncludesAnEventThatIsToday() {
        val today = HijriDateHelper.toGregorian(HijriDate(1447, 9, 1))

        val next = ImportantDates.nextUpcoming(today)

        assertEquals("Ramadan Begins", next.date.titleEn)
        assertEquals(today, next.gregorianDate)
    }

    @Test
    fun nextImportantDateDoesNotReturnPastMuharramFirstOnMuharramSecond() {
        val today = HijriDateHelper.toGregorian(HijriDate(1448, 1, 2))

        val next = ImportantDates.nextUpcoming(today)

        assertEquals("Ashura", next.date.titleEn)
        assertEquals(1, next.date.month)
        assertEquals(10, next.date.day)
    }

    @Test
    fun nextImportantDateIncludesIslamicNewYearWhenItIsToday() {
        val today = HijriDateHelper.toGregorian(HijriDate(1448, 1, 1))

        val next = ImportantDates.nextUpcoming(today)

        assertEquals("Islamic New Year", next.date.titleEn)
        assertEquals(today, next.gregorianDate)
    }

    @Test
    fun nextImportantDateUsesRajabThenRamadanOrder() {
        val rajabToday = HijriDateHelper.toGregorian(HijriDate(1447, 7, 10))
        val ramadanToday = HijriDateHelper.toGregorian(HijriDate(1447, 9, 2))

        assertEquals("Isra and Miraj", ImportantDates.nextUpcoming(rajabToday).date.titleEn)
        assertEquals("Laylat al-Qadr", ImportantDates.nextUpcoming(ramadanToday).date.titleEn)
    }

    @Test
    fun nextImportantDateRollsIntoTheNextHijriYear() {
        val today = HijriDateHelper.toGregorian(HijriDate(1447, 12, 11))

        val next = ImportantDates.nextUpcoming(today)

        assertEquals("Islamic New Year", next.date.titleEn)
        assertTrue(next.gregorianDate.isAfter(today))
        assertEquals(HijriDateHelper.toGregorian(HijriDate(1448, 1, 1)), next.gregorianDate)
    }

    @Test
    fun nextImportantDateRetainsConfirmedKeralaMonthStatus() {
        val today = LocalDate.of(2026, 2, 18)
        val overrides = listOf(
            KeralaHijriOverride(
                hijriYear = 1447,
                hijriMonth = 9,
                gregorianStart = today,
                sourceLabel = "Unit-test Kerala Ramadan confirmation",
                status = HijriStatus.CONFIRMED
            )
        )

        val next = ImportantDates.nextUpcoming(today, overrides = overrides)

        assertEquals("Ramadan Begins", next.date.titleEn)
        assertEquals(today, next.gregorianDate)
        assertEquals(HijriStatus.CONFIRMED, next.status)
    }

    @Test
    fun keralaOverrideWinsWhenDateFallsInsideBundledMonthRange() {
        val overrides = listOf(
            KeralaMonthStart(
                hijriYear = 1448,
                hijriMonth = 9,
                gregorianStart = LocalDate.of(2027, 2, 8),
                sourceLabel = "Unit-test Kerala source"
            )
        )

        val hijri = HijriDateHelper.fromGregorian(LocalDate.of(2027, 2, 10), overrides = overrides)

        assertEquals(1448, hijri.year)
        assertEquals(9, hijri.month)
        assertEquals(3, hijri.day)
        assertEquals(HijriStatus.CONFIRMED, hijri.status)
        assertEquals("Unit-test Kerala source", hijri.sourceLabel)
    }

    @Test
    fun manualAdjustmentIsCappedToTwoDays() {
        val base = HijriDateHelper.fromGregorian(LocalDate.of(2026, 7, 4), manualAdjustmentDays = 0)
        val capped = HijriDateHelper.fromGregorian(LocalDate.of(2026, 7, 4), manualAdjustmentDays = 5)
        val plusTwo = HijriDateHelper.fromGregorian(LocalDate.of(2026, 7, 4), manualAdjustmentDays = 2)

        assertEquals(plusTwo.month, capped.month)
        assertEquals(plusTwo.day, capped.day)
        assertTrue(capped.day != base.day || capped.month != base.month)
    }

    @Test
    fun parsesImportedKeralaHijriOverrides() {
        val raw = """
            {
              "source": "Kerala manual test",
              "overrides": [
                {"hijriYear":1448,"hijriMonth":9,"gregorianStart":"2027-02-08","sourceLabel":"Local notice"}
              ]
            }
        """.trimIndent()

        val result = KeralaHijriImport.parse(raw)
        val hijri = HijriDateHelper.fromGregorianWithKeralaOverrides(
            LocalDate.of(2027, 2, 9),
            importedOverrides = result.overrides
        )

        assertEquals("Kerala manual test", result.sourceLabel)
        assertEquals(1448, hijri.year)
        assertEquals(9, hijri.month)
        assertEquals(2, hijri.day)
        assertEquals("Local notice", hijri.sourceLabel)
    }

    @Test
    fun invalidHijriImportFailsClearly() {
        val error = runCatching {
            KeralaHijriImport.parse("""{"overrides":[{"hijriYear":1448,"hijriMonth":13,"gregorianStart":"2027-02-08"}]}""")
        }.exceptionOrNull()

        assertTrue(error?.message?.contains("Invalid Hijri month") == true)
    }
}
