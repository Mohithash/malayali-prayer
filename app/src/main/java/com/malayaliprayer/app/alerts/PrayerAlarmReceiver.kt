package com.malayaliprayer.app.alerts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.domain.Formatters
import com.malayaliprayer.app.domain.Strings
import com.malayaliprayer.app.persistence.AppPreferences
import com.malayaliprayer.app.widget.PrayerWidgetProvider
import java.time.ZonedDateTime

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SystemAlertScheduler.ACTION_PRAYER_ALARM) return
        val kind = runCatching {
            PrayerAlertKind.valueOf(intent.getStringExtra(SystemAlertScheduler.EXTRA_KIND).orEmpty())
        }.getOrNull() ?: return
        val prayer = runCatching {
            PrayerName.valueOf(intent.getStringExtra(SystemAlertScheduler.EXTRA_PRAYER).orEmpty())
        }.getOrNull() ?: PrayerName.FAJR
        val time = runCatching {
            ZonedDateTime.parse(intent.getStringExtra(SystemAlertScheduler.EXTRA_TIME).orEmpty())
        }.getOrDefault(ZonedDateTime.now())
        val key = intent.getStringExtra(SystemAlertScheduler.EXTRA_KEY).orEmpty().ifBlank {
            "${kind.name}-$prayer-${time.toLocalDate()}"
        }
        val event = PrayerAlertEvent(kind, prayer, time, key)
        val state = AppPreferences(context).load()
        val lang = state.settings.language
        val prayerName = Formatters.prayerName(prayer, state.settings.language)
        val title = intent.getStringExtra(SystemAlertScheduler.EXTRA_TITLE).orEmpty().ifBlank {
            when (kind) {
            PrayerAlertKind.PRE_AZAN -> "$prayerName soon"
            PrayerAlertKind.AZAN -> "$prayerName time"
            PrayerAlertKind.IQAMAH -> "$prayerName iqamah"
            PrayerAlertKind.SUHOOR -> "Suhoor reminder"
            PrayerAlertKind.IFTAR -> "Iftar time"
            PrayerAlertKind.TARAWEEH -> "Taraweeh reminder"
                PrayerAlertKind.JUMUAH -> Strings.text("jumuahReminderTitle", lang)
                PrayerAlertKind.JUMUAH_SURAH_KAHF,
                PrayerAlertKind.JUMUAH_GHUSL -> Strings.text("fridayReminderTitle", lang)
                PrayerAlertKind.JUMUAH_DEPARTURE -> Strings.text("jumuahDepartureTitle", lang)
                PrayerAlertKind.IMPORTANT_DATE -> "Important date"
                PrayerAlertKind.SUNNAH_FASTING -> Strings.text("sunnahFastingTitle", lang)
            }
        }
        val body = intent.getStringExtra(SystemAlertScheduler.EXTRA_BODY).orEmpty().ifBlank {
            when (kind) {
            PrayerAlertKind.PRE_AZAN -> "$prayerName is at ${Formatters.time(time)} in ${state.selectedLocation.name}."
            PrayerAlertKind.AZAN -> "Azan time for $prayerName in ${state.selectedLocation.name}."
            PrayerAlertKind.IQAMAH -> "Iqamah time for $prayerName."
            PrayerAlertKind.SUHOOR -> "Fajr is approaching. Finish suhoor before ${Formatters.time(time.plusMinutes(20))}."
            PrayerAlertKind.IFTAR -> "Maghrib has arrived in ${state.selectedLocation.name}."
            PrayerAlertKind.TARAWEEH -> "Taraweeh reminder for tonight."
                PrayerAlertKind.JUMUAH -> Strings.text("jumuahReminderBody", lang)
                    .replace("{time}", Formatters.time(time.plusMinutes(state.settings.selectedIqamaProfile.khutbahReminderMinutes.toLong())))
                PrayerAlertKind.JUMUAH_SURAH_KAHF -> Strings.text("surahKahfBody", lang)
                PrayerAlertKind.JUMUAH_GHUSL -> Strings.text("ghuslBody", lang)
                PrayerAlertKind.JUMUAH_DEPARTURE -> Strings.text("mosqueDepartureBody", lang)
                PrayerAlertKind.IMPORTANT_DATE -> "Open Malayali Prayer to view Kerala Hijri date details."
                PrayerAlertKind.SUNNAH_FASTING -> Strings.text("sunnahFastingBody", lang)
            }
        }
        PrayerNotificationHelper.notifyEvent(context, event, title, body, state.settings.alertMode)
        PrayerWidgetProvider.updateAll(context, state)
        SystemAlertScheduler.reschedule(context, state)
    }
}
