package com.malayaliprayer.app.alerts

import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.IqamaProfile
import com.malayaliprayer.app.data.PrayerName
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

enum class PrayerAlertKind {
    PRE_AZAN,
    AZAN,
    IQAMAH,
    SUHOOR,
    IFTAR,
    TARAWEEH
}

data class PrayerAlertEvent(
    val kind: PrayerAlertKind,
    val prayerName: PrayerName,
    val time: ZonedDateTime,
    val key: String
)

object AlertScheduler {
    fun eventsForDay(
        dailyPrayerTimes: DailyPrayerTimes,
        profile: IqamaProfile,
        preAzanReminderMinutes: Int
    ): List<PrayerAlertEvent> {
        val preOffset = preAzanReminderMinutes.takeIf { it in listOf(5, 10, 15) }
        return dailyPrayerTimes.prayers
            .filter { it.name != PrayerName.SUNRISE }
            .flatMap { prayer ->
                val azan = PrayerAlertEvent(
                    kind = PrayerAlertKind.AZAN,
                    prayerName = prayer.name,
                    time = prayer.time,
                    key = "${prayer.name}-azan-${prayer.time.toLocalDate()}"
                )
                val iqamaTime = iqamaTime(prayer.name, prayer.time, profile)
                val iqama = PrayerAlertEvent(
                    kind = PrayerAlertKind.IQAMAH,
                    prayerName = prayer.name,
                    time = iqamaTime,
                    key = "${prayer.name}-iqamah-${iqamaTime.toLocalDate()}"
                )
                val pre = preOffset?.let {
                    val time = prayer.time.minusMinutes(it.toLong())
                    PrayerAlertEvent(
                        kind = PrayerAlertKind.PRE_AZAN,
                        prayerName = prayer.name,
                        time = time,
                        key = "${prayer.name}-pre-$it-${time.toLocalDate()}"
                    )
                }
                listOfNotNull(pre, azan, iqama)
            }
            .sortedBy { it.time }
    }

    fun dueEvents(
        now: ZonedDateTime,
        events: List<PrayerAlertEvent>,
        playedKeys: Set<String>,
        windowSeconds: Long = 4
    ): List<PrayerAlertEvent> {
        return events.filter { event ->
            val seconds = Duration.between(event.time, now).seconds
            seconds in 0..windowSeconds && event.key !in playedKeys
        }
    }

    fun ramadanEventsForDay(
        dailyPrayerTimes: DailyPrayerTimes,
        profile: IqamaProfile,
        taraweehEnabled: Boolean
    ): List<PrayerAlertEvent> {
        val fajr = dailyPrayerTimes[PrayerName.FAJR]?.time
        val maghrib = dailyPrayerTimes[PrayerName.MAGHRIB]?.time
        val isha = dailyPrayerTimes[PrayerName.ISHA]?.time
        return listOfNotNull(
            fajr?.minusMinutes(20)?.let {
                PrayerAlertEvent(
                    kind = PrayerAlertKind.SUHOOR,
                    prayerName = PrayerName.FAJR,
                    time = it,
                    key = "ramadan-suhoor-${it.toLocalDate()}"
                )
            },
            maghrib?.let {
                PrayerAlertEvent(
                    kind = PrayerAlertKind.IFTAR,
                    prayerName = PrayerName.MAGHRIB,
                    time = it,
                    key = "ramadan-iftar-${it.toLocalDate()}"
                )
            },
            if (taraweehEnabled) {
                isha?.plusMinutes(profile.taraweehOffsetMinutes.toLong())?.let {
                    PrayerAlertEvent(
                        kind = PrayerAlertKind.TARAWEEH,
                        prayerName = PrayerName.ISHA,
                        time = it,
                        key = "ramadan-taraweeh-${it.toLocalDate()}"
                    )
                }
            } else {
                null
            }
        ).sortedBy { it.time }
    }

    fun iqamaTime(prayerName: PrayerName, azanTime: ZonedDateTime, profile: IqamaProfile): ZonedDateTime {
        val fixed = profile.fixedIqamaTimes[prayerName]?.let { parseFixedTime(it, azanTime.toLocalDate(), azanTime.zone) }
        return fixed ?: azanTime.plusMinutes((profile.offsetsMinutes[prayerName] ?: 0).toLong())
    }

    private fun parseFixedTime(raw: String, date: LocalDate, zone: java.time.ZoneId): ZonedDateTime? {
        return runCatching { LocalTime.parse(raw.trim()) }
            .getOrNull()
            ?.atDate(date)
            ?.atZone(zone)
    }
}
