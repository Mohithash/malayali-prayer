package com.malayaliprayer.app.alerts

import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.IqamaProfile
import com.malayaliprayer.app.data.IqamaProfileType
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.PrayerTime
import com.malayaliprayer.app.data.PrayerAlertPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class AlertSchedulerTest {
    @Test
    fun eventsIncludePreAzanAzanAndIqamahForEachPrayer() {
        val zone = ZoneId.of("Asia/Kolkata")
        val date = LocalDate.of(2026, 7, 4)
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
        val profile = IqamaProfile(
            id = "test",
            name = "Test",
            type = IqamaProfileType.HOME,
            offsetsMinutes = mapOf(PrayerName.FAJR to 20, PrayerName.DHUHR to 10)
        )

        val events = AlertScheduler.eventsForDay(daily, profile, preAzanReminderMinutes = 10)

        assertEquals(15, events.size)
        assertTrue(events.none { it.prayerName == PrayerName.SUNRISE })
        assertEquals(LocalTime.of(4, 50), events.first().time.toLocalTime())
    }

    @Test
    fun dueEventsReturnsUnplayedEventsInsideWindow() {
        val zone = ZoneId.of("Asia/Kolkata")
        val date = LocalDate.of(2026, 7, 4)
        val event = PrayerAlertEvent(
            kind = PrayerAlertKind.AZAN,
            prayerName = PrayerName.FAJR,
            time = date.atTime(5, 0).atZone(zone),
            key = "fajr"
        )

        val due = AlertScheduler.dueEvents(date.atTime(5, 0, 3).atZone(zone), listOf(event), emptySet())
        val played = AlertScheduler.dueEvents(date.atTime(5, 0, 3).atZone(zone), listOf(event), setOf("fajr"))

        assertEquals(listOf(event), due)
        assertTrue(played.isEmpty())
    }

    @Test
    fun fixedIqamahTimeOverridesProfileOffset() {
        val zone = ZoneId.of("Asia/Kolkata")
        val azan = LocalDate.of(2026, 7, 4).atTime(18, 45).atZone(zone)
        val profile = IqamaProfile(
            id = "mosque",
            name = "Mosque",
            type = IqamaProfileType.MOSQUE,
            offsetsMinutes = mapOf(PrayerName.MAGHRIB to 5),
            fixedIqamaTimes = mapOf(PrayerName.MAGHRIB to "19:10")
        )

        val iqamah = AlertScheduler.iqamaTime(PrayerName.MAGHRIB, azan, profile)

        assertEquals(LocalTime.of(19, 10), iqamah.toLocalTime())
    }

    @Test
    fun ramadanEventsIncludeSuhoorIftarAndTaraweeh() {
        val zone = ZoneId.of("Asia/Kolkata")
        val date = LocalDate.of(2026, 2, 20)
        val daily = DailyPrayerTimes(
            listOf(
                PrayerTime(PrayerName.FAJR, date.atTime(5, 10).atZone(zone)),
                PrayerTime(PrayerName.SUNRISE, date.atTime(6, 20).atZone(zone)),
                PrayerTime(PrayerName.DHUHR, date.atTime(12, 35).atZone(zone)),
                PrayerTime(PrayerName.ASR, date.atTime(15, 55).atZone(zone)),
                PrayerTime(PrayerName.MAGHRIB, date.atTime(18, 35).atZone(zone)),
                PrayerTime(PrayerName.ISHA, date.atTime(19, 50).atZone(zone))
            )
        )
        val profile = IqamaProfile(
            id = "ramadan",
            name = "Ramadan",
            type = IqamaProfileType.RAMADAN,
            taraweehOffsetMinutes = 25
        )

        val events = AlertScheduler.ramadanEventsForDay(daily, profile, taraweehEnabled = true)

        assertEquals(listOf(PrayerAlertKind.SUHOOR, PrayerAlertKind.IFTAR, PrayerAlertKind.TARAWEEH), events.map { it.kind })
        assertEquals(LocalTime.of(4, 50), events.first().time.toLocalTime())
        assertEquals(LocalTime.of(20, 15), events.last().time.toLocalTime())
    }

    @Test
    fun jumuahReminderUsesFridayProfileTimeAndKhutbahOffset() {
        val zone = ZoneId.of("Asia/Kolkata")
        val date = LocalDate.of(2026, 7, 10)
        val profile = IqamaProfile(
            id = "friday",
            name = "Friday",
            type = IqamaProfileType.FRIDAY,
            jumuahTime = "13:15",
            khutbahReminderMinutes = 15
        )

        val events = AlertScheduler.jumuahEventsForDay(date, zone, profile)

        assertEquals(1, events.size)
        assertEquals(PrayerAlertKind.JUMUAH, events.single().kind)
        assertEquals(LocalTime.of(13, 0), events.single().time.toLocalTime())
        assertEquals("jumuah-2026-07-10", events.single().key)
    }

    @Test
    fun disabledPrayerAlertKindsAreNotScheduledButOtherPrayerEventsRemain() {
        val zone = ZoneId.of("Asia/Kolkata")
        val date = LocalDate.of(2026, 7, 4)
        val daily = DailyPrayerTimes(
            PrayerName.entries.mapIndexed { index, prayer ->
                PrayerTime(prayer, date.atTime(5 + index * 2, 0).atZone(zone))
            }
        )

        val events = AlertScheduler.eventsForDay(
            dailyPrayerTimes = daily,
            profile = IqamaProfile("test", "Test", IqamaProfileType.HOME),
            preAzanReminderMinutes = 10,
            alertPreferences = mapOf(PrayerName.FAJR to PrayerAlertPreference(azanEnabled = false, iqamahEnabled = true))
        )

        assertTrue(events.none { it.prayerName == PrayerName.FAJR && it.kind == PrayerAlertKind.AZAN })
        assertTrue(events.none { it.prayerName == PrayerName.FAJR && it.kind == PrayerAlertKind.PRE_AZAN })
        assertTrue(events.any { it.prayerName == PrayerName.FAJR && it.kind == PrayerAlertKind.IQAMAH })
        assertTrue(events.any { it.prayerName == PrayerName.DHUHR && it.kind == PrayerAlertKind.AZAN })
    }

    @Test
    fun fridayOptionalRemindersUseDistinctKeysWithoutDuplicatingJumuah() {
        val date = LocalDate.of(2026, 7, 10)
        val events = AlertScheduler.jumuahEventsForDay(
            date = date,
            zone = ZoneId.of("Asia/Kolkata"),
            profile = IqamaProfile("mosque", "Mosque", IqamaProfileType.MOSQUE, jumuahTime = "13:15"),
            surahKahfEnabled = true,
            ghuslEnabled = true,
            departureEnabled = true
        )

        assertEquals(1, events.count { it.kind == PrayerAlertKind.JUMUAH })
        assertEquals(events.size, events.map { it.key }.toSet().size)
        assertEquals(4, events.size)
    }

    @Test
    fun importantDateRemindersIncludeDayBeforeAndDayOfEvents() {
        val zone = ZoneId.of("Asia/Kolkata")
        val dayBeforeDate = (0..400)
            .map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }
            .first { date ->
                AlertScheduler.importantDateEventsForDay(
                    reminderDate = date,
                    zone = zone,
                    manualAdjustmentDays = 0,
                    overrides = emptyList(),
                    dayBeforeEnabled = true,
                    dayOfEnabled = false
                ).isNotEmpty()
            }

        val dayBefore = AlertScheduler.importantDateEventsForDay(
            reminderDate = dayBeforeDate,
            zone = zone,
            manualAdjustmentDays = 0,
            overrides = emptyList(),
            dayBeforeEnabled = true,
            dayOfEnabled = false
        )
        val dayOf = AlertScheduler.importantDateEventsForDay(
            reminderDate = dayBeforeDate.plusDays(1),
            zone = zone,
            manualAdjustmentDays = 0,
            overrides = emptyList(),
            dayBeforeEnabled = false,
            dayOfEnabled = true
        )

        assertEquals(1, dayBefore.size)
        assertEquals(1, dayOf.size)
        assertEquals(PrayerAlertKind.IMPORTANT_DATE, dayBefore.single().kind)
        assertEquals(LocalTime.of(18, 0), dayBefore.single().time.toLocalTime())
        assertEquals(LocalTime.of(8, 0), dayOf.single().time.toLocalTime())
        assertTrue(dayBefore.single().key.startsWith("important-day-before-"))
        assertTrue(dayOf.single().key.startsWith("important-day-of-"))
    }

    @Test
    fun sunnahFastingUsesOneDailyReminderWhenEligibilityOverlaps() {
        val zone = ZoneId.of("Asia/Kolkata")
        val mondayDuringAyyamAlBid = (0..800)
            .map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }
            .first { date ->
                date.dayOfWeek == java.time.DayOfWeek.MONDAY &&
                    com.malayaliprayer.app.domain.HijriDateHelper
                        .fromGregorianWithKeralaOverrides(date, 0, emptyList()).day in 13..15
            }

        val events = AlertScheduler.sunnahFastingEventsForDay(
            date = mondayDuringAyyamAlBid,
            zone = zone,
            manualAdjustmentDays = 0,
            overrides = emptyList(),
            mondayThursdayEnabled = true,
            ayyamAlBidEnabled = true
        )

        assertEquals(1, events.size)
        assertEquals(PrayerAlertKind.SUNNAH_FASTING, events.single().kind)
        assertEquals(LocalTime.of(7, 0), events.single().time.toLocalTime())
    }
}
