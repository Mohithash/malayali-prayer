package com.malayaliprayer.app

import android.os.Bundle
import android.content.BroadcastReceiver
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.malayaliprayer.app.alerts.AlertScheduler
import com.malayaliprayer.app.alerts.BeepWatcher
import com.malayaliprayer.app.alerts.PrayerAlertKind
import com.malayaliprayer.app.alerts.PrayerActionReceiver
import com.malayaliprayer.app.alerts.PrayerActionState
import com.malayaliprayer.app.alerts.PrayerActionStore
import com.malayaliprayer.app.alerts.PrayerNotificationHelper
import com.malayaliprayer.app.alerts.SystemAlertScheduler
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.domain.AzanTimesRepository
import com.malayaliprayer.app.domain.ForegroundClock
import com.malayaliprayer.app.domain.PrayerCalculator
import com.malayaliprayer.app.domain.PrayerDetailsGuide
import com.malayaliprayer.app.domain.PrayerProgress
import com.malayaliprayer.app.persistence.AppPreferences
import com.malayaliprayer.app.widget.PrayerWidgetProvider
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

internal object QuickAction {
    const val OPEN_QIBLA = "com.malayaliprayer.app.OPEN_QIBLA"
    const val MARK_CURRENT_PRAYER = "com.malayaliprayer.app.MARK_CURRENT_PRAYER"
    const val REFRESH_LOCATION = "com.malayaliprayer.app.REFRESH_LOCATION"
}

class MainActivity : ComponentActivity() {
    private var quickAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        PrayerNotificationHelper.ensureChannels(this)
        quickAction = intent?.action
        setContent { MalayaliPrayerApp(quickAction) { quickAction = null } }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        quickAction = intent.action
    }
}

internal enum class Screen {
    HOME,
    PRAYER_DETAILS,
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
fun MalayaliPrayerApp(quickAction: String? = null, onQuickActionHandled: () -> Unit = {}) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val preferences = remember { AppPreferences(context) }
    var appState by remember { mutableStateOf(preferences.load()) }
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var prayerDetailsPrayerKey by rememberSaveable { mutableStateOf<String?>(null) }
    var prayerDetailsDateKey by rememberSaveable { mutableStateOf<String?>(null) }
    var overlay by remember { mutableStateOf<IqamahOverlayState?>(null) }
    var mutedEventKeys by remember { mutableStateOf(emptySet<String>()) }
    var notificationActionVersion by remember { mutableStateOf(0) }
    var dismissedFocusKeys by remember { mutableStateOf(emptySet<String>()) }
    var clockRunning by remember { mutableStateOf(false) }
    var locationRefreshRequest by remember { mutableStateOf(0) }
    var communityRefreshRequest by rememberSaveable { mutableStateOf(0) }
    var communityRefreshInFlight by remember { mutableStateOf(false) }
    val azanTimesRepository = remember(context.applicationContext) {
        AzanTimesRepository(context.applicationContext)
    }

    val zone = remember(appState.selectedLocation.timeZoneId) {
        safeZone(appState.selectedLocation.timeZoneId)
    }
    var now by remember { mutableStateOf(ZonedDateTime.now(zone)) }

