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
            PrayerAlertKind.TARAWEEH -> DAILY_CHANNEL_ID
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
            .build()

        NotificationManagerCompat.from(context).notify(event.key.hashCode(), notification)
    }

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
