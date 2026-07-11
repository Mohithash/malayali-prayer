package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.LocationProfile
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.PrayerTime
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

object PrayerCalculator {
    fun calculate(
        date: LocalDate,
        location: LocationProfile,
        method: CalculationMethod,
        correctionMinutes: Map<PrayerName, Int> = emptyMap()
    ): DailyPrayerTimes {
        val zone = safeZone(location.timeZoneId)
        val solar = solarData(date, location, zone)
        val sunrise = solarNoonRelativeTime(date, zone, solar.sunriseMinutes)
        val dhuhr = solarNoonRelativeTime(date, zone, solar.solarNoonMinutes + 2)
        val sunset = solarNoonRelativeTime(date, zone, solar.sunsetMinutes)

        val fajrMinutes = timeForSolarZenith(
            date = date,
            location = location,
            zone = zone,
            zenith = 90.0 + method.fajrAngle,
            beforeNoon = true
        )
        val asrAltitude = Math.toDegrees(
            atan(
                1.0 / (method.asrShadowFactor + tan(abs(Math.toRadians(location.latitude - solar.declinationDegrees))))
            )
        )
        val asrMinutes = timeForSolarZenith(
            date = date,
            location = location,
            zone = zone,
            zenith = 90.0 - asrAltitude,
            beforeNoon = false
        )
        val ishaMinutes = method.ishaFixedMinutes?.let { solar.sunsetMinutes + it }
            ?: timeForSolarZenith(
                date = date,
                location = location,
                zone = zone,
                zenith = 90.0 + (method.ishaAngle ?: 17.0),
                beforeNoon = false
            )

        return DailyPrayerTimes(
            listOf(
                PrayerTime(PrayerName.FAJR, solarNoonRelativeTime(date, zone, fajrMinutes)),
                PrayerTime(PrayerName.SUNRISE, sunrise),
                PrayerTime(PrayerName.DHUHR, dhuhr),
                PrayerTime(PrayerName.ASR, solarNoonRelativeTime(date, zone, asrMinutes)),
                PrayerTime(PrayerName.MAGHRIB, sunset),
                PrayerTime(PrayerName.ISHA, solarNoonRelativeTime(date, zone, ishaMinutes))
            ).map { prayer ->
                if (prayer.name == PrayerName.SUNRISE) prayer
                else prayer.copy(time = prayer.time.plusMinutes((correctionMinutes[prayer.name] ?: 0).coerceIn(-10, 10).toLong()))
            }
        )
    }

    fun nextPrayer(
        now: ZonedDateTime,
        today: DailyPrayerTimes,
        tomorrow: DailyPrayerTimes
    ): PrayerTime {
        val upcoming = today.prayers
            .filter { it.name != PrayerName.SUNRISE }
            .firstOrNull { it.time.isAfter(now) }

        return upcoming ?: tomorrow.prayers.first { it.name == PrayerName.FAJR }
    }

    private fun solarData(date: LocalDate, location: LocationProfile, zone: ZoneId): SolarData {
        val day = date.dayOfYear
        val gamma = 2.0 * PI / 365.0 * (day - 1)
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)
        val offsetHours = zone.rules.getOffset(date.atStartOfDay()).totalSeconds / 3600.0
        val solarNoon = 720.0 - (eqTime + 4.0 * location.longitude - 60.0 * offsetHours)
        val hourAngle = hourAngle(location.latitude, Math.toDegrees(decl), 90.833)
        return SolarData(
            solarNoonMinutes = solarNoon,
            sunriseMinutes = solarNoon - hourAngle * 4.0,
            sunsetMinutes = solarNoon + hourAngle * 4.0,
            declinationDegrees = Math.toDegrees(decl)
        )
    }

    private fun timeForSolarZenith(
        date: LocalDate,
        location: LocationProfile,
        zone: ZoneId,
        zenith: Double,
        beforeNoon: Boolean
    ): Double {
        val solar = solarData(date, location, zone)
        val angle = hourAngle(location.latitude, solar.declinationDegrees, zenith)
        return if (beforeNoon) solar.solarNoonMinutes - angle * 4.0 else solar.solarNoonMinutes + angle * 4.0
    }

    private fun hourAngle(latitude: Double, declination: Double, zenith: Double): Double {
        val latRad = Math.toRadians(latitude)
        val declRad = Math.toRadians(declination)
        val zenithRad = Math.toRadians(zenith)
        val value = (cos(zenithRad) / (cos(latRad) * cos(declRad))) - tan(latRad) * tan(declRad)
        return Math.toDegrees(acos(value.coerceIn(-1.0, 1.0)))
    }

    private fun solarNoonRelativeTime(date: LocalDate, zone: ZoneId, minutes: Double): ZonedDateTime {
        val rounded = minutes.roundToInt()
        return date.atStartOfDay(zone).plusMinutes(rounded.toLong())
    }

    private fun safeZone(timeZoneId: String): ZoneId {
        return runCatching { ZoneId.of(timeZoneId.ifBlank { "Asia/Kolkata" }) }
            .getOrDefault(ZoneId.of("Asia/Kolkata"))
    }

    private data class SolarData(
        val solarNoonMinutes: Double,
        val sunriseMinutes: Double,
        val sunsetMinutes: Double,
        val declinationDegrees: Double
    )
}