    val today = now.toLocalDate()
    val todayResolution = remember(
        today,
        appState.selectedLocation,
        appState.settings.calculationProfile.method,
        appState.settings.prayerCorrectionMinutes,
        appState.communityTimetable
    ) {
        azanTimesRepository.resolve(appState, today)
    }
    val daily = todayResolution.daily
    val tomorrowResolution = remember(
        today,
        appState.selectedLocation,
        appState.settings.calculationProfile.method,
        appState.settings.prayerCorrectionMinutes,
        appState.communityTimetable
    ) {
        azanTimesRepository.resolve(appState, today.plusDays(1))
    }
    val tomorrow = tomorrowResolution.daily
    val yesterday = remember(
        today,
        appState.selectedLocation,
        appState.settings.calculationProfile.method,
        appState.settings.prayerCorrectionMinutes,
        appState.communityTimetable
    ) {
        azanTimesRepository.resolve(appState, today.minusDays(1)).daily
    }
    val next = PrayerCalculator.nextPrayer(now, daily, tomorrow)
    val activeProfile = appState.settings.selectedIqamaProfile
    val manualFocusActive = overlay?.eventKey == "manual-${next.name}-${next.time.toLocalDate()}"
    val prayerDetailsPrayerName = remember(prayerDetailsPrayerKey) {
        prayerDetailsPrayerKey?.let { runCatching { PrayerName.valueOf(it) }.getOrNull() }
    }
    val prayerDetailsDate = remember(prayerDetailsDateKey) {
        prayerDetailsDateKey?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val prayerDetailsTime = remember(
        prayerDetailsPrayerName,
        prayerDetailsDate,
        appState.selectedLocation,
        appState.settings.calculationProfile.method,
        appState.settings.prayerCorrectionMinutes,
        appState.communityTimetable
    ) {
        val selectedPrayer = prayerDetailsPrayerName ?: return@remember null
        val selectedDate = prayerDetailsDate ?: return@remember null
        azanTimesRepository.resolve(appState, selectedDate).daily[selectedPrayer]
    }

    LaunchedEffect(appState, zone) {
        SystemAlertScheduler.reschedule(context.applicationContext, appState, ZonedDateTime.now(zone))
        PrayerWidgetProvider.updateAll(context.applicationContext, appState)
    }

    DisposableEffect(lifecycleOwner) {
        val lifecycle = lifecycleOwner.lifecycle
        fun syncClockState() {
            clockRunning = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        syncClockState()
        val observer = LifecycleEventObserver { _, _ -> syncClockState() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(zone, clockRunning) {
        if (!clockRunning) return@LaunchedEffect
        while (true) {
            val current = ZonedDateTime.now(zone)
            now = current
            delay(ForegroundClock.nextDelayMillis(current.toInstant().toEpochMilli()))
        }
    }

    fun replaceState(nextState: AppState) {
        appState = nextState
        preferences.save(nextState)
    }

    fun updateState(nextState: AppState) {
        replaceState(
            nextState.copy(
                communityTimetable = appState.communityTimetable,
                completedPrayers = appState.completedPrayers,
                missedPrayers = appState.missedPrayers,
                prayerDetailsChecks = appState.prayerDetailsChecks,
                assistantChecks = appState.assistantChecks
            )
        )
    }

    fun mutateState(transform: (AppState) -> AppState) {
        val next = transform(appState)
        if (next != appState) {
            replaceState(next)
        }
    }

    LaunchedEffect(quickAction, now.toLocalDate(), daily) {
        when (quickAction) {
            QuickAction.OPEN_QIBLA -> screen = Screen.QIBLA
            QuickAction.MARK_CURRENT_PRAYER -> {
                val target = daily.prayers
                    .filter { it.name in PrayerProgress.trackablePrayers && !it.time.isAfter(now) }
                    .lastOrNull()
                    ?: next.takeIf { it.name in PrayerProgress.trackablePrayers }
                if (target != null) {
                    mutateState { current ->
                        PrayerActionState.markPrayed(current, target.time.toLocalDate(), target.name)
                    }
                }
            }
            QuickAction.REFRESH_LOCATION -> locationRefreshRequest++
        }
        if (quickAction != null) onQuickActionHandled()
    }

    LaunchedEffect(now, daily, yesterday, appState.completedPrayers, appState.missedPrayers) {
        mutateState { current ->
            listOf(
                today to (daily to now),
                today.minusDays(1) to (yesterday to today.minusDays(1).atTime(LocalTime.MAX).atZone(zone))
            ).fold(current) { acc, (date, timing) ->
                PrayerProgress.reconcileState(
                    state = acc,
                    date = date,
                    daily = timing.first,
                    now = timing.second
                )
            }
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: android.content.Context, intent: android.content.Intent) {
                if (intent.action == PrayerActionReceiver.ACTION_NOTIFICATION_ACTION_CHANGED) {
                    appState = preferences.load()
                    notificationActionVersion++
                    overlay = overlay?.takeIf { !PrayerActionStore.isMuted(context, it.eventKey) }
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(PrayerActionReceiver.ACTION_NOTIFICATION_ACTION_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    suspend fun refreshCommunityTimetable(force: Boolean) {
        if (communityRefreshInFlight) return
        if (!force && !azanTimesRepository.shouldAutoRefresh(appState, today)) return
        communityRefreshInFlight = true
        val refreshed = azanTimesRepository.refresh(appState, today)
        communityRefreshInFlight = false
        mutateState { current -> current.copy(communityTimetable = refreshed) }
    }

    LaunchedEffect(clockRunning, today, appState.communityTimetable.enabled) {
        if (clockRunning && appState.communityTimetable.enabled) {
            refreshCommunityTimetable(force = false)
        }
    }

    LaunchedEffect(communityRefreshRequest) {
        if (communityRefreshRequest > 0) {
            refreshCommunityTimetable(force = true)
        }
    }

    BeepWatcher(
        alertMode = appState.settings.alertMode,
        dailyPrayerTimes = daily,
        now = now,
        iqamaProfile = activeProfile,
        preAzanReminderMinutes = appState.settings.preAzanReminderMinutes,
        alertPreferences = appState.settings.prayerAlertPreferences,
        mutedEventKeys = mutedEventKeys + overlay?.takeIf { PrayerActionStore.isMuted(context, it.eventKey) }?.eventKey.orEmpty(),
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
                PrayerAlertKind.TARAWEEH,
                PrayerAlertKind.JUMUAH,
                PrayerAlertKind.JUMUAH_SURAH_KAHF,
                PrayerAlertKind.JUMUAH_GHUSL,
                PrayerAlertKind.JUMUAH_DEPARTURE,
                PrayerAlertKind.IMPORTANT_DATE,
                PrayerAlertKind.SUNNAH_FASTING -> Unit
            }
        }
    )

    LaunchedEffect(now, daily, activeProfile, dismissedFocusKeys, overlay?.eventKey, notificationActionVersion) {
        if (overlay != null) return@LaunchedEffect
        val activeAzan = daily.prayers
            .filter { it.name != PrayerName.SUNRISE }
            .firstOrNull { prayer ->
                val iqamah = AlertScheduler.iqamaTime(prayer.name, prayer.time, activeProfile)
                val key = "${prayer.name}-azan-${prayer.time.toLocalDate()}"
                !now.isBefore(prayer.time) && now.isBefore(iqamah) && key !in dismissedFocusKeys && !PrayerActionStore.isMuted(context, key)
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

    LaunchedEffect(now, overlay?.eventKey, overlay?.completed) {
        val activeOverlay = overlay ?: return@LaunchedEffect
        if (!activeOverlay.completed && !now.isBefore(activeOverlay.iqamahTime)) {
            overlay = activeOverlay.copy(completed = true)
        }
    }

    PrayerTheme {
        PrayerAppScaffold(
            state = appState,
            screen = screen,
            now = now,
            daily = daily,
            tomorrow = tomorrow,
            todaySourceKind = todayResolution.sourceKind,
            tomorrowSourceKind = tomorrowResolution.sourceKind,
            overlay = overlay,
            prayerDetailsTime = prayerDetailsTime,
            onScreen = { screen = it },
            onState = ::updateState,
            onReplaceState = ::replaceState,
            onPrayerToggle = { date, prayer ->
                mutateState { current -> PrayerProgress.toggleCompleted(current, date, prayer) }
            },
            onApplyPrayerCorrections = { suggestions ->
                mutateState { current ->
                    current.copy(
                        settings = current.settings.copy(
                            prayerCorrectionMinutes = current.settings.prayerCorrectionMinutes + suggestions.mapValues { entry ->
                                entry.value.coerceIn(-10, 10)
                            }
                        )
                    )
                }
            },
            onCommunityTimetableEnabled = { enabled ->
                mutateState { current ->
                    current.copy(
                        communityTimetable = current.communityTimetable.copy(enabled = enabled)
                    )
                }
            },
            manualFocusActive = manualFocusActive,
            onToggleFocus = {
                if (manualFocusActive) {
                    overlay = null
                } else {
                    overlay = IqamahOverlayState(
                        prayerName = next.name,
                        azanTime = next.time,
                        iqamahTime = AlertScheduler.iqamaTime(next.name, next.time, activeProfile),
                        locationName = appState.selectedLocation.name,
                        eventKey = "manual-${next.name}-${next.time.toLocalDate()}"
                    )
                }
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
            },
            onOpenPrayerDetails = { prayer ->
                prayerDetailsPrayerKey = prayer.name.name
                prayerDetailsDateKey = prayer.time.toLocalDate().toString()
                screen = Screen.PRAYER_DETAILS
            },
            onClosePrayerDetails = {
                screen = Screen.HOME
            },
            onPrayerDetailsToggle = { date, prayer, itemId ->
                mutateState { current ->
                    PrayerDetailsGuide.toggleItem(current, date, prayer, itemId)
                }
            },
            locationRefreshRequest = locationRefreshRequest,
            communityRefreshInFlight = communityRefreshInFlight,
            onRefreshCommunityTimetable = { communityRefreshRequest++ }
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
