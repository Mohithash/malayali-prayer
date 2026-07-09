package com.malayaliprayer.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.malayaliprayer.app.alerts.AlertScheduler
import com.malayaliprayer.app.alerts.BeepWatcher
import com.malayaliprayer.app.alerts.PrayerAlertKind
import com.malayaliprayer.app.alerts.PrayerNotificationHelper
import com.malayaliprayer.app.alerts.SystemAlertScheduler
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.domain.PrayerCalculator
import com.malayaliprayer.app.domain.PrayerProgress
import com.malayaliprayer.app.persistence.AppPreferences
import com.malayaliprayer.app.widget.PrayerWidgetProvider
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        PrayerNotificationHelper.ensureChannels(this)
        setContent { MalayaliPrayerApp() }
    }
}

internal enum class Screen {
    HOME,
    DATES,
    QIBLA,
    SETTINGS
}

internal data class IqamahOverlayState(
    val prayerName: PrayerName,
    val azanTime: ZonedDateTime,
    val iqamahTime: ZonedDateTime,
    val locationName: String,
    val eventKey: String,
    val completed: Boolean = false
)

@Composable
fun MalayaliPrayerApp() {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    var appState by remember { mutableStateOf(preferences.load()) }
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var overlay by remember { mutableStateOf<IqamahOverlayState?>(null) }
    var mutedEventKeys by remember { mutableStateOf(emptySet<String>()) }
    var dismissedFocusKeys by remember { mutableStateOf(emptySet<String>()) }

    val zone = remember(appState.selectedLocation.timeZoneId) {
        safeZone(appState.selectedLocation.timeZoneId)
    }
    var now by remember { mutableStateOf(ZonedDateTime.now(zone)) }

    val today = now.toLocalDate()
    val daily = remember(today, appState.selectedLocation, appState.settings.calculationProfile.method) {
        PrayerCalculator.calculate(today, appState.selectedLocation, appState.settings.calculationProfile.method)
    }
    val tomorrow = remember(today, appState.selectedLocation, appState.settings.calculationProfile.method) {
        PrayerCalculator.calculate(today.plusDays(1), appState.selectedLocation, appState.settings.calculationProfile.method)
    }
    val next = PrayerCalculator.nextPrayer(now, daily, tomorrow)
    val activeProfile = appState.settings.selectedIqamaProfile

    LaunchedEffect(appState, zone) {
        SystemAlertScheduler.reschedule(context.applicationContext, appState, ZonedDateTime.now(zone))
        PrayerWidgetProvider.updateAll(context.applicationContext, appState)
    }

    LaunchedEffect(zone, daily, tomorrow, activeProfile, overlay?.eventKey) {
        while (true) {
            val current = ZonedDateTime.now(zone)
            now = current
            delay(nextClockDelayMillis(current, daily, tomorrow, activeProfile, overlay != null))
        }
    }

    fun updateState(nextState: AppState) {
        appState = nextState
        preferences.save(nextState)
    }

    BeepWatcher(
        alertMode = appState.settings.alertMode,
        dailyPrayerTimes = daily,
        now = now,
        iqamaProfile = activeProfile,
        preAzanReminderMinutes = appState.settings.preAzanReminderMinutes,
        mutedEventKeys = mutedEventKeys,
        onEvent = { event ->
            when (event.kind) {
                PrayerAlertKind.AZAN -> {
                    val prayer = daily[event.prayerName] ?: return@BeepWatcher
                    dismissedFocusKeys = dismissedFocusKeys - event.key
                    overlay = IqamahOverlayState(
                        prayerName = event.prayerName,
                        azanTime = prayer.time,
                        iqamahTime = AlertScheduler.iqamaTime(event.prayerName, prayer.time, activeProfile),
                        locationName = appState.selectedLocation.name,
                        eventKey = event.key
                    )
                }
                PrayerAlertKind.IQAMAH -> {
                    overlay = overlay?.takeIf { it.prayerName == event.prayerName }
                        ?.copy(completed = true)
                }
                PrayerAlertKind.PRE_AZAN -> Unit
                PrayerAlertKind.SUHOOR,
                PrayerAlertKind.IFTAR,
                PrayerAlertKind.TARAWEEH -> Unit
            }
        }
    )

    LaunchedEffect(now, daily, activeProfile, dismissedFocusKeys, overlay?.eventKey) {
        if (overlay != null) return@LaunchedEffect
        val activeAzan = daily.prayers
            .filter { it.name != PrayerName.SUNRISE }
            .firstOrNull { prayer ->
                val iqamah = AlertScheduler.iqamaTime(prayer.name, prayer.time, activeProfile)
                val key = "${prayer.name}-azan-${prayer.time.toLocalDate()}"
                !now.isBefore(prayer.time) && now.isBefore(iqamah) && key !in dismissedFocusKeys
            }
            ?: return@LaunchedEffect
        val key = "${activeAzan.name}-azan-${activeAzan.time.toLocalDate()}"
        overlay = IqamahOverlayState(
            prayerName = activeAzan.name,
            azanTime = activeAzan.time,
            iqamahTime = AlertScheduler.iqamaTime(activeAzan.name, activeAzan.time, activeProfile),
            locationName = appState.selectedLocation.name,
            eventKey = key
        )
    }

    LaunchedEffect(overlay?.completed) {
        if (overlay?.completed == true) {
            delay(2500)
            overlay = null
        }
    }

    PrayerTheme {
        PrayerAppScaffold(
            state = appState,
            screen = screen,
            now = now,
            daily = daily,
            tomorrow = tomorrow,
            overlay = overlay,
            onScreen = { screen = it },
            onState = ::updateState,
            onStartFocus = {
                overlay = IqamahOverlayState(
                    prayerName = next.name,
                    azanTime = next.time,
                    iqamahTime = AlertScheduler.iqamaTime(next.name, next.time, activeProfile),
                    locationName = appState.selectedLocation.name,
                    eventKey = "manual-${next.name}-${next.time.toLocalDate()}"
                )
            },
            onMuteOverlay = { activeOverlay ->
                mutedEventKeys = mutedEventKeys + activeOverlay.eventKey +
                    "${activeOverlay.prayerName}-iqamah-${activeOverlay.iqamahTime.toLocalDate()}"
                dismissedFocusKeys = dismissedFocusKeys + activeOverlay.eventKey
                overlay = null
            },
            onCloseOverlay = {
                overlay?.let { dismissedFocusKeys = dismissedFocusKeys + it.eventKey }
                overlay = null
            }
        )
    }
}

