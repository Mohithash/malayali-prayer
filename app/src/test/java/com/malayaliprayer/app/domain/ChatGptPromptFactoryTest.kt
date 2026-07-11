package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.IqamaProfile
import com.malayaliprayer.app.data.IqamaProfileType
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.data.LocationProfile
import com.malayaliprayer.app.data.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ChatGptPromptFactoryTest {
    @Test
    fun prayerDetailsActionsIncludeImamReminderAndNoCoordinates() {
        val location = LocationProfile("kochi", "Ernakulam / Kochi", 9.9312, 76.2673)
        val prayer = PrayerCalculator.calculate(
            date = LocalDate.of(2026, 7, 11),
            location = location,
            method = CalculationMethod.SHAFI,
            correctionMinutes = emptyMap<PrayerName, Int>()
        )[PrayerName.DHUHR]!!

        val actions = ChatGptPromptFactory.prayerDetailsActions(
            prayer = prayer,
            method = CalculationMethod.SHAFI,
            lang = Language.EN
        )

        assertEquals(4, actions.size)
        assertTrue(actions[0].prompt.contains("local imam", ignoreCase = true))
        assertTrue(actions[1].prompt.contains("local imam", ignoreCase = true))
        assertTrue(actions[3].prompt.contains("madhhab context", ignoreCase = true))
        assertFalse(actions.joinToString("\n") { it.prompt }.contains("9.9312"))
        assertFalse(actions.joinToString("\n") { it.prompt }.contains("76.2673"))
    }

    @Test
    fun ramadanPlanActionUsesTimingSummaryOnly() {
        val location = LocationProfile("kochi", "Ernakulam / Kochi", 9.9312, 76.2673)
        val daily = PrayerCalculator.calculate(
            date = LocalDate.of(2026, 7, 11),
            location = location,
            method = CalculationMethod.SHAFI,
            correctionMinutes = emptyMap<PrayerName, Int>()
        )
        val profile = IqamaProfile(
            id = "ramadan",
            name = "Ramadan",
            type = IqamaProfileType.RAMADAN,
            offsetsMinutes = emptyMap<PrayerName, Int>(),
            taraweehOffsetMinutes = 20
        )

        val action = ChatGptPromptFactory.ramadanPlanAction(
            now = daily[PrayerName.FAJR]!!.time,
            daily = daily,
            profile = profile,
            method = CalculationMethod.SHAFI,
            lang = Language.EN
        )

        assertTrue(action.prompt.contains("Suhoor/Fajr"))
        assertTrue(action.prompt.contains("Taraweeh"))
        assertTrue(action.prompt.contains("madhhab context", ignoreCase = true))
        assertFalse(action.prompt.contains("9.9312"))
        assertFalse(action.prompt.contains("76.2673"))
    }
}
