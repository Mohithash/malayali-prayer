package com.malayaliprayer.app.alerts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.domain.PrayerProgress
import com.malayaliprayer.app.persistence.AppPreferences
import com.malayaliprayer.app.widget.PrayerWidgetProvider
import java.time.LocalDate

enum class PrayerNotificationAction {
    MARK_PRAYED,
    MUTE_EVENT,
    STOP_OVERLAY
}

object PrayerActionStore {
    private const val PREFS = "prayer_alert_actions"
    private const val MUTED_KEYS = "muted_keys"

    fun mute(context: Context, key: String) {
        if (key.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(MUTED_KEYS, prefs.getStringSet(MUTED_KEYS, emptySet()).orEmpty() + key).apply()
    }

    fun isMuted(context: Context, key: String): Boolean {
        return key.isNotBlank() && context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(MUTED_KEYS, emptySet()).orEmpty().contains(key)
    }
}

object PrayerActionState {
    fun markPrayed(state: AppState, date: LocalDate, prayer: PrayerName): AppState {
        return PrayerProgress.markCompleted(state, date, prayer)
    }
}

class PrayerActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_NOTIFICATION_ACTION) return
        val action = runCatching {
            PrayerNotificationAction.valueOf(intent.getStringExtra(EXTRA_ACTION).orEmpty())
        }.getOrNull() ?: return
        val prayer = runCatching {
            PrayerName.valueOf(intent.getStringExtra(EXTRA_PRAYER).orEmpty())
        }.getOrDefault(PrayerName.FAJR)
        val eventKey = intent.getStringExtra(EXTRA_EVENT_KEY).orEmpty()
        val date = runCatching { LocalDate.parse(intent.getStringExtra(EXTRA_DATE).orEmpty()) }
            .getOrDefault(LocalDate.now())

        when (action) {
            PrayerNotificationAction.MARK_PRAYED -> {
                val preferences = AppPreferences(context)
                val updated = preferences.update { state ->
                    PrayerActionState.markPrayed(state, date, prayer)
                }
                PrayerWidgetProvider.updateAll(context, updated)
            }
            PrayerNotificationAction.MUTE_EVENT,
            PrayerNotificationAction.STOP_OVERLAY -> PrayerActionStore.mute(context, eventKey)
        }

        PrayerNotificationHelper.cancelEvent(context, eventKey)
        context.sendBroadcast(Intent(ACTION_NOTIFICATION_ACTION_CHANGED).setPackage(context.packageName).apply {
            putExtra(EXTRA_EVENT_KEY, eventKey)
        })
    }

    companion object {
        const val ACTION_NOTIFICATION_ACTION = "com.malayaliprayer.app.NOTIFICATION_ACTION"
        const val ACTION_NOTIFICATION_ACTION_CHANGED = "com.malayaliprayer.app.NOTIFICATION_ACTION_CHANGED"
        const val EXTRA_ACTION = "action"
        const val EXTRA_PRAYER = "prayer"
        const val EXTRA_EVENT_KEY = "event_key"
        const val EXTRA_DATE = "date"
    }
}
