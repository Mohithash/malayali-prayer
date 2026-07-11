package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.HijriDate
import com.malayaliprayer.app.data.HijriStatus
import com.malayaliprayer.app.data.ImportantDate
import com.malayaliprayer.app.data.ImportantDateOccurrence
import com.malayaliprayer.app.data.KeralaHijriOverride
import java.time.LocalDate

object ImportantDates {
    val all = listOf(
        ImportantDate(
            "Islamic New Year",
            "ഹിജ്റ പുതുവർഷം",
            1,
            1,
            "Start of Muharram",
            "മുഹറം ആരംഭം"
        ),
        ImportantDate(
            "Ashura",
            "ആശൂറാ",
            1,
            10,
            "10 Muharram",
            "മുഹറം 10"
        ),
        ImportantDate(
            "Mawlid",
            "മൗലിദ്",
            3,
            12,
            "12 Rabi al-Awwal",
            "റബീഉൽ അവ്വൽ 12"
        ),
        ImportantDate(
            "Isra and Miraj",
            "ഇസ്റാഉം മിഅ്റാജും",
            7,
            27,
            "27 Rajab",
            "റജബ് 27"
        ),
        ImportantDate(
            "Laylat al-Bara'ah",
            "ബറാഅത്ത് രാത്രി",
            8,
            15,
            "15 Sha'ban",
            "ശഅബാൻ 15"
        ),
        ImportantDate(
            "Ramadan Begins",
            "റമദാൻ ആരംഭം",
            9,
            1,
            "First day of Ramadan",
            "റമദാനിന്റെ ആദ്യ ദിവസം"
        ),
        ImportantDate(
            "Laylat al-Qadr",
            "ലൈലത്തുൽ ഖദ്ർ",
            9,
            27,
            "Commonly observed night",
            "സാധാരണയായി ആചരിക്കുന്ന രാത്രി"
        ),
        ImportantDate(
            "Eid al-Fitr",
            "ചെറിയ പെരുന്നാൾ",
            10,
            1,
            "1 Shawwal",
            "ശവ്വാൽ 1"
        ),
        ImportantDate(
            "Day of Arafah",
            "അറഫാ ദിനം",
            12,
            9,
            "9 Dhu al-Hijjah",
            "ദുൽഹിജ്ജ 9"
        ),
        ImportantDate(
            "Eid al-Adha",
            "ബലി പെരുന്നാൾ",
            12,
            10,
            "10 Dhu al-Hijjah",
            "ദുൽഹിജ്ജ 10"
        )
    )

    fun withGregorianForYear(
        currentHijri: HijriDate,
        manualAdjustmentDays: Int = 0,
        overrides: List<KeralaHijriOverride> = emptyList()
    ): List<ImportantDateOccurrence> = occurrencesForHijriYear(
        hijriYear = currentHijri.year,
        manualAdjustmentDays = manualAdjustmentDays,
        overrides = overrides
    )

    fun nextUpcoming(
        today: LocalDate,
        manualAdjustmentDays: Int = 0,
        overrides: List<KeralaHijriOverride> = emptyList()
    ): ImportantDateOccurrence {
        return upcomingOccurrences(today, manualAdjustmentDays, overrides).firstOrNull()
            ?: error("Important dates must not be empty.")
    }

    fun upcomingOccurrences(
        today: LocalDate,
        manualAdjustmentDays: Int = 0,
        overrides: List<KeralaHijriOverride> = emptyList()
    ): List<ImportantDateOccurrence> {
        val currentHijri = HijriDateHelper.fromGregorianWithKeralaOverrides(
            today,
            manualAdjustmentDays,
            overrides
        )
        return (currentHijri.year - 1..currentHijri.year + 1)
            .flatMap { hijriYear ->
                occurrencesForHijriYear(hijriYear, manualAdjustmentDays, overrides)
            }
            .filterNot { it.gregorianDate.isBefore(today) }
            .distinctBy { occurrence ->
                "${occurrence.date.month}-${occurrence.date.day}-${occurrence.gregorianDate}"
            }
            .sortedBy { it.gregorianDate }
    }

    private fun occurrencesForHijriYear(
        hijriYear: Int,
        manualAdjustmentDays: Int,
        overrides: List<KeralaHijriOverride>
    ): List<ImportantDateOccurrence> {
        return all.map { date ->
            val directMonthStart = HijriDateHelper.mergeOverrides(overrides)
                .firstOrNull { it.hijriYear == hijriYear && it.hijriMonth == date.month }
            val gregorian = directMonthStart
                ?.gregorianStart
                ?.plusDays((date.day - 1).toLong())
                ?.minusDays(manualAdjustmentDays.coerceIn(-2, 2).toLong())
                ?: HijriDateHelper.toGregorian(HijriDate(hijriYear, date.month, date.day))
                    .minusDays(manualAdjustmentDays.coerceIn(-2, 2).toLong())
            val resolved = HijriDateHelper.fromGregorianWithKeralaOverrides(gregorian, manualAdjustmentDays, overrides)
            val status = if (resolved.month == date.month && resolved.day == date.day) {
                resolved.status
            } else {
                HijriStatus.ESTIMATED
            }
            ImportantDateOccurrence(
                date = date,
                gregorianDate = gregorian,
                status = status,
                sourceLabel = resolved.sourceLabel
            )
        }
    }

    fun activeImportantDate(today: LocalDate, manualAdjustmentDays: Int): ImportantDateOccurrence? {
        return activeImportantDate(today, manualAdjustmentDays, emptyList())
    }

    fun activeImportantDate(
        today: LocalDate,
        manualAdjustmentDays: Int,
        overrides: List<KeralaHijriOverride>
    ): ImportantDateOccurrence? {
        val hijri = HijriDateHelper.fromGregorianWithKeralaOverrides(today, manualAdjustmentDays, overrides)
        return (hijri.year - 1..hijri.year + 1)
            .flatMap { year -> occurrencesForHijriYear(year, manualAdjustmentDays, overrides) }
            .firstOrNull { it.gregorianDate == today }
    }
}
