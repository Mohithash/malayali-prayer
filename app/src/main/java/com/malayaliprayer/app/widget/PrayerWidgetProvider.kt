package com.malayaliprayer.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.malayaliprayer.app.MainActivity
import com.malayaliprayer.app.R
import com.malayaliprayer.app.domain.Formatters
import com.malayaliprayer.app.domain.HijriDateHelper
import com.malayaliprayer.app.domain.PrayerCalculator
import com.malayaliprayer.app.persistence.AppPreferences
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val state = AppPreferences(context).load()
        appWidgetIds.forEach { updateWidget(context, manager, it, state) }
    }

    companion object {
        fun updateAll(context: Context, state: com.malayaliprayer.app.data.AppState = AppPreferences(context).load()) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it, state) }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            state: com.malayaliprayer.app.data.AppState
        ) {
            val zone = runCatching { ZoneId.of(state.selectedLocation.timeZoneId.ifBlank { "Asia/Kolkata" }) }
                .getOrDefault(ZoneId.of("Asia/Kolkata"))
            val now = ZonedDateTime.now(zone)
            val daily = PrayerCalculator.calculate(now.toLocalDate(), state.selectedLocation, state.settings.calculationProfile.method)
            val tomorrow = PrayerCalculator.calculate(now.toLocalDate().plusDays(1), state.selectedLocation, state.settings.calculationProfile.method)
            val next = PrayerCalculator.nextPrayer(now, daily, tomorrow)
            val hijri = HijriDateHelper.fromGregorianWithKeralaOverrides(
                date = now.toLocalDate(),
                manualAdjustmentDays = state.settings.hijriManualAdjustment,
                importedOverrides = state.settings.hijriOverrides
            )
            val minutesLeft = Duration.between(now, next.time).toMinutes().coerceAtLeast(0)
            val views = RemoteViews(context.packageName, R.layout.widget_prayer).apply {
                setTextViewText(R.id.widgetTitle, Formatters.prayerName(next.name, state.settings.language))
                setTextViewText(R.id.widgetTime, Formatters.time(next.time))
                setTextViewText(R.id.widgetSubtitle, "Next in about ${minutesLeft / 60}h ${minutesLeft % 60}m")
                setTextViewText(R.id.widgetPlace, state.selectedLocation.name)
                setTextViewText(R.id.widgetHijri, Formatters.hijri(hijri, state.settings.language))
                val pending = PendingIntent.getActivity(
                    context,
                    9001,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widgetRoot, pending)
            }
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
