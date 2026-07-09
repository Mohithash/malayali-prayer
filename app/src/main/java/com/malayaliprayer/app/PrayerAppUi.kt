package com.malayaliprayer.app

import android.Manifest
import android.app.AlarmManager
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.malayaliprayer.app.alerts.AlertScheduler
import com.malayaliprayer.app.alerts.SystemAlertScheduler
import com.malayaliprayer.app.data.AlertMode
import com.malayaliprayer.app.data.AppSettings
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.CalculationProfile
import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.HijriStatus
import com.malayaliprayer.app.data.IqamaProfile
import com.malayaliprayer.app.data.IqamaProfileType
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.data.LocationProfile
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.PrayerTime
import com.malayaliprayer.app.data.RamadanReminderMode
import com.malayaliprayer.app.data.defaultIqamaOffsets
import com.malayaliprayer.app.domain.Formatters
import com.malayaliprayer.app.domain.HijriDateHelper
import com.malayaliprayer.app.domain.ImportantDates
import com.malayaliprayer.app.domain.KeralaHijriImport
import com.malayaliprayer.app.domain.PrayerCalculator
import com.malayaliprayer.app.domain.PrayerProgress
import com.malayaliprayer.app.domain.QiblaCalculator
import com.malayaliprayer.app.domain.Strings
import com.malayaliprayer.app.persistence.AppPreferences
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PrayerAppScaffold(
    state: AppState,
    screen: Screen,
    now: ZonedDateTime,
    daily: DailyPrayerTimes,
    tomorrow: DailyPrayerTimes,
    overlay: IqamahOverlayState?,
    onScreen: (Screen) -> Unit,
    onState: (AppState) -> Unit,
    onStartFocus: () -> Unit,
    onMuteOverlay: (IqamahOverlayState) -> Unit,
    onCloseOverlay: () -> Unit
) {
    val lang = state.settings.language
    val needsPlaceSetup = !state.settings.hasChosenPlace || state.locations.none { it.id == state.selectedLocationId }
    var showLocations by rememberSaveable { mutableStateOf(false) }
    var showProfiles by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                PrayerTopBar(
                    state = state,
                    now = now,
                    onStartFocus = onStartFocus
                )
            },
            bottomBar = {
                if (!needsPlaceSetup) {
                    PrayerNavigationBar(
                        selected = screen,
                        lang = lang,
                        onSelected = onScreen
                    )
                }
            }
        ) { padding ->
            if (needsPlaceSetup) {
                PlaceSetupScreen(
                    state = state,
                    contentPadding = padding,
                    onState = onState
                )
            } else {
                when (screen) {
                    Screen.HOME -> HomeScreen(
                        state = state,
                        now = now,
                        daily = daily,
                        tomorrow = tomorrow,
                        contentPadding = padding,
                        onState = onState,
                        onShowLocations = { showLocations = true },
                        onShowProfiles = { showProfiles = true }
                    )
                    Screen.DATES -> ImportantDatesScreen(
                        state = state,
                        today = now.toLocalDate(),
                        contentPadding = padding
                    )
                    Screen.QIBLA -> QiblaScreen(
                        state = state,
                        contentPadding = padding,
                        onShowLocations = { showLocations = true }
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        state = state,
                        contentPadding = padding,
                        onState = onState,
                        onShowLocations = { showLocations = true }
                    )
                }
            }
        }

        if (showLocations) {
            ModalBottomSheet(
                onDismissRequest = { showLocations = false },
                sheetState = sheetState
            ) {
                LocationSheet(
                    state = state,
                    onState = onState,
                    onDismiss = { showLocations = false }
                )
            }
        }

        if (showProfiles) {
            ProfileSheet(
                state = state,
                sheetState = sheetState,
                onState = onState,
                onDismiss = { showProfiles = false }
            )
        }

        overlay?.let { active ->
            IqamahOverlay(
                state = active,
                lang = lang,
                now = now,
                alertMode = state.settings.alertMode,
                onMute = { onMuteOverlay(active) },
                onClose = onCloseOverlay
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrayerTopBar(
    state: AppState,
    now: ZonedDateTime,
    onStartFocus: () -> Unit
) {
    val lang = state.settings.language
    CenterAlignedTopAppBar(
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = Strings.text("app", lang),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${state.selectedLocation.name} - ${Formatters.time(now)}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        actions = {
            FilledTonalButton(
                onClick = onStartFocus,
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(Icons.Outlined.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(Strings.text("focus", lang), maxLines = 1)
            }
        }
    )
}

@Composable
private fun PrayerNavigationBar(
    selected: Screen,
    lang: Language,
    onSelected: (Screen) -> Unit
) {
    val items = listOf(
        NavItem(Screen.HOME, Strings.text("home", lang), Icons.Outlined.Home),
        NavItem(Screen.DATES, Strings.text("dates", lang), Icons.Outlined.DateRange),
        NavItem(Screen.QIBLA, Strings.text("qibla", lang), Icons.Outlined.Place),
        NavItem(Screen.SETTINGS, Strings.text("settings", lang), Icons.Outlined.Settings)
    )
    NavigationBar(tonalElevation = 3.dp) {
        items.forEach { item ->
            NavigationBarItem(
                selected = item.screen == selected,
                onClick = { onSelected(item.screen) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = {
                    Text(
                        text = item.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 11.sp
                    )
                }
            )
        }
    }
}

@Composable
private fun PlaceSetupScreen(
    state: AppState,
    contentPadding: PaddingValues,
    onState: (AppState) -> Unit
) {
    val lang = state.settings.language
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                top = contentPadding.calculateTopPadding() + 18.dp,
                end = 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 18.dp
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader(
            title = Strings.text("locationSetupTitle", lang),
            subtitle = Strings.text("locationSetupHint", lang)
        )
        LocationChooserContent(
            state = state,
            onState = onState,
            onDismiss = {}
        )
    }
}

@Composable
private fun HomeScreen(
    state: AppState,
    now: ZonedDateTime,
    daily: DailyPrayerTimes,
    tomorrow: DailyPrayerTimes,
    contentPadding: PaddingValues,
    onState: (AppState) -> Unit,
    onShowLocations: () -> Unit,
    onShowProfiles: () -> Unit
) {
    val lang = state.settings.language
    val context = LocalContext.current
    val next = PrayerCalculator.nextPrayer(now, daily, tomorrow)
    val current = currentPrayerName(now, daily)
    val hijri = HijriDateHelper.fromGregorianWithKeralaOverrides(
        now.toLocalDate(),
        state.settings.hijriManualAdjustment,
        state.settings.hijriOverrides
    )
    val qiblaBearing = QiblaCalculator.bearingDegrees(state.selectedLocation)
    val key = completionKey(now.toLocalDate())
    val legacyKey = "${state.selectedLocationId}-${now.toLocalDate()}"
    val completed = state.completedPrayers[key] ?: state.completedPrayers[legacyKey].orEmpty()
    val importantToday = ImportantDates.activeImportantDate(
        now.toLocalDate(),
        state.settings.hijriManualAdjustment,
        state.settings.hijriOverrides
    )

    fun togglePrayer(prayerName: PrayerName) {
        val nextSet = PrayerProgress.toggle(completed, prayerName)
        onState(state.copy(completedPrayers = state.completedPrayers + (key to nextSet)))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            end = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DashboardChips(
                state = state,
                onShowLocations = onShowLocations,
                onShowProfiles = onShowProfiles
            )
        }
        if (!state.settings.onboardingDismissed || shouldShowSetupCard(context)) {
            item { SetupCard(state, onState) }
        }
        item { CurrentPlaceCard(state, onShowLocations) }
        item { NextPrayerCard(state, now, next, hijri) }
        item {
            TodayMiniSummaryCard(
                state = state,
                now = now,
                nextPrayer = next,
                qiblaBearing = qiblaBearing,
                onShare = {
                    shareTodayPrayerTimes(
                        context = context,
                        text = todayPrayerShareText(
                            state = state,
                            daily = daily,
                            date = now.toLocalDate(),
                            qiblaBearing = qiblaBearing
                        )
                    )
                }
            )
        }
        item { TodayProgressCard(state, now.toLocalDate(), completed) }
        if (hijri.month == 9) {
            item { RamadanCard(state, now, daily) }
        }
        if (now.dayOfWeek == DayOfWeek.FRIDAY) {
            item { JumuahTodayCard(state) }
        }
        importantToday?.let { occurrence ->
            item {
                SectionCard(
                    title = if (lang == Language.ML) occurrence.date.titleMl else occurrence.date.titleEn,
                    subtitle = Strings.text("importantDates", lang),
                    icon = Icons.Outlined.DateRange
                ) {
                    Text(
                        text = if (lang == Language.ML) occurrence.date.noteMl else occurrence.date.noteEn,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    StatusChip(Strings.hijriStatus(occurrence.status, lang), occurrence.status == HijriStatus.CONFIRMED)
                }
            }
        }
        item {
            PrayerTimelineCard(
                state = state,
                now = now,
                daily = daily,
                nextName = next.name,
                currentName = current,
                completed = completed,
                onToggle = ::togglePrayer
            )
        }
        item {
            Text(
                text = Strings.text("foregroundOnly", lang),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun DashboardChips(
    state: AppState,
    onShowLocations: () -> Unit,
    onShowProfiles: () -> Unit
) {
    val lang = state.settings.language
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AssistChip(
            onClick = onShowLocations,
            leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
            label = { Text(locationDisplayLabel(state.selectedLocation), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        )
        AssistChip(
            onClick = onShowProfiles,
            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
            label = { Text(state.settings.selectedIqamaProfile.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        )
        SuggestionChip(
            onClick = {},
            label = { Text(Strings.alertMode(state.settings.alertMode, lang)) }
        )
    }
}

@Composable
private fun SetupCard(state: AppState, onState: (AppState) -> Unit) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        Toast.makeText(context, if (granted) "Notifications enabled" else "Notifications not enabled", Toast.LENGTH_SHORT).show()
    }
    val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val exactReady = SystemAlertScheduler.canScheduleExact(context)
    SectionCard("Setup", "GPS, notifications, alarms", Icons.Outlined.Notifications) {
        Text(
            text = "The app uses one-shot GPS, scheduled alarms, and the compass only on Qibla.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ToggleRow(
            title = "GPS place",
            subtitle = locationDisplayLabel(state.selectedLocation),
            checked = state.settings.hasChosenPlace,
            onChecked = {}
        )
        ToggleRow(
            title = "Notifications",
            subtitle = if (notificationsGranted) "Allowed" else "Needed for background prayer alerts",
            checked = notificationsGranted,
            onChecked = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        )
        ToggleRow(
            title = "Exact alarms",
            subtitle = if (exactReady) "Exact where Android allows it" else "Using inexact fallback until permission is allowed",
            checked = exactReady,
            onChecked = {
                if (!exactReady && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.parse("package:${context.packageName}")
                        })
                    }.onFailure {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        })
                    }
                }
            }
        )
        TextButton(
            onClick = { onState(state.copy(settings = state.settings.copy(onboardingDismissed = true))) },
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Done")
        }
    }
}

private fun shouldShowSetupCard(context: Context): Boolean {
    val notificationsMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    return notificationsMissing || !SystemAlertScheduler.canScheduleExact(context)
}

@Composable
private fun CurrentPlaceCard(state: AppState, onShowLocations: () -> Unit) {
    val lang = state.settings.language
    SectionCard(
        title = Strings.text("currentGpsPlace", lang),
        subtitle = locationDisplayLabel(state.selectedLocation),
        icon = Icons.Outlined.LocationOn
    ) {
        val detail = locationTrustLabel(state.selectedLocation, lang)
        Text(
            text = detail,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Button(onClick = onShowLocations, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(Strings.text("updateGps", lang), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NextPrayerCard(
    state: AppState,
    now: ZonedDateTime,
    nextPrayer: PrayerTime,
    hijri: com.malayaliprayer.app.data.HijriDate
) {
    val lang = state.settings.language
    val profile = state.settings.selectedIqamaProfile
    val iqamah = AlertScheduler.iqamaTime(nextPrayer.name, nextPrayer.time, profile)
    val iqamahDelta = Duration.between(now, iqamah)
    val azanDelta = Duration.between(now, nextPrayer.time)

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Strings.text("next", lang),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    )
                    Text(
                        text = "${Strings.text("yourPlace", lang)}: ${locationDisplayLabel(state.selectedLocation)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Formatters.prayerName(nextPrayer.name, lang),
                        style = MaterialTheme.typography.displayMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Text(
                text = Formatters.duration(azanDelta, lang),
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                InfoTile(
                    label = Strings.text("azan", lang),
                    value = Formatters.time(nextPrayer.time),
                    modifier = Modifier.weight(1f)
                )
                InfoTile(
                    label = Strings.text("iqamaAt", lang),
                    value = if (iqamahDelta.seconds > 0 && nextPrayer.time.isBefore(now)) {
                        Formatters.shortDuration(iqamahDelta)
                    } else {
                        Formatters.time(iqamah)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${Formatters.date(now.toLocalDate())} - ${Formatters.hijri(hijri, lang)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                )
                if (state.settings.showKeralaHijriStatus) {
                    StatusChip(
                        text = Strings.hijriStatus(hijri.status, lang),
                        confirmed = hijri.status == HijriStatus.CONFIRMED
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayMiniSummaryCard(
    state: AppState,
    now: ZonedDateTime,
    nextPrayer: PrayerTime,
    qiblaBearing: Double,
    onShare: () -> Unit
) {
    val lang = state.settings.language
    val profile = state.settings.selectedIqamaProfile
    val iqamah = AlertScheduler.iqamaTime(nextPrayer.name, nextPrayer.time, profile)
    val iqamahValue = if (iqamah.isAfter(now) && nextPrayer.time.isBefore(now)) {
        Formatters.shortDuration(Duration.between(now, iqamah))
    } else {
        Formatters.time(iqamah)
    }

    SectionCard(
        title = Strings.text("todaySummary", lang),
        subtitle = locationDisplayLabel(state.selectedLocation),
        icon = Icons.Outlined.Info
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            InfoTile(
                label = Strings.text("next", lang),
                value = Formatters.prayerName(nextPrayer.name, lang),
                modifier = Modifier.weight(1f)
            )
            InfoTile(
                label = Strings.text("iqamaAt", lang),
                value = iqamahValue,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InfoTile(
                label = Strings.text("qiblaShort", lang),
                value = "${qiblaBearing.roundToInt()} deg ${QiblaCalculator.compassLabel(qiblaBearing)}",
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                onClick = onShare,
                modifier = Modifier.heightIn(min = 56.dp)
            ) {
                Text(Strings.text("shareToday", lang), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TodayProgressCard(
    state: AppState,
    date: LocalDate,
    completed: Set<PrayerName>
) {
    val lang = state.settings.language
    val trackable = PrayerProgress.trackablePrayers
    val progress = PrayerProgress.ratio(completed)
    SectionCard(
        title = Strings.text("progress", lang),
        subtitle = Formatters.date(date),
        icon = Icons.Outlined.Done
    ) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            trackable.forEach { prayer ->
                val done = prayer in completed
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 48.dp)) {
                    Icon(
                        imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                        contentDescription = null,
                        tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = Formatters.prayerName(prayer, lang),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerTimelineCard(
    state: AppState,
    now: ZonedDateTime,
    daily: DailyPrayerTimes,
    nextName: PrayerName,
    currentName: PrayerName?,
    completed: Set<PrayerName>,
    onToggle: (PrayerName) -> Unit
) {
    val lang = state.settings.language
    SectionCard(
        title = Strings.text("daily", lang),
        subtitle = Strings.text("markDone", lang),
        icon = Icons.Outlined.DateRange
    ) {
        daily.prayers.forEachIndexed { index, prayer ->
            PrayerTimelineRow(
                state = state,
                now = now,
                prayer = prayer,
                isNext = prayer.name == nextName,
                isCurrent = prayer.name == currentName,
                isCompleted = prayer.name in completed,
                onToggle = { onToggle(prayer.name) }
            )
            if (index != daily.prayers.lastIndex) {
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun PrayerTimelineRow(
    state: AppState,
    now: ZonedDateTime,
    prayer: PrayerTime,
    isNext: Boolean,
    isCurrent: Boolean,
    isCompleted: Boolean,
    onToggle: () -> Unit
) {
    val lang = state.settings.language
    val profile = state.settings.selectedIqamaProfile
    val isFridayDhuhr = now.dayOfWeek == DayOfWeek.FRIDAY && prayer.name == PrayerName.DHUHR
    val isTrackable = prayer.name != PrayerName.SUNRISE
    val iqamahTime = AlertScheduler.iqamaTime(prayer.name, prayer.time, profile)
    val tone = when {
        isCompleted -> MaterialTheme.colorScheme.primaryContainer
        isNext -> MaterialTheme.colorScheme.secondaryContainer
        isCurrent -> MaterialTheme.colorScheme.tertiaryContainer
        else -> Color.Transparent
    }
    val status = when {
        isCompleted -> Strings.text("completed", lang)
        isFridayDhuhr -> Strings.text("jumuah", lang)
        isNext -> Strings.text("upcoming", lang)
        isCurrent -> Strings.text("current", lang)
        else -> null
    }
    val detail = when {
        isFridayDhuhr -> "${Strings.text("jumuah", lang)} ${profile.jumuahTime}"
        prayer.name == PrayerName.SUNRISE -> Strings.text("noIqama", lang)
        prayer.time.isBefore(now) && iqamahTime.isAfter(now) ->
            "${Strings.text("iqamaAt", lang)} ${Formatters.shortDuration(Duration.between(now, iqamahTime))}"
        else -> "${Strings.text("iqamaAt", lang)} ${Formatters.time(iqamahTime)}"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = isTrackable, onClick = onToggle),
        shape = MaterialTheme.shapes.medium,
        color = tone
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                contentDescription = null,
                tint = when {
                    isCompleted -> MaterialTheme.colorScheme.primary
                    isNext || isCurrent -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.outline
                },
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isFridayDhuhr) Strings.text("jumuah", lang) else Formatters.prayerName(prayer.name, lang),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    status?.let { CompactStatusChip(it) }
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = Formatters.time(prayer.time),
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RamadanCard(state: AppState, now: ZonedDateTime, daily: DailyPrayerTimes) {
    val lang = state.settings.language
    val profile = state.settings.selectedIqamaProfile
    val fajr = daily[PrayerName.FAJR]?.time
    val maghrib = daily[PrayerName.MAGHRIB]?.time
    val isha = daily[PrayerName.ISHA]?.time
    SectionCard(
        title = Strings.text("ramadan", lang),
        subtitle = Strings.text("taraweeh", lang),
        icon = Icons.Outlined.DateRange
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            InfoTile(
                label = Strings.text("suhoor", lang),
                value = fajr?.let { Formatters.shortDuration(Duration.between(now, it)) } ?: "-",
                modifier = Modifier.weight(1f)
            )
            InfoTile(
                label = Strings.text("iftar", lang),
                value = maghrib?.let { Formatters.shortDuration(Duration.between(now, it)) } ?: "-",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = isha?.plusMinutes(profile.taraweehOffsetMinutes.toLong())?.let {
                "${Strings.text("taraweeh", lang)} ${Formatters.time(it)}"
            } ?: Strings.text("taraweeh", lang),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun JumuahTodayCard(state: AppState) {
    val lang = state.settings.language
    val profile = state.settings.selectedIqamaProfile
    SectionCard(
        title = Strings.text("jumuah", lang),
        subtitle = Strings.text("weekly", lang),
        icon = Icons.Outlined.DateRange
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            InfoTile(
                label = Strings.text("jumuahTime", lang),
                value = profile.jumuahTime,
                modifier = Modifier.weight(1f)
            )
            InfoTile(
                label = Strings.text("khutbahReminder", lang),
                value = "${profile.khutbahReminderMinutes} ${Strings.text("minutes", lang)}",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ImportantDatesScreen(
    state: AppState,
    today: LocalDate,
    contentPadding: PaddingValues
) {
    val lang = state.settings.language
    val hijri = HijriDateHelper.fromGregorianWithKeralaOverrides(
        today,
        state.settings.hijriManualAdjustment,
        state.settings.hijriOverrides
    )
    val dates = ImportantDates.withGregorianForYear(
        hijri,
        state.settings.hijriManualAdjustment,
        state.settings.hijriOverrides
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            end = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = Strings.text("importantDates", lang),
                subtitle = Strings.text("datesSubtitle", lang)
            )
        }
        item {
            Text(
                text = Strings.text("approx", lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item { PrayerLogCard(state, today) }
        items(dates) { occurrence ->
            ImportantDateItem(
                title = if (lang == Language.ML) occurrence.date.titleMl else occurrence.date.titleEn,
                note = if (lang == Language.ML) occurrence.date.noteMl else occurrence.date.noteEn,
                gregorian = Formatters.date(occurrence.gregorianDate),
                month = Formatters.monthName(occurrence.date.month, lang),
                day = occurrence.date.day,
                status = occurrence.status,
                source = occurrence.sourceLabel,
                lang = lang
            )
        }
    }
}

@Composable
private fun PrayerLogCard(state: AppState, today: LocalDate) {
    val lang = state.settings.language
    val week = PrayerProgress.summary(state.completedPrayers, today, 7)
    val month = PrayerProgress.summary(state.completedPrayers, today, 30)
    val rows = PrayerProgress.daysEndingOn(state.completedPrayers, today, 7)
    SectionCard("Prayer log", "Last 7 days", Icons.Outlined.Done) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            InfoTile(
                label = "7 days",
                value = "${week.completedCount}/${week.possibleCount}",
                modifier = Modifier.weight(1f)
            )
            InfoTile(
                label = "30 days",
                value = "${month.completedCount}/${month.possibleCount}",
                modifier = Modifier.weight(1f)
            )
        }
        rows.forEach { day ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(Formatters.date(day.date), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${day.completedCount}/${day.totalCount}",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = "Sunrise is not counted.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ImportantDateItem(
    title: String,
    note: String,
    gregorian: String,
    month: String,
    day: Int,
    status: HijriStatus,
    source: String,
    lang: Language
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                modifier = Modifier.size(54.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(day.toString(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    Text(month.take(3), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    StatusChip(Strings.hijriStatus(status, lang), status == HijriStatus.CONFIRMED)
                }
                Text(gregorian, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(source, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun QiblaScreen(
    state: AppState,
    contentPadding: PaddingValues,
    onShowLocations: () -> Unit
) {
    val lang = state.settings.language
    val hasGpsLocation = state.selectedLocation.isGpsLocation()
    val compass = rememberCompassSensorState()
    val haptic = LocalHapticFeedback.current
    val bearing = QiblaCalculator.bearingDegrees(state.selectedLocation)
    val distanceKm = QiblaCalculator.distanceToKaabaKm(state.selectedLocation)
    val direction = QiblaCalculator.compassLabel(bearing)
    val heading = compass.headingDegrees?.toDouble()
    val qiblaOffset = heading?.let { signedDeltaDegrees(it, bearing) }
    val qiblaLocked = qiblaOffset?.let { abs(it) <= 3.0 } == true
    val hapticsAllowed = state.settings.alertMode == AlertMode.VIBRATE || state.settings.alertMode == AlertMode.BOTH
    val needsCalibration = compass.hasSensor && (
        compass.headingDegrees == null ||
            compass.accuracy == CompassSensorAccuracy.LOW ||
            compass.accuracy == CompassSensorAccuracy.UNRELIABLE
        )

    LaunchedEffect(qiblaLocked) {
        if (qiblaLocked && hapticsAllowed) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            end = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = Strings.text("qibla", lang),
                subtitle = locationDisplayLabel(state.selectedLocation)
            )
        }
        if (!hasGpsLocation) {
            item {
                SectionCard(
                    title = Strings.text("gpsNeededForQibla", lang),
                    subtitle = Strings.text("qiblaUsesGps", lang),
                    icon = Icons.Outlined.LocationOn
                ) {
                    Text(
                        text = Strings.text("changePlaceHint", lang),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onShowLocations, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(Strings.text("useGps", lang))
                    }
                }
            }
        }
        if (hasGpsLocation) {
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    QiblaCompass(
                        bearing = bearing,
                        heading = heading,
                        locked = qiblaLocked,
                        modifier = Modifier.fillMaxWidth(0.78f).aspectRatio(1f)
                    )
                    StatusChip(
                        text = qiblaStatusText(compass, qiblaLocked, lang),
                        confirmed = qiblaLocked
                    )
                    Text(
                        text = "${bearing.roundToInt()} deg",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = qiblaOffset?.let { qiblaRelativeText(it, lang) } ?: Strings.text("staticBearing", lang),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        InfoTile(
                            label = Strings.text("bearing", lang),
                            value = "%.1f deg".format(bearing),
                            modifier = Modifier.weight(1f)
                        )
                        InfoTile(
                            label = Strings.text("distance", lang),
                            value = formatDistanceKm(distanceKm),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        InfoTile(
                            label = Strings.text("heading", lang),
                            value = heading?.let { "${it.roundToInt()} deg" } ?: Strings.text("waiting", lang),
                            modifier = Modifier.weight(1f)
                        )
                        InfoTile(
                            label = Strings.text("direction", lang),
                            value = direction,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (needsCalibration) {
                        Text(
                            text = Strings.text("calibrateCompass", lang),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                    OutlinedButton(onClick = onShowLocations) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(Strings.text("updateGps", lang))
                    }
                }
            }
        }
        item {
            SectionCard(
                title = Strings.text("qiblaUsesGps", lang),
                subtitle = locationDisplayLabel(state.selectedLocation),
                icon = Icons.Outlined.LocationOn
            ) {
                Text(
                    text = locationTrustLabel(state.selectedLocation, lang),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        }
    }
}

@Composable
private fun QiblaCompass(
    bearing: Double,
    heading: Double?,
    locked: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surfaceContainerHighest
    val outline = MaterialTheme.colorScheme.outlineVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val ringRotation = -(heading ?: 0.0)
        val qiblaAngle = (heading?.let { bearing - it } ?: bearing) - 90.0
        drawCircle(surface, radius)
        drawCircle(
            if (locked) primary.copy(alpha = 0.16f) else outline,
            radius * 0.98f,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (locked) 5.dp.toPx() else 2.dp.toPx())
        )
        repeat(12) { index ->
            val angle = Math.toRadians(index * 30.0 + ringRotation - 90.0)
            val start = Offset(
                center.x + cos(angle).toFloat() * radius * 0.78f,
                center.y + sin(angle).toFloat() * radius * 0.78f
            )
            val end = Offset(
                center.x + cos(angle).toFloat() * radius * 0.90f,
                center.y + sin(angle).toFloat() * radius * 0.90f
            )
            drawLine(outline, start, end, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
        heading?.let {
            val northAngle = Math.toRadians(-it - 90.0)
            val northEnd = Offset(
                center.x + cos(northAngle).toFloat() * radius * 0.48f,
                center.y + sin(northAngle).toFloat() * radius * 0.48f
            )
            drawLine(tertiary, center, northEnd, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
        val bearingAngle = Math.toRadians(qiblaAngle)
        val end = Offset(
            center.x + cos(bearingAngle).toFloat() * radius * 0.66f,
            center.y + sin(bearingAngle).toFloat() * radius * 0.66f
        )
        drawLine(primary, center, end, strokeWidth = if (locked) 10.dp.toPx() else 7.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(primary, radius * 0.09f, center)
        drawCircle(onSurface.copy(alpha = 0.16f), radius * 0.035f, center)
    }
}

private fun qiblaStatusText(
    compass: CompassSensorState,
    locked: Boolean,
    lang: Language
): String = when {
    locked -> Strings.text("qiblaLocked", lang)
    !compass.hasSensor || !compass.isActive -> Strings.text("sensorUnavailable", lang)
    compass.headingDegrees == null -> Strings.text("sensorCalibrating", lang)
    compass.accuracy == CompassSensorAccuracy.LOW || compass.accuracy == CompassSensorAccuracy.UNRELIABLE ->
        Strings.text("sensorNeedsCalibration", lang)

    else -> Strings.text("sensorActive", lang)
}

private fun qiblaRelativeText(offset: Double, lang: Language): String {
    val degrees = abs(offset).roundToInt()
    if (degrees <= 3) return Strings.text("alignedToQibla", lang)
    return when (lang) {
        Language.EN -> if (offset > 0) "Turn right $degrees deg" else "Turn left $degrees deg"
        Language.ML -> if (offset > 0) "$degrees deg വലത്തേക്ക് തിരിക്കുക" else "$degrees deg ഇടത്തേക്ക് തിരിക്കുക"
    }
}

private fun signedDeltaDegrees(heading: Double, bearing: Double): Double =
    ((bearing - heading + 540.0) % 360.0) - 180.0

private fun formatDistanceKm(distanceKm: Double): String = "${distanceKm.roundToInt()} km"

private fun todayPrayerShareText(
    state: AppState,
    daily: DailyPrayerTimes,
    date: LocalDate,
    qiblaBearing: Double
): String {
    val lang = state.settings.language
    val prayers = daily.prayers.joinToString(separator = "\n") { prayer ->
        "${Formatters.prayerName(prayer.name, lang)}: ${Formatters.time(prayer.time)}"
    }
    return buildString {
        appendLine("${Strings.text("app", lang)} - ${Formatters.date(date)}")
        appendLine(state.selectedLocation.name)
        appendLine(prayers)
        append("${Strings.text("qibla", lang)}: ${qiblaBearing.roundToInt()} deg ${QiblaCalculator.compassLabel(qiblaBearing)}")
    }
}

private fun shareTodayPrayerTimes(context: Context, text: String) {
    shareText(context, "Malayali Prayer times", text)
}

private fun shareText(context: Context, title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

@Composable
private fun SettingsScreen(
    state: AppState,
    contentPadding: PaddingValues,
    onState: (AppState) -> Unit,
    onShowLocations: () -> Unit
) {
    val lang = state.settings.language
    val settings = state.settings
    val activeProfile = settings.selectedIqamaProfile

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            end = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader(Strings.text("settings", lang), Strings.text("keralaProfile", lang)) }
        item {
            SectionCard(Strings.text("language", lang), Strings.text("app", lang), Icons.Outlined.Person) {
                SelectableChips(
                    options = listOf(Language.EN to "English", Language.ML to "Malayalam"),
                    selected = settings.language,
                    onSelected = { onState(state.copy(settings = settings.copy(language = it))) }
                )
            }
        }
        item {
            SectionCard(Strings.text("calculation", lang), Strings.text("method", lang), Icons.Outlined.Settings) {
                SelectableChips(
                    options = CalculationMethod.entries.map { it to Strings.method(it, lang) },
                    selected = settings.calculationProfile.method,
                    onSelected = {
                        onState(state.copy(settings = settings.copy(calculationProfile = CalculationProfile(it))))
                    }
                )
            }
        }
        item {
            SectionCard(Strings.text("sound", lang), Strings.text("reminder", lang), Icons.Outlined.Notifications) {
                SelectableChips(
                    options = AlertMode.entries.map { it to Strings.alertMode(it, lang) },
                    selected = settings.alertMode,
                    onSelected = { onState(state.copy(settings = settings.copy(alertMode = it))) }
                )
                Spacer(Modifier.height(12.dp))
                Text(Strings.text("reminder", lang), fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                SelectableChips(
                    options = listOf(0, 5, 10, 15).map { it to "$it ${Strings.text("minutes", lang)}" },
                    selected = settings.preAzanReminderMinutes,
                    onSelected = { onState(state.copy(settings = settings.copy(preAzanReminderMinutes = it))) }
                )
            }
        }
        item { RamadanSettingsCard(state, onState) }
        item {
            SectionCard(Strings.text("yourPlace", lang), locationDisplayLabel(state.selectedLocation), Icons.Outlined.Place) {
                Text(
                    text = locationTrustLabel(state.selectedLocation, lang),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = onShowLocations, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.text("updateGps", lang))
                }
            }
        }
        item {
            SectionCard(Strings.text("hijri", lang), Strings.text("source", lang), Icons.Outlined.DateRange) {
                ToggleRow(
                    title = Strings.text("source", lang),
                    subtitle = Strings.text("approx", lang),
                    checked = settings.showKeralaHijriStatus,
                    onChecked = { onState(state.copy(settings = settings.copy(showKeralaHijriStatus = it))) }
                )
                Spacer(Modifier.height(8.dp))
                StepperRow(
                    title = Strings.text("hijriAdjust", lang),
                    value = settings.hijriManualAdjustment,
                    suffix = "day",
                    range = -2..2,
                    onValue = { onState(state.copy(settings = settings.copy(hijriManualAdjustment = it))) }
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = Strings.text("importantAlerts", lang),
                    subtitle = Strings.text("importantDates", lang),
                    checked = settings.importantDateAlertsEnabled,
                    onChecked = { onState(state.copy(settings = settings.copy(importantDateAlertsEnabled = it))) }
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "Day before",
                    subtitle = Strings.text("importantDates", lang),
                    checked = settings.importantDateAlertDayBefore,
                    onChecked = { onState(state.copy(settings = settings.copy(importantDateAlertDayBefore = it))) }
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "Day of",
                    subtitle = Strings.text("importantDates", lang),
                    checked = settings.importantDateAlertDayOf,
                    onChecked = { onState(state.copy(settings = settings.copy(importantDateAlertDayOf = it))) }
                )
            }
        }
        item { HijriImportCard(state, onState) }
        item {
            SectionCard(Strings.text("iqama", lang), activeProfile.name, Icons.Outlined.DateRange) {
                Text(
                    text = Strings.text("iqamahHint", lang),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                SelectableChips(
                    options = settings.iqamaProfiles.map { it.id to Strings.profileType(it.type, lang) },
                    selected = settings.selectedIqamaProfileId,
                    onSelected = { onState(state.copy(settings = settings.copy(selectedIqamaProfileId = it))) }
                )
                if (activeProfile.type == IqamaProfileType.MOSQUE) {
                    MosqueProfileDetails(state, activeProfile, onState)
                }
                Spacer(Modifier.height(14.dp))
                Text(Strings.text("offsetsHelp", lang), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                PrayerName.entries.filter { it != PrayerName.SUNRISE }.forEach { prayer ->
                    ProfilePrayerEditor(
                        state = state,
                        profile = activeProfile,
                        prayer = prayer,
                        onState = onState
                    )
                }
                Spacer(Modifier.height(8.dp))
                ProfileExtras(state, activeProfile, onState)
            }
        }
        item {
            MosquePresetCard(state, activeProfile, onState)
        }
        item { BackupRestoreCard(state, onState) }
        item { SourcesCard(state) }
    }
}

@Composable
private fun RamadanSettingsCard(state: AppState, onState: (AppState) -> Unit) {
    val settings = state.settings
    val ramadanProfile = settings.iqamaProfiles.firstOrNull { it.type == IqamaProfileType.RAMADAN }
    SectionCard("Ramadan mode", "Suhoor, iftar, taraweeh", Icons.Outlined.DateRange) {
        SelectableChips(
            options = listOf(
                RamadanReminderMode.AUTO_RAMADAN to "Auto in Ramadan",
                RamadanReminderMode.ALWAYS to "Always",
                RamadanReminderMode.OFF to "Off"
            ),
            selected = settings.ramadanReminderMode,
            onSelected = { onState(state.copy(settings = settings.copy(ramadanReminderMode = it))) }
        )
        ToggleRow(
            title = "Taraweeh reminder",
            subtitle = "Scheduled from Isha and active profile offset",
            checked = settings.taraweehReminderEnabled,
            onChecked = { onState(state.copy(settings = settings.copy(taraweehReminderEnabled = it))) }
        )
        FilledTonalButton(
            onClick = {
                if (ramadanProfile != null) {
                    onState(state.copy(settings = settings.copy(selectedIqamaProfileId = ramadanProfile.id)))
                }
            },
            enabled = ramadanProfile != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Use Ramadan profile")
        }
    }
}

@Composable
private fun HijriImportCard(state: AppState, onState: (AppState) -> Unit) {
    val context = LocalContext.current
    var raw by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    SectionCard("Kerala Hijri import", "Manual month-start overrides", Icons.Outlined.DateRange) {
        val importedCount = state.settings.hijriOverrides.size
        Text(
            text = if (importedCount == 0) {
                "No imported overrides. Bundled overrides and civil estimate are used."
            } else {
                "$importedCount overrides from ${state.settings.hijriImportSourceLabel.ifBlank { "manual import" }}"
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (state.settings.hijriImportTimestamp.isNotBlank()) {
            Text(
                text = "Last import: ${state.settings.hijriImportTimestamp}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        OutlinedTextField(
            value = raw,
            onValueChange = { raw = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
            label = { Text("Paste JSON") },
            minLines = 3
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    runCatching { KeralaHijriImport.parse(raw) }
                        .onSuccess { result ->
                            val timestamp = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                            onState(
                                state.copy(
                                    settings = state.settings.copy(
                                        hijriOverrides = result.overrides,
                                        hijriImportSourceLabel = result.sourceLabel,
                                        hijriImportTimestamp = timestamp
                                    )
                                )
                            )
                            message = "Imported ${result.overrides.size} overrides."
                        }
                        .onFailure { message = it.message ?: "Import failed." }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Import")
            }
            OutlinedButton(
                onClick = {
                    shareText(
                        context,
                        "Kerala Hijri overrides",
                        KeralaHijriImport.export(state.settings.hijriOverrides, state.settings.hijriImportSourceLabel)
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Export")
            }
        }
        if (message.isNotBlank()) {
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MosqueProfileDetails(state: AppState, profile: IqamaProfile, onState: (AppState) -> Unit) {
    var nameText by rememberSaveable(profile.id, profile.name) { mutableStateOf(profile.name) }
    OutlinedTextField(
        value = nameText,
        onValueChange = { next ->
            nameText = next.take(40)
            updateProfile(state, profile.copy(name = nameText.ifBlank { "My Mosque" }), onState)
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Mosque name") },
        singleLine = true
    )
    Text(
        text = "This is a manual mosque profile. Fixed times here are used on Home, overlay, notifications, and widget.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun BackupRestoreCard(state: AppState, onState: (AppState) -> Unit) {
    val context = LocalContext.current
    var raw by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    SectionCard("Backup and restore", "Settings, profiles, logs", Icons.Outlined.Info) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    shareText(context, "Malayali Prayer backup", AppPreferences(context).exportState(state))
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Share backup")
            }
            OutlinedButton(
                onClick = {
                    runCatching { AppPreferences(context).importState(raw) }
                        .onSuccess {
                            onState(it)
                            message = "Backup restored."
                        }
                        .onFailure { message = it.message ?: "Restore failed." }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Restore")
            }
        }
        OutlinedTextField(
            value = raw,
            onValueChange = { raw = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
            label = { Text("Paste backup JSON") },
            minLines = 3
        )
        if (message.isNotBlank()) {
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SourcesCard(state: AppState) {
    SectionCard("Sources", "Offline and battery behavior", Icons.Outlined.Info) {
        val hijriSource = state.settings.hijriImportSourceLabel.ifBlank {
            "Bundled Kerala overrides when present; otherwise civil/tabular estimate"
        }
        Text("Prayer times: calculated offline from GPS using the selected method.")
        Text("Hijri: $hijriSource.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Qibla: GPS place plus compass sensors on the Qibla screen only.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Battery: single-shot GPS, no background compass loop, scheduled alarms only.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = if (SystemAlertScheduler.canScheduleExact(LocalContext.current)) {
                "Alarms: exact where Android allows it."
            } else {
                "Alarms: inexact fallback until exact-alarm access is enabled."
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfilePrayerEditor(
    state: AppState,
    profile: IqamaProfile,
    prayer: PrayerName,
    onState: (AppState) -> Unit
) {
    val lang = state.settings.language
    val current = profile.offsetsMinutes[prayer] ?: 0
    val fixed = profile.fixedIqamaTimes[prayer].orEmpty()
    var fixedText by rememberSaveable(profile.id, prayer.name, fixed) { mutableStateOf(fixed) }
    val hasError = fixedText.isNotBlank() && !isValidTimeText(fixedText)

    Column(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StepperRow(
            title = Formatters.prayerName(prayer, lang),
            value = current,
            suffix = Strings.text("minutes", lang),
            range = 0..180,
            onValue = { minutes ->
                val updated = profile.copy(offsetsMinutes = profile.offsetsMinutes + (prayer to minutes))
                updateProfile(state, updated, onState)
            }
        )
        OutlinedTextField(
            value = fixedText,
            onValueChange = { next ->
                fixedText = next.take(5)
                if (fixedText.isBlank() || isValidTimeText(fixedText)) {
                    val fixedTimes = if (fixedText.isBlank()) {
                        profile.fixedIqamaTimes - prayer
                    } else {
                        profile.fixedIqamaTimes + (prayer to fixedText)
                    }
                    updateProfile(state, profile.copy(fixedIqamaTimes = fixedTimes), onState)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("${Formatters.prayerName(prayer, lang)} ${Strings.text("fixedTime", lang)}") },
            isError = hasError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
        )
    }
}

@Composable
private fun ProfileExtras(state: AppState, profile: IqamaProfile, onState: (AppState) -> Unit) {
    val lang = state.settings.language
    if (profile.type == IqamaProfileType.FRIDAY || profile.type == IqamaProfileType.MOSQUE) {
        var jumuahText by rememberSaveable(profile.id, profile.jumuahTime) { mutableStateOf(profile.jumuahTime) }
        OutlinedTextField(
            value = jumuahText,
            onValueChange = { next ->
                jumuahText = next.take(5)
                if (isValidTimeText(jumuahText)) {
                    updateProfile(state, profile.copy(jumuahTime = jumuahText), onState)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(Strings.text("jumuahTime", lang)) },
            singleLine = true,
            isError = jumuahText.isNotBlank() && !isValidTimeText(jumuahText)
        )
        Spacer(Modifier.height(8.dp))
        StepperRow(
            title = Strings.text("khutbahReminder", lang),
            value = profile.khutbahReminderMinutes,
            suffix = Strings.text("minutes", lang),
            range = 0..60,
            onValue = { updateProfile(state, profile.copy(khutbahReminderMinutes = it), onState) }
        )
    }
    if (profile.type == IqamaProfileType.RAMADAN) {
        StepperRow(
            title = Strings.text("taraweeh", lang),
            value = profile.taraweehOffsetMinutes,
            suffix = Strings.text("minutes", lang),
            range = 0..90,
            onValue = { updateProfile(state, profile.copy(taraweehOffsetMinutes = it), onState) }
        )
    }
}

@Composable
private fun MosquePresetCard(state: AppState, activeProfile: IqamaProfile, onState: (AppState) -> Unit) {
    val lang = state.settings.language
    val builtInMosque = state.settings.iqamaProfiles.firstOrNull { it.type == IqamaProfileType.MOSQUE }
    val isMosqueSelected = activeProfile.type == IqamaProfileType.MOSQUE
    SectionCard(Strings.text("mosquePreset", lang), locationDisplayLabel(state.selectedLocation), Icons.Outlined.Place) {
        Text(
            text = if (isMosqueSelected) Strings.text("mosqueProfileReady", lang) else Strings.text("selectMosqueProfile", lang),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val profileId = builtInMosque?.id ?: "mosque"
                    val profiles = if (builtInMosque == null) {
                        state.settings.iqamaProfiles + IqamaProfile(
                            id = profileId,
                            name = Strings.profileType(IqamaProfileType.MOSQUE, Language.EN),
                            type = IqamaProfileType.MOSQUE,
                            offsetsMinutes = defaultIqamaOffsets + (PrayerName.FAJR to 25)
                        )
                    } else {
                        state.settings.iqamaProfiles
                    }
                    onState(
                        state.copy(
                            settings = state.settings.copy(
                                iqamaProfiles = profiles,
                                selectedIqamaProfileId = profileId
                            )
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(Strings.text("select", lang), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = {
                val location = state.selectedLocation
                val profileId = "mosque-${location.id}"
                val profile = IqamaProfile(
                    id = profileId,
                    name = "${location.name} Mosque",
                    type = IqamaProfileType.MOSQUE,
                    offsetsMinutes = defaultIqamaOffsets + (PrayerName.FAJR to 25),
                    mosqueLocationId = location.id
                )
                val profiles = state.settings.iqamaProfiles
                    .filterNot { it.id == profileId }
                    .plus(profile)
                onState(
                    state.copy(
                        settings = state.settings.copy(
                            iqamaProfiles = profiles,
                            selectedIqamaProfileId = profileId
                        )
                    )
                )
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(Strings.text("add", lang), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            text = Strings.text("fixedTimesActive", lang),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileSheet(
    state: AppState,
    sheetState: SheetState,
    onState: (AppState) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = state.settings.language
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeader(Strings.text("iqama", lang), Strings.text("profile", lang))
            state.settings.iqamaProfiles.forEach { profile ->
                ListItem(
                    headlineContent = { Text(profile.name, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(Strings.profileType(profile.type, lang)) },
                    leadingContent = {
                        Icon(
                            if (profile.id == state.settings.selectedIqamaProfileId) Icons.Outlined.CheckCircle else Icons.Outlined.DateRange,
                            contentDescription = null
                        )
                    },
                    trailingContent = {
                        if (profile.id.startsWith("mosque-")) {
                            IconButton(
                                onClick = {
                                    val nextProfiles = state.settings.iqamaProfiles.filterNot { it.id == profile.id }
                                    val selected = if (state.settings.selectedIqamaProfileId == profile.id) {
                                        nextProfiles.first().id
                                    } else {
                                        state.settings.selectedIqamaProfileId
                                    }
                                    onState(state.copy(settings = state.settings.copy(iqamaProfiles = nextProfiles, selectedIqamaProfileId = selected)))
                                }
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = Strings.text("delete", lang))
                            }
                        }
                    },
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .clickable {
                            onState(state.copy(settings = state.settings.copy(selectedIqamaProfileId = profile.id)))
                            onDismiss()
                        }
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LocationSheet(
    state: AppState,
    onState: (AppState) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = state.settings.language
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader(Strings.text("locationSetupTitle", lang), Strings.text("locationSetupHint", lang))
        LocationChooserContent(
            state = state,
            onState = onState,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun LocationChooserContent(
    state: AppState,
    onState: (AppState) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lang = state.settings.language
    val scope = rememberCoroutineScope()
    var gpsMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var locating by rememberSaveable { mutableStateOf(false) }
    val currentGps = state.locations.firstOrNull { it.isGpsLocation() }

    fun saveLocation(location: LocationProfile) {
        onState(state.withSavedLocation(location))
        onDismiss()
    }

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        context.startActivity(intent)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            scope.launch {
                locating = true
                gpsMessage = Strings.text("gpsLocating", lang)
                val location = DeviceLocationResolver.currentLocationProfile(context)
                locating = false
                if (location == null) {
                    gpsMessage = Strings.text("gpsNoFix", lang)
                } else {
                    saveLocation(location)
                }
            }
        } else {
            gpsMessage = Strings.text("gpsPermissionDenied", lang)
        }
    }

    fun useGps() {
        if (DeviceLocationResolver.hasLocationPermission(context)) {
            scope.launch {
                locating = true
                gpsMessage = Strings.text("gpsLocating", lang)
                val location = DeviceLocationResolver.currentLocationProfile(context)
                locating = false
                if (location == null) {
                    gpsMessage = Strings.text("gpsNoFix", lang)
                } else {
                    saveLocation(location)
                }
            }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    SectionCard(Strings.text("useGps", lang), Strings.text("gpsHint", lang), Icons.Outlined.LocationOn) {
        Text(
            text = Strings.text("placeSettingsHint", lang),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = { useGps() },
            enabled = !locating,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (locating) Strings.text("gpsLocating", lang) else Strings.text("updateGps", lang))
        }
        gpsMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (it == Strings.text("gpsPermissionDenied", lang)) {
                OutlinedButton(onClick = { openAppSettings() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.text("openSettings", lang))
                }
            }
        }
    }

    currentGps?.let { location ->
        SectionCard(Strings.text("gpsCurrent", lang), location.name, Icons.Outlined.CheckCircle) {
            LocationRow(
                location = location,
                selected = location.id == state.selectedLocationId,
                lang = lang,
                canDelete = false,
                onSelect = {
                    onState(
                        state.copy(
                            selectedLocationId = location.id,
                            settings = state.settings.copy(hasChosenPlace = true)
                        )
                    )
                    onDismiss()
                },
                onDelete = {}
            )
        }
    }
}

@Composable
private fun SearchResultRow(
    result: PlaceSearchResult,
    lang: Language,
    onSelect: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onSelect)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(result.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    result.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(Strings.text("select", lang), color = MaterialTheme.colorScheme.primary)
        }
    }
}

private fun AppState.withSavedLocation(location: LocationProfile): AppState {
    val nextLocations = listOf(location) + locations.filterNot { it.id == location.id || it.isGpsLocation() }
    return copy(
        locations = nextLocations,
        selectedLocationId = location.id,
        settings = settings.copy(hasChosenPlace = true)
    )
}

private fun LocationProfile.isDistrictFallback(): Boolean {
    return sourceLabel.contains("district", ignoreCase = true)
}

private fun LocationProfile.isGpsLocation(): Boolean {
    return id == GPS_LOCATION_ID || sourceLabel.contains("GPS", ignoreCase = true)
}

private fun locationDisplayLabel(location: LocationProfile): String {
    return location.name.ifBlank { location.sourceLabel.ifBlank { "GPS location" } }
}

private fun locationTrustLabel(location: LocationProfile, lang: Language): String {
    val source = location.sourceLabel.ifBlank { Strings.text("placeSettingsHint", lang) }
    return if (source == location.name) {
        Strings.text("gpsPlaceVerified", lang)
    } else {
        source
    }
}

@Composable
private fun LocationRow(
    location: LocationProfile,
    selected: Boolean,
    lang: Language,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onSelect)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.Place,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(location.name, fontWeight = FontWeight.SemiBold)
                Text(
                    text = location.sourceLabel.ifBlank { Strings.text("customPlace", lang) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(if (selected) Strings.text("selected", lang) else Strings.text("select", lang), color = MaterialTheme.colorScheme.primary)
            if (canDelete) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = Strings.text("delete", lang))
                }
            }
        }
    }
}

@Composable
private fun IqamahOverlay(
    state: IqamahOverlayState,
    lang: Language,
    now: ZonedDateTime,
    alertMode: AlertMode,
    onMute: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val activity = context as? Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    val remaining = Duration.between(now, state.iqamahTime)
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.54f))
            .safeDrawingPadding(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.98f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Strings.text("fullOverlay", lang),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.locationName,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = Strings.text("close", lang))
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(112.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
                Text(
                    text = Formatters.prayerName(state.prayerName, lang),
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (state.completed) Strings.text("doneSoon", lang) else Formatters.shortDuration(remaining),
                    fontSize = 56.sp,
                    lineHeight = 64.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${Strings.text("azan", lang)} ${Formatters.time(state.azanTime)} - ${Strings.text("iqamaAt", lang)} ${Formatters.time(state.iqamahTime)}",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Strings.text("screenOn", lang),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onMute()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${Strings.text("mute", lang)} (${Strings.alertMode(alertMode, lang)})")
                }
                Button(
                    onClick = onClose,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(Strings.text("stop", lang))
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(8.dp).size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InfoTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.heightIn(min = 68.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StatusChip(text: String, confirmed: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (confirmed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelLarge,
            color = if (confirmed) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactStatusChip(text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun <T> SelectableChips(
    options: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelected(value) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = if (value == selected) {
                    { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    null
                }
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun StepperRow(
    title: String,
    value: Int,
    suffix: String,
    range: IntRange,
    onValue: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$value $suffix", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(
            onClick = { onValue((value - 1).coerceIn(range.first, range.last)) },
            enabled = value > range.first,
            modifier = Modifier.size(40.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text("-", fontSize = 20.sp)
        }
        Surface(
            modifier = Modifier.width(54.dp).height(40.dp),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHighest
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(value.toString(), fontWeight = FontWeight.Bold)
            }
        }
        OutlinedButton(
            onClick = { onValue((value + 1).coerceIn(range.first, range.last)) },
            enabled = value < range.last,
            modifier = Modifier.size(40.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text("+", fontSize = 20.sp)
        }
    }
}

private fun updateProfile(state: AppState, updated: IqamaProfile, onState: (AppState) -> Unit) {
    val profiles = state.settings.iqamaProfiles.map { if (it.id == updated.id) updated else it }
    onState(state.copy(settings = state.settings.copy(iqamaProfiles = profiles)))
}

private data class NavItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)
