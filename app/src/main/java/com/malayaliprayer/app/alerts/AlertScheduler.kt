package com.malayaliprayer.app.alerts

import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.ImportantDateOccurrence
import com.malayaliprayer.app.data.IqamaProfile
import com.malayaliprayer.app.data.KeralaHijriOverride
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.PrayerAlertPreference
import com.malayaliprayer.app.domain.ImportantDates
import com.malayaliprayer.app.domain.HijriDateHelper
import java.time.Duration
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

enum class PrayerAlertKind {
    PRE_AZAN,
    AZAN,
    IQAMAH,
    SUHOOR,
    IFTAR,
    TARAWEEH,
    JUMUAH,
    JUMUAH_SURAH_KAHF,
    JUMUAH_GHUSL,
    JUMUAH_DEPARTURE,
    IMPORTANT_DATE,
    SUNNAH_FASTING
}

data class PrayerAlertEvent(
    val kind: PrayerAlertKind,
    val prayerName: PrayerName,
    val time: ZonedDateTime,
    val key: String,
    val title: String? = null,
    val body: String? = null
)

object AlertScheduler {
    fun eventsForDay(
        dailyPrayerTimes: DailyPrayerTimes,
        profile: IqamaProfile,
        preAzanReminderMinutes: Int,
        alertPreferences: Map<PrayerName, PrayerAlertPreference> = emptyMap()
    ): List<PrayerAlertEvent> {
        val preOffset = preAzanReminderMinutes.takeIf { it in listOf(5, 10, 15) }
        return dailyPrayerTimes.prayers
            .filter { it.name != PrayerName.SUNRISE }
            .flatMap { prayer ->
                val preference = alertPreferences[prayer.name] ?: PrayerAlertPreference()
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
                val pre = preOffset?.takeIf { preference.azanEnabled }?.let {
                    val time = prayer.time.minusMinutes(it.toLong())
                    PrayerAlertEvent(
                        kind = PrayerAlertKind.PRE_AZAN,
                        prayerName = prayer.name,
                        time = time,
                        key = "${prayer.name}-pre-$it-${time.toLocalDate()}"
                    )
                }
                listOfNotNull(pre, azan.takeIf { preference.azanEnabled }, iqama.takeIf { preference.iqamahEnabled })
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

    fun jumuahEventsForDay(
        date: LocalDate,
        zone: ZoneId,
        profile: IqamaProfile,
        surahKahfEnabled: Boolean = false,
        ghuslEnabled: Boolean = false,
        departureEnabled: Boolean = false
    ): List<PrayerAlertEvent> {
        if (date.dayOfWeek != DayOfWeek.FRIDAY) return emptyList()
        val jumuahAt = parseFixedTime(profile.jumuahTime, date, zone) ?: return emptyList()
        val reminderAt = jumuahAt.minusMinutes(profile.khutbahReminderMinutes.coerceIn(0, 60).toLong())
        return listOfNotNull(
            PrayerAlertEvent(
                kind = PrayerAlertKind.JUMUAH,
                prayerName = PrayerName.DHUHR,
                time = reminderAt,
                key = "jumuah-$date"
            ),
            if (surahKahfEnabled) PrayerAlertEvent(
                kind = PrayerAlertKind.JUMUAH_SURAH_KAHF,
                prayerName = PrayerName.DHUHR,
                time = LocalTime.of(8, 0).atDate(date).atZone(zone),
                key = "jumuah-surah-kahf-$date"
            ) else null,
            if (ghuslEnabled) PrayerAlertEvent(
                kind = PrayerAlertKind.JUMUAH_GHUSL,
                prayerName = PrayerName.DHUHR,
                time = LocalTime.of(10, 0).atDate(date).atZone(zone),
                key = "jumuah-ghusl-$date"
            ) else null,
            if (departureEnabled) PrayerAlertEvent(
                kind = PrayerAlertKind.JUMUAH_DEPARTURE,
                prayerName = PrayerName.DHUHR,
                time = jumuahAt.minusMinutes(30),
                key = "jumuah-departure-$date"
            ) else null
        ).sortedBy { it.time }
    }

    fun importantDateEventsForDay(
        reminderDate: LocalDate,
        zone: ZoneId,
        manualAdjustmentDays: Int,
        overrides: List<KeralaHijriOverride>,
        dayBeforeEnabled: Boolean,
        dayOfEnabled: Boolean
    ): List<PrayerAlertEvent> {
        return listOfNotNull(
            if (dayBeforeEnabled) {
                ImportantDates.activeImportantDate(
                    reminderDate.plusDays(1),
                    manualAdjustmentDays,
                    overrides
                )?.let { occurrence ->
                    importantDateEvent(
                        occurrence = occurrence,
                        reminderDate = reminderDate,
                        reminderTime = DAY_BEFORE_IMPORTANT_DATE_TIME,
                        timingKey = "day-before",
                        titlePrefix = "Tomorrow"
                    )
                }
            } else {
                null
            },
            if (dayOfEnabled) {
                ImportantDates.activeImportantDate(
                    reminderDate,
                    manualAdjustmentDays,
                    overrides
                )?.let { occurrence ->
                    importantDateEvent(
                        occurrence = occurrence,
                        reminderDate = reminderDate,
                        reminderTime = DAY_OF_IMPORTANT_DATE_TIME,
                        timingKey = "day-of",
                        titlePrefix = "Today"
                    )
                }
            } else {
                null
            }
        ).map { event -> event.copy(time = event.time.withZoneSameLocal(zone)) }
            .sortedBy { it.time }
    }

    fun sunnahFastingEventsForDay(
        date: LocalDate,
        zone: ZoneId,
        manualAdjustmentDays: Int,
        overrides: List<KeralaHijriOverride>,
        mondayThursdayEnabled: Boolean,
        ayyamAlBidEnabled: Boolean
    ): List<PrayerAlertEvent> {
        val mondayThursday = date.dayOfWeek == DayOfWeek.MONDAY || date.dayOfWeek == DayOfWeek.THURSDAY
        val hijri = HijriDateHelper.fromGregorianWithKeralaOverrides(date, manualAdjustmentDays, overrides)
        val ayyamAlBid = hijri.day in 13..15
        if ((!mondayThursdayEnabled || !mondayThursday) && (!ayyamAlBidEnabled || !ayyamAlBid)) return emptyList()
        val time = LocalTime.of(7, 0).atDate(date).atZone(zone)
        return listOf(
            PrayerAlertEvent(
                kind = PrayerAlertKind.SUNNAH_FASTING,
                prayerName = PrayerName.FAJR,
                time = time,
                key = "sunnah-fasting-$date"
            )
        )
    }

    fun iqamaTime(prayerName: PrayerName, azanTime: ZonedDateTime, profile: IqamaProfile): ZonedDateTime {
        val fixed = profile.fixedIqamaTimes[prayerName]?.let { parseFixedTime(it, azanTime.toLocalDate(), azanTime.zone) }
        return fixed ?: azanTime.plusMinutes((profile.offsetsMinutes[prayerName] ?: 0).toLong())
    }

    private fun importantDateEvent(
        occurrence: ImportantDateOccurrence,
        reminderDate: LocalDate,
        reminderTime: LocalTime,
        timingKey: String,
        titlePrefix: String
    ): PrayerAlertEvent {
        val time = reminderTime.atDate(reminderDate).atZone(ZoneId.of("Asia/Kolkata"))
        val title = "$titlePrefix: ${occurrence.date.titleEn}"
        val body = "${occurrence.date.noteEn} (${occurrence.date.day}/${occurrence.date.month} Hijri). ${occurrence.sourceLabel}"
        return PrayerAlertEvent(
            kind = PrayerAlertKind.IMPORTANT_DATE,
            prayerName = PrayerName.FAJR,
            time = time,
            key = "important-$timingKey-${occurrence.date.month}-${occurrence.date.day}-${occurrence.gregorianDate}",
            title = title,
            body = body
        )
    }

    private fun parseFixedTime(raw: String, date: LocalDate, zone: java.time.ZoneId): ZonedDateTime? {
        return runCatching { LocalTime.parse(raw.trim()) }
            .getOrNull()
            ?.atDate(date)
            ?.atZone(zone)
    }

    private val DAY_OF_IMPORTANT_DATE_TIME: LocalTime = LocalTime.of(8, 0)
    private val DAY_BEFORE_IMPORTANT_DATE_TIME: LocalTime = LocalTime.of(18, 0)
}
