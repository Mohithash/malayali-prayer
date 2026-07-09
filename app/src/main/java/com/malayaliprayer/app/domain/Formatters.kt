package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.HijriDate
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.data.PrayerName
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    private val dateFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH)

    fun time(time: ZonedDateTime): String = time.format(timeFormatter)

    fun date(date: LocalDate): String = date.format(dateFormatter)

    fun duration(duration: Duration, lang: Language): String {
        val total = duration.seconds.coerceAtLeast(0)
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val seconds = total % 60
        return if (lang == Language.ML) {
            "%02d:%02d:%02d ബാക്കി".format(hours, minutes, seconds)
        } else {
            "%02d:%02d:%02d left".format(hours, minutes, seconds)
        }
    }

    fun shortDuration(duration: Duration): String {
        val total = duration.seconds.coerceAtLeast(0)
        val minutes = total / 60
        val seconds = total % 60
        return "%02d:%02d".format(minutes, seconds)
    }

    fun hijri(date: HijriDate, lang: Language): String {
        val month = monthName(date.month, lang)
        return if (lang == Language.ML) {
            "${date.day} $month ${date.year} AH"
        } else {
            "$month ${date.day}, ${date.year} AH"
        }
    }

    fun prayerName(name: PrayerName, lang: Language): String = when (lang) {
        Language.EN -> when (name) {
            PrayerName.FAJR -> "Fajr"
            PrayerName.SUNRISE -> "Sunrise"
            PrayerName.DHUHR -> "Dhuhr"
            PrayerName.ASR -> "Asr"
            PrayerName.MAGHRIB -> "Maghrib"
            PrayerName.ISHA -> "Isha"
        }

        Language.ML -> when (name) {
            PrayerName.FAJR -> "സുബ്ഹി"
            PrayerName.SUNRISE -> "സൂര്യോദയം"
            PrayerName.DHUHR -> "ദുഹർ"
            PrayerName.ASR -> "അസർ"
            PrayerName.MAGHRIB -> "മഗ്‌രിബ്"
            PrayerName.ISHA -> "ഇശാ"
        }
    }

    fun monthName(month: Int, lang: Language): String = when (lang) {
        Language.EN -> listOf(
            "Muharram",
            "Safar",
            "Rabi al-Awwal",
            "Rabi al-Thani",
            "Jumada al-Ula",
            "Jumada al-Akhirah",
            "Rajab",
            "Sha'ban",
            "Ramadan",
            "Shawwal",
            "Dhu al-Qadah",
            "Dhu al-Hijjah"
        )[month - 1]

        Language.ML -> listOf(
            "മുഹറം",
            "സഫർ",
            "റബീഉൽ അവ്വൽ",
            "റബീഉൽ ആഖിർ",
            "ജമാദുൽ ഊലാ",
            "ജമാദുൽ ആഖിറ",
            "റജബ്",
            "ശഅബാൻ",
            "റമദാൻ",
            "ശവ്വാൽ",
            "ദുൽഖഅദ",
            "ദുൽഹിജ്ജ"
        )[month - 1]
    }
}
