package com.malayaliprayer.app.alerts

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.malayaliprayer.app.data.AlertMode
import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.IqamaProfile
import com.malayaliprayer.app.data.PrayerAlertPreference
import com.malayaliprayer.app.data.PrayerName
import java.time.ZonedDateTime

@Composable
fun BeepWatcher(
    alertMode: AlertMode,
    dailyPrayerTimes: DailyPrayerTimes,
    now: ZonedDateTime,
    iqamaProfile: IqamaProfile,
    preAzanReminderMinutes: Int,
    alertPreferences: Map<PrayerName, PrayerAlertPreference>,
    mutedEventKeys: Set<String>,
    onEvent: (PrayerAlertEvent) -> Unit
) {
    val context = LocalContext.current
    val tone = remember { ToneGenerator(AudioManager.STREAM_ALARM, 70) }
    var playedKeys by remember(
        dailyPrayerTimes,
        now.toLocalDate(),
        now.zone,
        iqamaProfile,
        preAzanReminderMinutes
    ) {
        mutableStateOf(emptySet<String>())
    }

    DisposableEffect(Unit) {
        onDispose { tone.release() }
    }

    LaunchedEffect(
        alertMode,
        dailyPrayerTimes,
        now,
        now.toLocalDate(),
        now.zone,
        iqamaProfile,
        preAzanReminderMinutes,
        alertPreferences,
        mutedEventKeys
    ) {
        val events = AlertScheduler.eventsForDay(dailyPrayerTimes, iqamaProfile, preAzanReminderMinutes, alertPreferences)
        val due = AlertScheduler.dueEvents(now, events, playedKeys, windowSeconds = 45)
        if (due.isNotEmpty()) {
            playedKeys = playedKeys + due.map { it.key }
            due.forEach { event ->
                onEvent(event)
                if (event.key !in mutedEventKeys) playForegroundAlert(context, tone, alertMode)
            }
        }
    }
}

private fun playForegroundAlert(context: Context, tone: ToneGenerator, alertMode: AlertMode) {
    when (alertMode) {
        AlertMode.BEEP -> tone.startTone(ToneGenerator.TONE_PROP_BEEP, 700)
        AlertMode.VIBRATE -> vibrate(context)
        AlertMode.BOTH -> {
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 700)
            vibrate(context)
        }
        AlertMode.SILENT -> Unit
    }
}

private fun vibrate(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        manager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(450)
    }
}
