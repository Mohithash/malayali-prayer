package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.HijriDate
import com.malayaliprayer.app.data.HijriStatus
import com.malayaliprayer.app.data.KeralaHijriOverride
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.floor

data class KeralaMonthStart(
    val hijriYear: Int,
    val hijriMonth: Int,
    val gregorianStart: LocalDate,
    val sourceLabel: String,
    val status: HijriStatus = HijriStatus.CONFIRMED
)

data class HijriImportResult(
    val overrides: List<KeralaHijriOverride>,
    val sourceLabel: String
)

object KeralaHilalAdjustments {
    const val FALLBACK_SOURCE = "Civil/tabular Hijri estimate; no bundled Kerala Hilal override"

    /*
     * Add only verified Kerala local moon-sighting/month-start announcements here.
     * Keep sourceLabel specific enough for review, for example:
     * KeralaMonthStart(1448, 9, LocalDate.of(2027, 2, 8), "Kerala Hilal Committee announcement, 2027-02-07")
     *
     * This table is intentionally sparse until a reliable Kerala source is bundled.
     * The app falls back to a clearly marked estimate instead of inventing dates.
     */
    val monthStarts: List<KeralaMonthStart> = emptyList()
}

object HijriDateHelper {
    private const val ISLAMIC_EPOCH = 1948439

    fun fromGregorian(
        date: LocalDate,
        manualAdjustmentDays: Int = 0,
        overrides: List<KeralaMonthStart> = KeralaHilalAdjustments.monthStarts
    ): HijriDate {
        val adjustedDate = date.plusDays(manualAdjustmentDays.coerceIn(-2, 2).toLong())
        val override = overrideFor(adjustedDate, overrides)
        if (override != null) {
            val day = ChronoUnit.DAYS.between(override.gregorianStart, adjustedDate).toInt() + 1
            return HijriDate(
                year = override.hijriYear,
                month = override.hijriMonth,
                day = day,
                status = override.status,
                sourceLabel = override.sourceLabel
            )
        }

        val civil = civilFromGregorian(adjustedDate)
        return civil.copy(
            status = HijriStatus.ESTIMATED,
            sourceLabel = KeralaHilalAdjustments.FALLBACK_SOURCE
        )
    }

    fun fromGregorianWithKeralaOverrides(
        date: LocalDate,
        manualAdjustmentDays: Int = 0,
        importedOverrides: List<KeralaHijriOverride>
    ): HijriDate {
        return fromGregorian(
            date = date,
            manualAdjustmentDays = manualAdjustmentDays,
            overrides = mergeOverrides(importedOverrides)
        )
    }

    fun toGregorian(hijri: HijriDate): LocalDate {
        val jd = hijri.day +
            ceil(29.5 * (hijri.month - 1)).toInt() +
            (hijri.year - 1) * 354 +
            floor((3 + 11 * hijri.year) / 30.0).toInt() +
            ISLAMIC_EPOCH - 1
        return julianDayToGregorian(jd)
    }

    fun statusLabel(status: HijriStatus): String = when (status) {
        HijriStatus.CONFIRMED -> "Kerala confirmed"
        HijriStatus.ESTIMATED -> "Kerala estimated"
    }

    fun mergeOverrides(importedOverrides: List<KeralaHijriOverride>): List<KeralaMonthStart> {
        val bundled = KeralaHilalAdjustments.monthStarts
        val imported = importedOverrides.map {
            KeralaMonthStart(
                hijriYear = it.hijriYear,
                hijriMonth = it.hijriMonth,
                gregorianStart = it.gregorianStart,
                sourceLabel = it.sourceLabel,
                status = it.status
            )
        }
        return (imported + bundled)
            .distinctBy { "${it.hijriYear}-${it.hijriMonth}" }
            .sortedBy { it.gregorianStart }
    }

