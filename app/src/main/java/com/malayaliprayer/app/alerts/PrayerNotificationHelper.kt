package com.malayaliprayer.app.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.malayaliprayer.app.MainActivity
import com.malayaliprayer.app.R
import com.malayaliprayer.app.data.AlertMode
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.domain.Strings

object PrayerNotificationHelper {
    const val PRAYER_CHANNEL_ID = "prayer_alerts"
    const val IQAMAH_CHANNEL_ID = "iqamah_alerts"
    const val DAILY_CHANNEL_ID = "daily_reminders"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val channels = listOf(
            NotificationChannel(PRAYER_CHANNEL_ID, "Prayer alerts", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(IQAMAH_CHANNEL_ID, "Iqamah alerts", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(DAILY_CHANNEL_ID, "Daily reminders", NotificationManager.IMPORTANCE_DEFAULT)
        )
        manager.createNotificationChannels(channels)
    }

    fun notifyEvent(
        context: Context,
        event: PrayerAlertEvent,
        title: String,
        body: String,
        alertMode: AlertMode
    ) {
        ensureChannels(context)
        playLocalAlert(context, alertMode)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("event_key", event.key)
            putExtra("event_kind", event.kind.name)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            event.key.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val channel = when (event.kind) {
            PrayerAlertKind.IQAMAH -> IQAMAH_CHANNEL_ID
            PrayerAlertKind.SUHOOR,
            PrayerAlertKind.IFTAR,
            PrayerAlertKind.TARAWEEH,
            PrayerAlertKind.JUMUAH,
            PrayerAlertKind.JUMUAH_SURAH_KAHF,
            PrayerAlertKind.JUMUAH_GHUSL,
            PrayerAlertKind.JUMUAH_DEPARTURE,
            PrayerAlertKind.IMPORTANT_DATE,
            PrayerAlertKind.SUNNAH_FASTING -> DAILY_CHANNEL_ID
            PrayerAlertKind.PRE_AZAN,
            PrayerAlertKind.AZAN -> PRAYER_CHANNEL_ID
        }
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOnlyAlertOnce(true)
            .apply {
                if (event.kind == PrayerAlertKind.AZAN || event.kind == PrayerAlertKind.IQAMAH) {
                    addAction(action(context, event, PrayerNotificationAction.MARK_PRAYED, Strings.text("markPrayed", languageFor(context))))
                }
                addAction(action(context, event, PrayerNotificationAction.MUTE_EVENT, Strings.text("mute", languageFor(context))))
                if (event.kind == PrayerAlertKind.AZAN) {
                    addAction(action(context, event, PrayerNotificationAction.STOP_OVERLAY, Strings.text("stopOverlay", languageFor(context))))
                }
            }
            .build()

        NotificationManagerCompat.from(context).notify(event.key.hashCode(), notification)
    }

    fun cancelEvent(context: Context, eventKey: String) {
        if (eventKey.isNotBlank()) NotificationManagerCompat.from(context).cancel(eventKey.hashCode())
    }

    private fun action(
        context: Context,
        event: PrayerAlertEvent,
        action: PrayerNotificationAction,
        label: String
    ): NotificationCompat.Action {
        val intent = Intent(context, PrayerActionReceiver::class.java).apply {
            this.action = PrayerActionReceiver.ACTION_NOTIFICATION_ACTION
            putExtra(PrayerActionReceiver.EXTRA_ACTION, action.name)
            putExtra(PrayerActionReceiver.EXTRA_PRAYER, event.prayerName.name)
            putExtra(PrayerActionReceiver.EXTRA_EVENT_KEY, event.key)
            putExtra(PrayerActionReceiver.EXTRA_DATE, event.time.toLocalDate().toString())
        }
        val pending = PendingIntent.getBroadcast(
            context,
            31 * event.key.hashCode() + action.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Action.Builder(0, label, pending).build()
    }

    private fun languageFor(context: Context): Language =
        com.malayaliprayer.app.persistence.AppPreferences(context).load().settings.language

    private fun playLocalAlert(context: Context, alertMode: AlertMode) {
        if (alertMode == AlertMode.BEEP || alertMode == AlertMode.BOTH) {
            runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80).apply {
                    startTone(ToneGenerator.TONE_PROP_BEEP, 450)
                    release()
                }
            }
        }
        if (alertMode == AlertMode.VIBRATE || alertMode == AlertMode.BOTH) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java).defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(700, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(700)
                }
            }
        }
    }
}
