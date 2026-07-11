package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerDetailsGuideTest {
    @Test
    fun fajrContentKeepsLocalSunnahAndDhikrOnly() {
        val content = PrayerDetailsGuide.content(PrayerName.FAJR, CalculationMethod.SHAFI)

        val sunnah = content.sections.first { it.id == "sunnah" }
        val afterPrayer = content.sections.first { it.id == "after-prayer" }

        assertEquals("sunnah-before-main", sunnah.items.single().id)
        assertTrue(afterPrayer.items.any { it.id == "dhikr-subhanallah" && it.badge == "33" })
        assertTrue(afterPrayer.items.any { it.id == "dhikr-allahu-akbar" && it.badge == "34" })
        assertEquals(listOf("sunnah", "after-prayer"), content.sections.map { it.id })
    }

    @Test
    fun dhuhrContentRespectsMethodSpecificSupportingCopy() {
        val shafi = PrayerDetailsGuide.content(PrayerName.DHUHR, CalculationMethod.SHAFI)
        val salafi = PrayerDetailsGuide.content(PrayerName.DHUHR, CalculationMethod.SALAFI)

        val shafiSupport = shafi.sections.first { it.id == "sunnah" }.items.first().supporting?.en
        val salafiSupport = salafi.sections.first { it.id == "sunnah" }.items.first().supporting?.en

        assertTrue(shafiSupport.orEmpty().contains("Many keep 4 before"))
        assertTrue(salafiSupport.orEmpty().contains("Both 2 and 4 before"))
    }

    @Test
    fun togglingPrayerDetailsChecklistPersistsPerPrayerAndDate() {
        val date = LocalDate.of(2026, 7, 11)
        val key = PrayerDetailsGuide.checklistKey(date, PrayerName.ISHA)
        val initial = AppState(
            completedPrayers = mapOf(date.toString() to setOf(PrayerName.ISHA))
        )

        val checked = PrayerDetailsGuide.toggleItem(initial, date, PrayerName.ISHA, "sunnah-witr")
        val unchecked = PrayerDetailsGuide.toggleItem(checked, date, PrayerName.ISHA, "sunnah-witr")

        assertEquals(setOf("sunnah-witr"), checked.prayerDetailsChecks[key])
        assertEquals(initial.completedPrayers, checked.completedPrayers)
        assertFalse(unchecked.prayerDetailsChecks.containsKey(key))
        assertTrue(PrayerName.ISHA in unchecked.completedPrayers[date.toString()].orEmpty())
    }
}
