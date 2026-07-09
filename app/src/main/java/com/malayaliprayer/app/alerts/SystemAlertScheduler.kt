package com.malayaliprayer.app.alerts

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.RamadanReminderMode
import com.malayaliprayer.app.domain.HijriDateHelper
import com.malayaliprayer.app.domain.PrayerCalculator
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

object SystemAlertScheduler {
    fun reschedule(context: Context, state: AppState, now: ZonedDateTime = ZonedDateTime.now(zone(state))) {
        PrayerNotificationHelper.ensureChannels(context)
        cancelKnown(context, now.toLocalDate())
        upcomingEvents(state, now).forEach { event -> schedule(context, event) }
    }

    fun rescheduleFromPreferences(context: Context) {
        val state = com.malayaliprayer.app.persistence.AppPreferences(context).load()
        reschedule(context, state)
        com.malayaliprayer.app.widget.PrayerWidgetProvider.updateAll(context, state)
    }

    fun upcomingEvents(state: AppState, now: ZonedDateTime): List<PrayerAlertEvent> {
        val profile = state.settings.selectedIqamaProfile
        return (0..2).flatMap { offset ->
            val date = now.toLocalDate().plusDays(offset.toLong())
            val daily = PrayerCalculator.calculate(date, state.selectedLocation, state.settings.calculationProfile.method)
            val base = AlertScheduler.eventsForDay(
                dailyPrayerTimes = daily,
                profile = profile,
                preAzanReminderMinutes = state.settings.preAzanReminderMinutes
            )
            val hijri = HijriDateHelper.fromGregorianWithKeralaOverrides(
                date = date,
                manualAdjustmentDays = state.settings.hijriManualAdjustment,
                importedOverrides = state.settings.hijriOverrides
            )
            val ramadanEnabled = when (state.settings.ramadanReminderMode) {
                RamadanReminderMode.OFF -> false
                RamadanReminderMode.AUTO_RAMADAN -> hijri.month == 9
                RamadanReminderMode.ALWAYS -> true
            }
            base + if (ramadanEnabled) {
                AlertScheduler.ramadanEventsForDay(daily, profile, state.settings.taraweehReminderEnabled)
            } else {
                emptyList()
            }
        }.filter { it.time.isAfter(now.plusSeconds(5)) }
            .sortedBy { it.time }
            .take(64)
    }

    fun canScheduleExact(context: Context): Boolean {
        val manager = context.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
    }

    private fun schedule(context: Context, event: PrayerAlertEvent) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
            putExtra(EXTRA_KIND, event.kind.name)
            putExtra(EXTRA_PRAYER, event.prayerName.name)
            putExtra(EXTRA_TIME, event.time.toString())
            putExtra(EXTRA_KEY, event.key)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode(event.key),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val trigger = event.time.toInstant().toEpochMilli()
        if (canScheduleExact(context)) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    private fun cancelKnown(context: Context, startDate: LocalDate) {
        val manager = context.getSystemService(AlarmManager::class.java)
        (-1..3).forEach { offset ->
            val date = startDate.plusDays(offset.toLong())
            val keys = mutableListOf<String>()
            PrayerName.entries.filter { it != PrayerName.SUNRISE }.forEach { prayer ->
                keys += "${prayer.name}-azan-$date"
                keys += "${prayer.name}-iqamah-$date"
                listOf(5, 10, 15).forEach { minutes -> keys += "${prayer.name}-pre-$minutes-$date" }
            }
            keys += "ramadan-suhoor-$date"
            keys += "ramadan-iftar-$date"
            keys += "ramadan-taraweeh-$date"
            keys.forEach { key ->
                val pending = PendingIntent.getBroadcast(
                    context,
                    requestCode(key),
                    Intent(context, PrayerAlarmReceiver::class.java).setAction(ACTION_PRAYER_ALARM),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pending != null) {
                    manager.cancel(pending)
                    pending.cancel()
                }
            }
        }
    }

    private fun zone(state: AppState): ZoneId {
        return runCatching { ZoneId.of(state.selectedLocation.timeZoneId.ifBlank { "Asia/Kolkata" }) }
            .getOrDefault(ZoneId.of("Asia/Kolkata"))
    }

    private fun requestCode(key: String): Int = key.hashCode()

    const val ACTION_PRAYER_ALARM = "com.malayaliprayer.app.PRAYER_ALARM"
    const val EXTRA_KIND = "kind"
    const val EXTRA_PRAYER = "prayer"
    const val EXTRA_TIME = "time"
    const val EXTRA_KEY = "key"
}