    private fun overrideFor(date: LocalDate, overrides: List<KeralaMonthStart>): KeralaMonthStart? {
        return overrides
            .filter { !it.gregorianStart.isAfter(date) }
            .maxByOrNull { it.gregorianStart }
            ?.takeIf { ChronoUnit.DAYS.between(it.gregorianStart, date) in 0..29 }
    }

    private fun civilFromGregorian(date: LocalDate): HijriDate {
        var l = gregorianToJulianDay(date) - 1948440 + 10632
        val n = (l - 1) / 10631
        l = l - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = (24 * l) / 709
        val day = l - (709 * month) / 24
        val year = 30 * n + j - 30
        return HijriDate(year, month, day)
    }

    private fun gregorianToJulianDay(date: LocalDate): Int {
        val a = (14 - date.monthValue) / 12
        val y = date.year + 4800 - a
        val m = date.monthValue + 12 * a - 3
        return date.dayOfMonth +
            (153 * m + 2) / 5 +
            365 * y +
            y / 4 -
            y / 100 +
            y / 400 -
            32045
    }

    private fun julianDayToGregorian(jd: Int): LocalDate {
        val a = jd + 32044
        val b = (4 * a + 3) / 146097
        val c = a - (146097 * b) / 4
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = 100 * b + d - 4800 + (m / 10)
        return LocalDate.of(year, month, day)
    }
}

object KeralaHijriImport {
    fun parse(raw: String, fallbackSource: String = "Manual Kerala Hijri import"): HijriImportResult {
        val trimmed = raw.trim()
        require(trimmed.isNotBlank()) { "Paste JSON with at least one month start." }
        val root = if (trimmed.startsWith("[")) {
            JSONObject().put("overrides", JSONArray(trimmed)).put("source", fallbackSource)
        } else {
            JSONObject(trimmed)
        }
        val source = root.optString("source", fallbackSource).ifBlank { fallbackSource }
        val array = root.optJSONArray("overrides") ?: root.optJSONArray("monthStarts")
            ?: throw IllegalArgumentException("JSON must include overrides or monthStarts.")
        val overrides = List(array.length()) { index ->
            val item = array.getJSONObject(index)
            val year = item.optInt("hijriYear", item.optInt("year", -1))
            val month = item.optInt("hijriMonth", item.optInt("month", -1))
            val start = item.optString("gregorianStart", item.optString("start", ""))
            require(year in 1300..1600) { "Invalid Hijri year at item ${index + 1}." }
            require(month in 1..12) { "Invalid Hijri month at item ${index + 1}." }
            val date = runCatching { LocalDate.parse(start) }
                .getOrElse { throw IllegalArgumentException("Invalid gregorianStart at item ${index + 1}. Use yyyy-MM-dd.") }
            val status = runCatching {
                HijriStatus.valueOf(item.optString("status", HijriStatus.CONFIRMED.name).uppercase())
            }.getOrDefault(HijriStatus.CONFIRMED)
            KeralaHijriOverride(
                hijriYear = year,
                hijriMonth = month,
                gregorianStart = date,
                sourceLabel = item.optString("sourceLabel", source).ifBlank { source },
                status = status
            )
        }
        require(overrides.isNotEmpty()) { "Import did not contain any overrides." }
        return HijriImportResult(
            overrides = overrides.sortedBy { it.gregorianStart },
            sourceLabel = source
        )
    }

    fun export(overrides: List<KeralaHijriOverride>, sourceLabel: String): String {
        return JSONObject()
            .put("source", sourceLabel.ifBlank { "Manual Kerala Hijri import" })
            .put(
                "overrides",
                JSONArray().also { array ->
                    overrides.sortedBy { it.gregorianStart }.forEach { override ->
                        array.put(
                            JSONObject()
                                .put("hijriYear", override.hijriYear)
                                .put("hijriMonth", override.hijriMonth)
                                .put("gregorianStart", override.gregorianStart.toString())
                                .put("sourceLabel", override.sourceLabel)
                                .put("status", override.status.name)
                        )
                    }
                }
            )
            .toString(2)
    }
}