internal fun currentPrayerName(now: ZonedDateTime, daily: com.malayaliprayer.app.data.DailyPrayerTimes): PrayerName? {
    return daily.prayers.lastOrNull { !it.time.isAfter(now) }?.name
}

internal fun safeZone(timeZoneId: String): ZoneId {
    return runCatching { ZoneId.of(timeZoneId.ifBlank { "Asia/Kolkata" }) }
        .getOrDefault(ZoneId.of("Asia/Kolkata"))
}

internal fun completionKey(date: LocalDate): String = PrayerProgress.key(date)

internal fun isValidTimeText(raw: String): Boolean {
    return runCatching { LocalTime.parse(raw) }.isSuccess
}

private fun nextClockDelayMillis(
    now: ZonedDateTime,
    daily: com.malayaliprayer.app.data.DailyPrayerTimes,
    tomorrow: com.malayaliprayer.app.data.DailyPrayerTimes,
    profile: com.malayaliprayer.app.data.IqamaProfile,
    overlayVisible: Boolean
): Long {
    if (overlayVisible) return 1_000L
    val next = PrayerCalculator.nextPrayer(now, daily, tomorrow)
    val nextIqamah = AlertScheduler.iqamaTime(next.name, next.time, profile)
    val activeIqamahWindow = daily.prayers.any { prayer ->
        prayer.name != PrayerName.SUNRISE &&
            !now.isBefore(prayer.time) &&
            now.isBefore(AlertScheduler.iqamaTime(prayer.name, prayer.time, profile))
    }
    val nearPrayer = kotlin.math.abs(java.time.Duration.between(now, next.time).seconds) <= 120
    val nearIqamah = kotlin.math.abs(java.time.Duration.between(now, nextIqamah).seconds) <= 120
    return if (activeIqamahWindow || nearPrayer || nearIqamah) 1_000L else 15_000L
}
