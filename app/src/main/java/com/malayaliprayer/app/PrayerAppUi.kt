@file:OptIn(ExperimentalLayoutApi::class)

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTooltipState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.malayaliprayer.app.alerts.AlertScheduler
import com.malayaliprayer.app.alerts.SystemAlertScheduler
import com.malayaliprayer.app.data.AlertMode
import com.malayaliprayer.app.data.AppSettings
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.CalculationProfile
import com.malayaliprayer.app.data.CommunityTimetableIssue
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
import com.malayaliprayer.app.domain.AiPromptFactory
import com.malayaliprayer.app.domain.AssistantChecklists
import com.malayaliprayer.app.domain.ChatGptPromptFactory
import com.malayaliprayer.app.domain.Formatters
import com.malayaliprayer.app.domain.HijriDateHelper
import com.malayaliprayer.app.domain.ImportantDates
import com.malayaliprayer.app.domain.KeralaHijriImport
import com.malayaliprayer.app.domain.LocalizedText
import com.malayaliprayer.app.domain.MissedTrend
import com.malayaliprayer.app.domain.PrayerCalculator
import com.malayaliprayer.app.domain.PrayerDetailsGuide
import com.malayaliprayer.app.domain.PrayerInsightsEngine
import com.malayaliprayer.app.domain.PrayerTimesSourceKind
import com.malayaliprayer.app.domain.PrayerProgress
import com.malayaliprayer.app.domain.QiblaCalculator
import com.malayaliprayer.app.domain.Strings
import com.malayaliprayer.app.domain.communityTimetableFingerprint
import com.malayaliprayer.app.domain.matchesTrustedCalculation
import com.malayaliprayer.app.persistence.AppPreferences
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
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
    todaySourceKind: PrayerTimesSourceKind,
    tomorrowSourceKind: PrayerTimesSourceKind,
    overlay: IqamahOverlayState?,
    prayerDetailsTime: PrayerTime?,
    onScreen: (Screen) -> Unit,
    onState: (AppState) -> Unit,
    onReplaceState: (AppState) -> Unit,
    onPrayerToggle: (LocalDate, PrayerName) -> Unit,
    onApplyPrayerCorrections: (Map<PrayerName, Int>) -> Unit,
    onCommunityTimetableEnabled: (Boolean) -> Unit,
    manualFocusActive: Boolean,
    onToggleFocus: () -> Unit,
    onMuteOverlay: (IqamahOverlayState) -> Unit,
    onCloseOverlay: () -> Unit,
    onOpenPrayerDetails: (PrayerTime) -> Unit,
    onClosePrayerDetails: () -> Unit,
    onPrayerDetailsToggle: (LocalDate, PrayerName, String) -> Unit,
    locationRefreshRequest: Int,
    communityRefreshInFlight: Boolean,
    onRefreshCommunityTimetable: () -> Unit
) {
    val lang = state.settings.language
    val needsPlaceSetup = !state.settings.hasChosenPlace || state.locations.none { it.id == state.selectedLocationId }
    var showLocations by rememberSaveable { mutableStateOf(false) }
    var showProfiles by rememberSaveable { mutableStateOf(false) }
    var autoRefreshPending by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(locationRefreshRequest) {
        if (locationRefreshRequest > 0) {
            autoRefreshPending = true
            showLocations = true
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!needsPlaceSetup && screen != Screen.PRAYER_DETAILS) {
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
                        todaySourceKind = todaySourceKind,
                        tomorrowSourceKind = tomorrowSourceKind,
                        contentPadding = padding,
                        onState = onState,
                        onPrayerToggle = onPrayerToggle,
                        focusActive = manualFocusActive,
                        onToggleFocus = onToggleFocus,
                        onShowProfiles = { showProfiles = true },
                        onOpenPrayerDetails = onOpenPrayerDetails
                    )
                    Screen.PRAYER_DETAILS -> prayerDetailsTime?.let { selectedPrayer ->
                        PrayerDetailsScreen(
                            state = state,
                            prayerTime = selectedPrayer,
                            contentPadding = padding,
                            onBack = onClosePrayerDetails,
                            onToggleItem = { itemId ->
                                onPrayerDetailsToggle(
                                    selectedPrayer.time.toLocalDate(),
                                    selectedPrayer.name,
                                    itemId
                                )
                            }
                        )
                    } ?: HomeScreen(
                        state = state,
                        now = now,
                        daily = daily,
                        tomorrow = tomorrow,
                        todaySourceKind = todaySourceKind,
                        tomorrowSourceKind = tomorrowSourceKind,
                        contentPadding = padding,
                        onState = onState,
                        onPrayerToggle = onPrayerToggle,
                        focusActive = manualFocusActive,
                        onToggleFocus = onToggleFocus,
                        onShowProfiles = { showProfiles = true },
                        onOpenPrayerDetails = onOpenPrayerDetails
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
                        today = now.toLocalDate(),
                        contentPadding = padding,
                        onState = onState,
                        onReplaceState = onReplaceState,
                        onApplyPrayerCorrections = onApplyPrayerCorrections,
                        onCommunityTimetableEnabled = onCommunityTimetableEnabled,
                        onShowLocations = { showLocations = true },
                        communityRefreshInFlight = communityRefreshInFlight,
                        onRefreshCommunityTimetable = onRefreshCommunityTimetable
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
                    autoRefresh = autoRefreshPending,
                    onAutoRefreshConsumed = { autoRefreshPending = false },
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

@Composable
private fun screenContentPadding(
    contentPadding: PaddingValues,
    topExtra: Dp = 10.dp,
    bottomExtra: Dp = 18.dp
): PaddingValues {
    val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    return PaddingValues(
        start = 16.dp,
        top = contentPadding.calculateTopPadding() + statusInset + topExtra,
        end = 16.dp,
        bottom = contentPadding.calculateBottomPadding() + bottomExtra
    )
}

private fun prayerTimesSourceLabel(sourceKind: PrayerTimesSourceKind, lang: Language): String {
    return when (sourceKind) {
        PrayerTimesSourceKind.CALCULATED -> Strings.text("calculatedTimings", lang)
        PrayerTimesSourceKind.COMMUNITY_TIMETABLE -> Strings.text("communityTimetableShort", lang)
    }
}

private fun communityTimetableUnavailableText(lang: Language): String {
    return if (lang == Language.EN) {
        "This place has no community timetable yet."
    } else {
        "ഈ GPS സ്ഥലം കമ്മ്യൂണിറ്റി ടൈംടേബിളിൽ ഇല്ല. കണക്കാക്കിയ സമയങ്ങളാണ് തുടരും."
    }
}

private fun communityTimetableErrorText(issue: CommunityTimetableIssue, lang: Language): String {
    return when (issue) {
        CommunityTimetableIssue.ENDPOINT,
        CommunityTimetableIssue.DATE_MISMATCH,
        CommunityTimetableIssue.PARSE -> if (lang == Language.EN) {
            "AzanTimes returned unusable data for today. Retry later; calculated timings stay active."
        } else {
            "AzanTimes ഇന്നത്തേക്ക് ഉപയോഗിക്കാനാകാത്ത ഡാറ്റ നൽകി. വീണ്ടും ശ്രമിക്കുക; കണക്കാക്കിയ സമയങ്ങളാണ് തുടരും."
        }

        CommunityTimetableIssue.NETWORK -> if (lang == Language.EN) {
            "Internet/DNS unavailable. Calculated times are still active. Retry."
        } else {
            "AzanTimes ലഭ്യമല്ല. വീണ്ടും ശ്രമിക്കുക; കണക്കാക്കിയ സമയങ്ങളാണ് തുടരും."
        }

        CommunityTimetableIssue.PLACE_NOT_LISTED -> communityTimetableUnavailableText(lang)
        CommunityTimetableIssue.NONE -> Strings.text("communityTimetableFailed", lang)
    }
}

private fun communityTimetableSavedFallbackText(issue: CommunityTimetableIssue, lang: Language): String {
    return when (issue) {
        CommunityTimetableIssue.ENDPOINT,
        CommunityTimetableIssue.DATE_MISMATCH,
        CommunityTimetableIssue.PARSE -> if (lang == Language.EN) {
            "AzanTimes data could not be used today. Showing the saved community timetable for now."
        } else {
            "AzanTimes ഡാറ്റ ഇന്ന് ഉപയോഗിക്കാനായില്ല. ഇപ്പോൾ സംരക്ഷിച്ച കമ്മ്യൂണിറ്റി ടൈംടേബിൾ കാണിക്കുന്നു."
        }

        CommunityTimetableIssue.NETWORK -> if (lang == Language.EN) {
            "Internet/DNS unavailable. Calculated times are still active. Retry."
        } else {
            "AzanTimes ഇപ്പോൾ ലഭ്യമല്ല. ഇപ്പോൾ സംരക്ഷിച്ച കമ്മ്യൂണിറ്റി ടൈംടേബിൾ കാണിക്കുന്നു."
        }

        CommunityTimetableIssue.PLACE_NOT_LISTED -> if (lang == Language.EN) {
            "This place has no community timetable yet."
        } else {
            "ഈ സ്ഥലം ഇന്ന് പട്ടികയിൽ ഇല്ല. സ്ഥലം മാറ്റുന്നതുവരെ സംരക്ഷിച്ച കമ്മ്യൂണിറ്റി ടൈംടേബിൾ കാണിക്കും."
        }

        CommunityTimetableIssue.NONE -> Strings.text("communityTimetableSavedFallback", lang)
    }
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
    NavigationBar(
        tonalElevation = 0.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        items.forEach { item ->
            NavigationBarItem(
                selected = item.screen == selected,
                onClick = { onSelected(item.screen) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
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
            .padding(screenContentPadding(contentPadding, topExtra = 12.dp)),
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
    todaySourceKind: PrayerTimesSourceKind,
    tomorrowSourceKind: PrayerTimesSourceKind,
    contentPadding: PaddingValues,
    onState: (AppState) -> Unit,
    onPrayerToggle: (LocalDate, PrayerName) -> Unit,
    focusActive: Boolean,
    onToggleFocus: () -> Unit,
    onShowProfiles: () -> Unit,
    onOpenPrayerDetails: (PrayerTime) -> Unit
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
    val dayState = PrayerProgress.dayState(state, now.toLocalDate())
    val completed = dayState.completed
    val missed = dayState.missed
    val importantToday = ImportantDates.activeImportantDate(
        now.toLocalDate(),
        state.settings.hijriManualAdjustment,
        state.settings.hijriOverrides
    )
    val nextUpcomingDate = ImportantDates.nextUpcoming(
        today = now.toLocalDate(),
        manualAdjustmentDays = state.settings.hijriManualAdjustment,
        overrides = state.settings.hijriOverrides
    )

    val nextSourceKind = if (next.time.toLocalDate() == now.toLocalDate()) {
        todaySourceKind
    } else {
        tomorrowSourceKind
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(contentPadding, topExtra = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NextPrayerCard(
                state = state,
                now = now,
                nextPrayer = next,
                hijri = hijri,
                sourceKind = nextSourceKind,
                focusActive = focusActive,
                onToggleFocus = onToggleFocus,
                onOpenPrayerDetails = onOpenPrayerDetails
            )
        }
        item {
            HomeOverviewCard(
                state = state,
                date = now.toLocalDate(),
                completed = completed,
                qiblaBearing = qiblaBearing,
                todaySourceKind = todaySourceKind,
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
        item {
            PersonalInsightsCard(
                state = state,
                today = now.toLocalDate()
            )
        }
        item {
            PrayerTimelineCard(
                state = state,
                now = now,
                daily = daily,
                nextName = next.name,
                currentName = current,
                completed = completed,
                missed = missed,
                onToggle = { onPrayerToggle(now.toLocalDate(), it) }
            )
        }
        item {
            HomeCalendarCard(
                state = state,
                tomorrow = tomorrow,
                importantToday = importantToday,
                nextUpcomingDate = nextUpcomingDate
            )
        }
        if (hijri.month == 9) {
            item {
                RamadanCard(
                    state = state,
                    now = now,
                    daily = daily,
                    onState = onState
                )
            }
        }
        if (now.dayOfWeek == DayOfWeek.FRIDAY) {
            item { JumuahTodayCard(state, onState) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NextPrayerCard(
    state: AppState,
    now: ZonedDateTime,
    nextPrayer: PrayerTime,
    hijri: com.malayaliprayer.app.data.HijriDate,
    sourceKind: PrayerTimesSourceKind,
    focusActive: Boolean,
    onToggleFocus: () -> Unit,
    onOpenPrayerDetails: (PrayerTime) -> Unit
) {
    val lang = state.settings.language
    val profile = state.settings.selectedIqamaProfile
    val iqamah = AlertScheduler.iqamaTime(nextPrayer.name, nextPrayer.time, profile)
    val iqamahDelta = Duration.between(now, iqamah)
    val azanDelta = Duration.between(now, nextPrayer.time)
    val shape = MaterialTheme.shapes.large
    val openLabel = PrayerDetailsGuide.prayerDetailsLabel(lang)
    val focusLabel = localizeText(lang, "Focus mode", "ഫോക്കസ് മോഡ്")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                role = Role.Button,
                onClickLabel = openLabel
            ) {
                onOpenPrayerDetails(nextPrayer)
            }
            .background(heroGradientBrush())
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                shape = shape
            )
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, top = 26.dp, end = 20.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AdaptiveTwoPane(
                first = {
                    SoftLabelPill(
                        text = Strings.text("next", lang),
                        containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                },
                second = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text(
                                        if (focusActive) {
                                            localizeText(lang, "Focus mode on", "ഫോക്കസ് മോഡ് ഓൺ")
                                        } else {
                                            focusLabel
                                        }
                                    )
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            FilledIconButton(
                                onClick = onToggleFocus,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (focusActive) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f)
                                    },
                                    contentColor = if (focusActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    }
                                )
                            ) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = focusLabel
                                )
                            }
                        }
                        SoftLabelPill(
                            text = Formatters.date(now.toLocalDate()),
                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = Formatters.prayerName(nextPrayer.name, lang),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Formatters.duration(azanDelta, lang),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AdaptiveTwoPane(
                first = {
                    GradientInfoTile(
                        label = Strings.text("azan", lang),
                        value = Formatters.time(nextPrayer.time)
                    )
                },
                second = {
                    GradientInfoTile(
                        label = Strings.text("iqamaAt", lang),
                        value = if (iqamahDelta.seconds > 0 && nextPrayer.time.isBefore(now)) {
                            Formatters.shortDuration(iqamahDelta)
                        } else {
                            Formatters.time(iqamah)
                        }
                    )
                }
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftLabelPill(
                    text = Formatters.hijri(hijri, lang),
                    containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
                SoftLabelPill(
                    text = profile.name,
                    containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
                SoftLabelPill(
                    text = prayerTimesSourceLabel(sourceKind, lang),
                    containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
                if (state.settings.showKeralaHijriStatus) {
                    SoftLabelPill(
                        text = Strings.hijriStatus(hijri.status, lang),
                        containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                SoftLabelPill(
                    text = openLabel,
                    containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun HomeOverviewCard(
    state: AppState,
    date: LocalDate,
    completed: Set<PrayerName>,
    qiblaBearing: Double,
    todaySourceKind: PrayerTimesSourceKind,
    onShare: () -> Unit
) {
    val lang = state.settings.language
    val completedCount = completed.size
    val totalCount = PrayerProgress.trackablePrayers.size
    val progressPercent = (PrayerProgress.ratio(completed) * 100f).roundToInt()

    SectionCard(
        title = Strings.text("todaySummary", lang),
        subtitle = Formatters.date(date),
        icon = Icons.Outlined.Info
    ) {
        MetricGrid(
            items = listOf(
                MetricTileData(
                    label = Strings.text("progress", lang),
                    value = "$progressPercent%",
                    supporting = "$completedCount/$totalCount ${Strings.text("completed", lang)}"
                ),
                MetricTileData(
                    label = Strings.text("qiblaShort", lang),
                    value = "${qiblaBearing.roundToInt()} deg",
                    supporting = QiblaCalculator.compassLabel(qiblaBearing)
                )
            )
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactStatusChip(state.settings.selectedIqamaProfile.name)
            CompactStatusChip(Strings.alertMode(state.settings.alertMode, lang))
            CompactStatusChip(prayerTimesSourceLabel(todaySourceKind, lang))
        }
        FilledTonalButton(onClick = onShare, modifier = Modifier.fillMaxWidth()) {
            Text(Strings.text("shareToday", lang))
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
    missed: Set<PrayerName>,
    onToggle: (PrayerName) -> Unit
) {
    val lang = state.settings.language
    val trackable = PrayerProgress.trackablePrayers
    val progress = PrayerProgress.ratio(completed)

    SectionCard(
        title = Strings.text("daily", lang),
        subtitle = "${(progress * 100f).roundToInt()}% ${Strings.text("completed", lang)}",
        icon = Icons.Outlined.Done
    ) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
        Spacer(Modifier.height(8.dp))
        trackable.forEachIndexed { index, prayer ->
            PrayerTimelineRow(
                state = state,
                now = now,
                prayer = daily[prayer] ?: return@forEachIndexed,
                isNext = prayer == nextName,
                isCurrent = prayer == currentName,
                isCompleted = prayer in completed,
                isMissed = prayer in missed,
                onToggle = { onToggle(prayer) }
            )
            if (index != trackable.lastIndex) {
                Spacer(Modifier.height(8.dp))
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
    isMissed: Boolean,
    onToggle: () -> Unit
) {
    val lang = state.settings.language
    val profile = state.settings.selectedIqamaProfile
    val isFridayDhuhr = now.dayOfWeek == DayOfWeek.FRIDAY && prayer.name == PrayerName.DHUHR
    val iqamahTime = AlertScheduler.iqamaTime(prayer.name, prayer.time, profile)
    val accent = when {
        isCompleted -> MaterialTheme.colorScheme.primary
        isMissed -> MaterialTheme.colorScheme.error
        isNext -> MaterialTheme.colorScheme.secondary
        isCurrent -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.outline
    }
    val container = when {
        isCompleted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
        isMissed -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.82f)
        isNext -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f)
        isCurrent -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.82f)
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val status = when {
        isCompleted -> Strings.text("completed", lang)
        isMissed -> Strings.text("missed", lang)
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
            .clickable(onClick = onToggle),
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f)
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.DateRange,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(9.dp).size(18.dp)
                )
            }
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
                    status?.let {
                        SoftLabelPill(
                            text = it,
                            containerColor = accent.copy(alpha = 0.14f),
                            contentColor = accent
                        )
                    }
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = Formatters.time(prayer.time),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (!isCompleted) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RamadanCard(
    state: AppState,
    now: ZonedDateTime,
    daily: DailyPrayerTimes,
    onState: (AppState) -> Unit
) {
    val lang = state.settings.language
    val profile = state.settings.selectedIqamaProfile
    val fajr = daily[PrayerName.FAJR]?.time
    val maghrib = daily[PrayerName.MAGHRIB]?.time
    val isha = daily[PrayerName.ISHA]?.time
    val taraweeh = isha?.plusMinutes(profile.taraweehOffsetMinutes.toLong())
    val checked = AssistantChecklists.checkedRamadanItems(state, now.toLocalDate())
    SectionCard(
        title = Strings.text("ramadan", lang),
        subtitle = localizeText(lang, "Assistant", "അസിസ്റ്റന്റ്"),
        icon = Icons.Outlined.DateRange
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            InfoTile(
                label = "${Strings.text("suhoor", lang)} / ${Formatters.prayerName(PrayerName.FAJR, lang)}",
                value = fajr?.let { Formatters.time(it) } ?: "-",
                supporting = fajr?.let { Formatters.shortDuration(Duration.between(now, it)) },
                modifier = Modifier.weight(1f)
            )
            InfoTile(
                label = "${Strings.text("iftar", lang)} / ${Formatters.prayerName(PrayerName.MAGHRIB, lang)}",
                value = maghrib?.let { Formatters.time(it) } ?: "-",
                supporting = maghrib?.let { Formatters.shortDuration(Duration.between(now, it)) },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = taraweeh?.let {
                "${Strings.text("taraweeh", lang)} ${Formatters.time(it)}"
            } ?: Strings.text("taraweeh", lang),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = localizeText(
                lang,
                en = "Simple checklist",
                ml = "ലളിതമായ checklist"
            ),
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(6.dp))
        AssistantChecklists.ramadanItems().forEach { item ->
            ChecklistToggleRow(
                title = item.title.resolve(lang),
                supporting = item.supporting?.resolve(lang),
                checked = item.id in checked,
                onToggle = {
                    onState(AssistantChecklists.toggleRamadanItem(state, now.toLocalDate(), item.id))
                }
            )
            Spacer(Modifier.height(8.dp))
        }
        ChatGptPromptActionsCard(
            title = LocalizedText(
                en = "Ask ChatGPT",
                ml = "ChatGPT-നോട് ചോദിക്കുക"
            ),
            subtitle = LocalizedText(
                en = "Open a ready-made Ramadan planning prompt.",
                ml = "തയ്യാറായ റമദാൻ പ്ലാനിംഗ് prompt തുറക്കുക."
            ),
            lang = lang,
            framed = false,
            actions = listOf(
                ChatGptPromptFactory.ramadanPlanAction(
                    now = now,
                    daily = daily,
                    profile = profile,
                    method = state.settings.calculationProfile.method,
                    lang = lang
                )
            )
        )
    }
}

@Composable
private fun ChecklistToggleRow(
    title: String,
    supporting: String?,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(title, fontWeight = FontWeight.Medium)
                supporting?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() }
            )
        }
    }
}

@Composable
private fun JumuahTodayCard(state: AppState, onState: (AppState) -> Unit) {
    val lang = state.settings.language
    val profile = state.settings.selectedIqamaProfile
    SectionCard(
        title = Strings.text("jumuah", lang),
        subtitle = profile.name,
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
        Spacer(Modifier.height(8.dp))
        ToggleRow(
            title = Strings.text("surahKahf", lang),
            subtitle = Strings.text("fridayReminders", lang),
            checked = state.settings.jumuahSurahKahfReminderEnabled,
            onChecked = { onState(state.copy(settings = state.settings.copy(jumuahSurahKahfReminderEnabled = it))) }
        )
        ToggleRow(
            title = Strings.text("ghusl", lang),
            subtitle = Strings.text("fridayReminders", lang),
            checked = state.settings.jumuahGhuslReminderEnabled,
            onChecked = { onState(state.copy(settings = state.settings.copy(jumuahGhuslReminderEnabled = it))) }
        )
        ToggleRow(
            title = Strings.text("mosqueDeparture", lang),
            subtitle = Strings.text("fridayReminders", lang),
            checked = state.settings.jumuahDepartureReminderEnabled,
            onChecked = { onState(state.copy(settings = state.settings.copy(jumuahDepartureReminderEnabled = it))) }
        )
    }
}

@Composable
private fun HomeCalendarCard(
    state: AppState,
    tomorrow: DailyPrayerTimes,
    importantToday: com.malayaliprayer.app.data.ImportantDateOccurrence?,
    nextUpcomingDate: com.malayaliprayer.app.data.ImportantDateOccurrence
) {
    val lang = state.settings.language
    val featuredDate = importantToday ?: nextUpcomingDate

    SectionCard(
        title = Strings.text("tomorrow", lang),
        subtitle = Strings.text("importantDates", lang),
        icon = Icons.Outlined.DateRange
    ) {
        AdaptiveTwoPane(
            first = {
                CompactInsetPanel(title = Strings.text("tomorrow", lang)) {
                    tomorrow.prayers
                        .filter { it.name != PrayerName.SUNRISE }
                        .take(3)
                        .forEach { prayer ->
                            InlineKeyValue(
                                label = Formatters.prayerName(prayer.name, lang),
                                value = Formatters.time(prayer.time)
                            )
                        }
                }
            },
            second = {
                CompactInsetPanel(title = Strings.text("importantDates", lang)) {
                    Text(
                        text = if (lang == Language.ML) featuredDate.date.titleMl else featuredDate.date.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Formatters.date(featuredDate.gregorianDate),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatusChip(
                        text = Strings.hijriStatus(featuredDate.status, lang),
                        confirmed = featuredDate.status == HijriStatus.CONFIRMED
                    )
                }
            }
        )
    }
}

@Composable
private fun PrayerAlertControlsCard(state: AppState, onState: (AppState) -> Unit) {
    val lang = state.settings.language
    SectionCard(
        title = Strings.text("prayerAlerts", lang),
        subtitle = Strings.text("prayerAlertsHint", lang),
        icon = Icons.Outlined.Notifications
    ) {
        PrayerName.entries.filter { it != PrayerName.SUNRISE }.forEach { prayer ->
            val preference = state.settings.prayerAlertPreferences[prayer]
                ?: com.malayaliprayer.app.data.PrayerAlertPreference()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                AdaptiveTwoPane(
                    modifier = Modifier.padding(12.dp),
                    first = {
                        Text(
                            text = Formatters.prayerName(prayer, lang),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    },
                    second = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                        ) {
                            CompactAlertToggle(
                                label = Strings.text("azanAlert", lang),
                                checked = preference.azanEnabled,
                                onChecked = {
                                    onState(state.copy(settings = state.settings.copy(
                                        prayerAlertPreferences = state.settings.prayerAlertPreferences + (prayer to preference.copy(azanEnabled = it))
                                    )))
                                }
                            )
                            CompactAlertToggle(
                                label = Strings.text("iqamahAlert", lang),
                                checked = preference.iqamahEnabled,
                                onChecked = {
                                    onState(state.copy(settings = state.settings.copy(
                                        prayerAlertPreferences = state.settings.prayerAlertPreferences + (prayer to preference.copy(iqamahEnabled = it))
                                    )))
                                }
                            )
                        }
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CompactAlertToggle(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun PrayerCorrectionCard(state: AppState, onState: (AppState) -> Unit) {
    val lang = state.settings.language
    SectionCard(
        title = Strings.text("prayerCorrections", lang),
        subtitle = Strings.text("prayerCorrectionsHint", lang),
        icon = Icons.Outlined.Notifications
    ) {
        PrayerName.entries.filter { it != PrayerName.SUNRISE }.forEach { prayer ->
            StepperRow(
                title = Formatters.prayerName(prayer, lang),
                value = (state.settings.prayerCorrectionMinutes[prayer] ?: 0).coerceIn(-10, 10),
                suffix = Strings.text("minutes", lang),
                range = -10..10,
                onValue = { value ->
                    onState(state.copy(settings = state.settings.copy(
                        prayerCorrectionMinutes = state.settings.prayerCorrectionMinutes + (prayer to value.coerceIn(-10, 10))
                    )))
                }
            )
            Spacer(Modifier.height(4.dp))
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
    var showAllDates by rememberSaveable { mutableStateOf(false) }
    val upcomingDates = ImportantDates.upcomingOccurrences(
        today = today,
        manualAdjustmentDays = state.settings.hijriManualAdjustment,
        overrides = state.settings.hijriOverrides
    )
    val nextUpcoming = upcomingDates.first()
    val secondaryDates = upcomingDates.drop(1)
    val visibleDates = if (showAllDates) secondaryDates else secondaryDates.take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { UpcomingDateHeroCard(nextUpcoming, today, lang) }
        item {
            Text(
                text = Strings.text("approx", lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(visibleDates) { occurrence ->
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
        item {
            TextButton(onClick = { showAllDates = !showAllDates }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (showAllDates) Strings.text("close", lang) else Strings.text("importantDates", lang),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        item { PrayerLogCard(state, today) }
    }
}

@Composable
private fun PrayerLogCard(state: AppState, today: LocalDate) {
    val lang = state.settings.language
    val insights = PrayerInsightsEngine.build(state, today)
    val topMissed = insights.missedBreakdown.firstOrNull()?.takeIf { it.second > 0 }
    SectionCard(
        title = localizeText(lang, "Personal insights", "സ്വകാര്യ ഇൻസൈറ്റ്സ്"),
        subtitle = localizeText(lang, "Local-only by default", "സ്വതേ ലോക്കൽ-only"),
        icon = Icons.Outlined.Done
    ) {
        MetricGrid(
            items = listOf(
                MetricTileData("7 ${Strings.text("day", lang)}", "${insights.weekly.completedCount}/${insights.weekly.possibleCount}"),
                MetricTileData("30 ${Strings.text("day", lang)}", "${insights.monthly.completedCount}/${insights.monthly.possibleCount}")
            )
        )
        Spacer(Modifier.height(8.dp))
        InlineKeyValue(
            label = localizeText(lang, "Missed trend", "നഷ്ടമായ പ്രവണതി"),
            value = missedTrendLabel(insights.missedTrend, lang)
        )
        InlineKeyValue(
            label = localizeText(lang, "Most missed", "കൂടുതൽ നഷ്ടമായത്"),
            value = topMissed?.let { "${Formatters.prayerName(it.first, lang)} (${it.second})" }
                ?: localizeText(lang, "None", "ഇല്ല")
        )
        Text(
            text = insights.suggestion.resolve(lang),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(8.dp))
        insights.recentDays.forEach { day ->
            InlineKeyValue(
                label = Formatters.date(day.date),
                value = "${day.completedCount}/${day.totalCount}"
            )
        }
        Spacer(Modifier.height(10.dp))
        AiPromptActionPanel(
            settings = state.settings.aiAssistant,
            lang = lang,
            title = LocalizedText(
                en = "Weekly AI reflection",
                ml = "ആഴ്ചയിലെ AI reflection"
            ),
            subtitle = LocalizedText(
                en = "Optional provider-backed reflection using totals and trends only.",
                ml = "മൊത്തം സംഖ്യകളും പ്രവണതകളും മാത്രം ഉപയോഗിക്കുന്ന ഐച്ഛിക provider-backed reflection."
            ),
            framed = false,
            presets = listOf(
                AiPromptFactory.weeklyInsights(today, insights, lang)
            )
        )
    }
}

@Composable
private fun PersonalInsightsCard(state: AppState, today: LocalDate) {
    PrayerLogCard(state, today)
}

@Composable
private fun UpcomingDateHeroCard(
    occurrence: com.malayaliprayer.app.data.ImportantDateOccurrence,
    today: LocalDate,
    lang: Language
) {
    val daysAway = ChronoUnit.DAYS.between(today, occurrence.gregorianDate)
    val relativeLabel = when (daysAway) {
        0L -> Strings.text("today", lang)
        1L -> Strings.text("tomorrow", lang)
        else -> Formatters.date(occurrence.gregorianDate)
    }
    val title = if (lang == Language.ML) occurrence.date.titleMl else occurrence.date.titleEn
    val note = if (lang == Language.ML) occurrence.date.noteMl else occurrence.date.noteEn

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(heroGradientBrush())
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.large
            )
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = Strings.text("importantDates", lang),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SoftLabelPill(
                    text = relativeLabel,
                    containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
            AdaptiveTwoPane(
                first = {
                    GradientInfoTile(
                        label = Formatters.monthName(occurrence.date.month, lang),
                        value = occurrence.date.day.toString()
                    )
                },
                second = {
                    GradientInfoTile(
                        label = Strings.text("today", lang),
                        value = Formatters.date(occurrence.gregorianDate)
                    )
                }
            )
            Text(
                text = note,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
            )
            SoftLabelPill(
                text = Strings.hijriStatus(occurrence.status, lang),
                containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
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
    SectionCard(
        title = title,
        subtitle = gregorian,
        icon = Icons.Outlined.DateRange
    ) {
        InfoTile(
            label = month,
            value = day.toString(),
            supporting = Strings.hijriStatus(status, lang),
            modifier = Modifier.fillMaxWidth()
        )
        Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = source,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
    val approximateLocation = !hasGpsLocation || state.selectedLocation.isApproximateFallback()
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
        contentPadding = screenContentPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!hasGpsLocation) {
            item {
                SectionCard(
                    title = Strings.text("gpsNeededForQibla", lang),
                    subtitle = Strings.text("qiblaApproxSubtitle", lang),
                    icon = Icons.Outlined.LocationOn
                ) {
                    Text(
                        text = if (state.selectedLocation.isApproximateFallback()) {
                            Strings.text("qiblaApproxFallbackWarning", lang)
                        } else {
                            Strings.text("qiblaSavedPlaceWarning", lang)
                        },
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
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(heroGradientBrush())
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.large
                    )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    SoftLabelPill(
                        text = locationDisplayLabel(state.selectedLocation),
                        containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                    QiblaCompass(
                        bearing = bearing,
                        heading = heading,
                        locked = qiblaLocked,
                        modifier = Modifier.fillMaxWidth(0.82f).aspectRatio(1f)
                    )
                    SoftLabelPill(
                        text = qiblaStatusText(compass, qiblaLocked, lang),
                        containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "${bearing.roundToInt()} deg",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = qiblaOffset?.let { qiblaRelativeText(it, lang) } ?: Strings.text("staticBearing", lang),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                    if (approximateLocation) {
                        Text(
                            text = Strings.text("qiblaApproxBearing", lang),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                    AdaptiveTwoPane(
                        first = {
                            GradientInfoTile(
                                label = Strings.text("bearing", lang),
                                value = "%.1f deg".format(bearing)
                            )
                        },
                        second = {
                            GradientInfoTile(
                                label = Strings.text("distance", lang),
                                value = formatDistanceKm(distanceKm)
                            )
                        }
                    )
                    AdaptiveTwoPane(
                        first = {
                            GradientInfoTile(
                                label = Strings.text("heading", lang),
                                value = heading?.let { "${it.roundToInt()} deg" } ?: Strings.text("waiting", lang)
                            )
                        },
                        second = {
                            GradientInfoTile(
                                label = Strings.text("direction", lang),
                                value = direction
                            )
                        }
                    )
                    if (needsCalibration) {
                        Text(
                            text = Strings.text("calibrateCompass", lang),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                    FilledTonalButton(onClick = onShowLocations) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(Strings.text("updateGps", lang))
                    }
                }
            }
        }
        item {
            SectionCard(
                title = if (hasGpsLocation) Strings.text("qiblaUsesGps", lang) else Strings.text("qiblaUsesPlace", lang),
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
        drawCircle(primary.copy(alpha = 0.10f), radius)
        drawCircle(surface.copy(alpha = 0.92f), radius * 0.86f)
        drawCircle(
            if (locked) primary.copy(alpha = 0.16f) else outline,
            radius * 0.98f,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (locked) 5.dp.toPx() else 2.dp.toPx())
        )
        drawCircle(
            tertiary.copy(alpha = 0.16f),
            radius * 0.70f,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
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
        drawCircle(primary.copy(alpha = 0.22f), radius * 0.16f, center)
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

private fun localizeText(lang: Language, en: String, ml: String): String {
    return if (lang == Language.EN) en else ml
}

private fun missedTrendLabel(trend: MissedTrend, lang: Language): String {
    return when (trend) {
        MissedTrend.IMPROVING -> localizeText(lang, "Improving", "മെച്ചപ്പെടുന്നു")
        MissedTrend.STEADY -> localizeText(lang, "Steady", "സ്ഥിരം")
        MissedTrend.NEEDS_ATTENTION -> localizeText(lang, "Needs attention", "കൂടുതൽ ശ്രദ്ധ വേണം")
    }
}

private fun qiblaRelativeText(offset: Double, lang: Language): String {
    val degrees = abs(offset).roundToInt()
    if (degrees <= 3) return Strings.text("alignedToQibla", lang)
    return when (lang) {
        Language.EN -> if (offset > 0) "Turn right $degrees deg" else "Turn left $degrees deg"
        Language.ML -> if (offset > 0) "$degrees deg à´µà´²à´¤àµà´¤àµ‡à´•àµà´•àµ à´¤à´¿à´°à´¿à´•àµà´•àµà´•" else "$degrees deg à´‡à´Ÿà´¤àµà´¤àµ‡à´•àµà´•àµ à´¤à´¿à´°à´¿à´•àµà´•àµà´•"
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
    today: LocalDate,
    contentPadding: PaddingValues,
    onState: (AppState) -> Unit,
    onReplaceState: (AppState) -> Unit,
    onApplyPrayerCorrections: (Map<PrayerName, Int>) -> Unit,
    onCommunityTimetableEnabled: (Boolean) -> Unit,
    onShowLocations: () -> Unit,
    communityRefreshInFlight: Boolean,
    onRefreshCommunityTimetable: () -> Unit
) {
    val lang = state.settings.language
    val settings = state.settings
    val activeProfile = settings.selectedIqamaProfile
    var showAdvanced by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SettingsOverviewCard(state) }
        item {
            SettingsGroupLabel(
                title = localizeText(lang, "Prayer method & timings", "നമസ്കാര രീതി & സമയങ്ങൾ"),
                subtitle = localizeText(lang, "Method, place, community timetable, and manual corrections.", "രീതി, സ്ഥലം, കമ്മ്യൂണിറ്റി ടൈംടേബിൾ, കൈയേറ്റ തിരുത്തലുകൾ.")
            )
        }
        item {
            SectionCard(Strings.text("calculation", lang), Strings.text("methodHint", lang), Icons.Outlined.Settings) {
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
            CommunityTimetableCard(
                state = state,
                refreshing = communityRefreshInFlight,
                showAdvanced = showAdvanced,
                onEnabledChange = onCommunityTimetableEnabled,
                onRefresh = onRefreshCommunityTimetable
            )
        }
        item { PrayerCorrectionCard(state, onState) }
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
            SettingsGroupLabel(
                title = localizeText(lang, "Alerts & focus", "അലർട്ടുകൾ & ഫോക്കസ്"),
                subtitle = localizeText(lang, "Choose reminders and prayer-by-prayer alert behavior.", "റിമൈൻഡറുകളും ഓരോ നമസ്കാരത്തിന്റെയും അലർട്ട് രീതിയും തിരഞ്ഞെടുക്കുക.")
            )
        }
        item {
            SectionCard(Strings.text("sound", lang), Strings.text("alertsHint", lang), Icons.Outlined.Notifications) {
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
        item { PrayerAlertControlsCard(state, onState) }
        item {
            SettingsGroupLabel(
                title = localizeText(lang, "Mosque / Iqamah", "മസ്ജിദ് / ഇഖാമ"),
                subtitle = localizeText(lang, "Pick a prayer profile and adjust iqamah offsets or fixed times.", "ഒരു പ്രൊഫൈൽ തിരഞ്ഞെടുക്കുകയും ഇഖാമ offset അല്ലെങ്കിൽ സ്ഥിരസമയം ക്രമീകരിക്കുകയും ചെയ്യുക.")
            )
        }
        item {
            SectionCard(Strings.text("iqama", lang), Strings.text("iqamahHint", lang), Icons.Outlined.DateRange) {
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
        item { MosquePresetCard(state, activeProfile, onState) }
        item {
            SettingsGroupLabel(
                title = localizeText(lang, "Ramadan / Friday", "റമദാൻ / വെള്ളി"),
                subtitle = localizeText(lang, "Seasonal reminders, Friday prep, Hijri status, and optional fasting alerts.", "സീസണൽ റിമൈൻഡറുകൾ, വെള്ളിയാഴ്ച ഒരുക്കങ്ങൾ, ഹിജ്റി നില, ഐച്ഛിക നോമ്പ് അലർട്ടുകൾ.")
            )
        }
        item { RamadanSettingsCard(state, onState) }
        item { FridayReminderSettingsCard(state, onState) }
        item { SunnahFastingSettingsCard(state, onState) }
        item {
            SectionCard(Strings.text("hijri", lang), Strings.text("hijriHint", lang), Icons.Outlined.DateRange) {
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
                    suffix = Strings.text("day", lang),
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
                    title = Strings.text("dayBefore", lang),
                    subtitle = Strings.text("importantDates", lang),
                    checked = settings.importantDateAlertDayBefore,
                    onChecked = { onState(state.copy(settings = settings.copy(importantDateAlertDayBefore = it))) }
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = Strings.text("dayOf", lang),
                    subtitle = Strings.text("importantDates", lang),
                    checked = settings.importantDateAlertDayOf,
                    onChecked = { onState(state.copy(settings = settings.copy(importantDateAlertDayOf = it))) }
                )
            }
        }
        item {
            SettingsGroupLabel(
                title = localizeText(lang, "AI assistant", "AI അസിസ്റ്റന്റ്"),
                subtitle = localizeText(lang, "Optional provider setup and manual prayer-time verification.", "ഐച്ഛിക provider ക്രമീകരണവും കൈയേറ്റ നമസ്കാരസമയം പരിശോധനയും.")
            )
        }
        item {
            AiAssistantSettingsCard(
                settings = state.settings.aiAssistant,
                lang = lang,
                onSettingsChanged = { onState(state.copy(settings = settings.copy(aiAssistant = it))) }
            )
        }
        item {
            AiLocationVerificationCard(
                state = state,
                today = today,
                showAdvanced = showAdvanced,
                onApplyCorrections = onApplyPrayerCorrections
            )
        }
        item {
            SettingsGroupLabel(
                title = localizeText(lang, "Appearance / language", "അപിയറൻസ് / ഭാഷ"),
                subtitle = localizeText(lang, "Keep the app readable in English or Malayalam.", "ആപ്പ് ഇംഗ്ലീഷിലോ മലയാളത്തിലോ സൗകര്യമായി ഉപയോഗിക്കുക.")
            )
        }
        item {
            SectionCard(Strings.text("language", lang), Strings.text("languageHint", lang), Icons.Outlined.Person) {
                SelectableChips(
                    options = listOf(Language.EN to "English", Language.ML to "Malayalam"),
                    selected = settings.language,
                    onSelected = { onState(state.copy(settings = settings.copy(language = it))) }
                )
            }
        }
        item {
            AdvancedSettingsToggle(
                expanded = showAdvanced,
                lang = lang,
                onToggle = { showAdvanced = !showAdvanced }
            )
        }
        if (showAdvanced) {
            item { HijriImportCard(state, onState) }
            item { BackupRestoreCard(state, onReplaceState) }
            item { SourcesCard(state) }
        }
    }
}

@Composable
private fun SettingsOverviewCard(state: AppState) {
    val lang = state.settings.language
    SectionCard(
        title = Strings.text("settings", lang),
        subtitle = Strings.text("keralaProfile", lang),
        icon = Icons.Outlined.Settings
    ) {
        MetricGrid(
            items = listOf(
                MetricTileData(Strings.text("language", lang), if (state.settings.language == Language.EN) "English" else "Malayalam"),
                MetricTileData(Strings.text("method", lang), Strings.method(state.settings.calculationProfile.method, lang)),
                MetricTileData(Strings.text("iqama", lang), state.settings.selectedIqamaProfile.name),
                MetricTileData(Strings.text("yourPlace", lang), locationDisplayLabel(state.selectedLocation))
            )
        )
    }
}

@Composable
private fun CommunityTimetableCard(
    state: AppState,
    refreshing: Boolean,
    showAdvanced: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onRefresh: () -> Unit
) {
    val lang = state.settings.language
    val timetable = state.communityTimetable
    val today = LocalDate.now(safeZone(state.selectedLocation.timeZoneId))
    val fingerprint = state.selectedLocation.communityTimetableFingerprint()
    val hasCachedToday = timetable.enabled &&
        timetable.cachedDate == today.toString() &&
        timetable.cachedLocationFingerprint == fingerprint
    val matchesTrustedCalculation = if (hasCachedToday) {
        timetable.matchesTrustedCalculation(
            date = today,
            location = state.selectedLocation,
            method = state.settings.calculationProfile.method,
            correctionMinutes = state.settings.prayerCorrectionMinutes
        )
    } else {
        false
    }
    val sourceActive = hasCachedToday
    val lastUpdatedText = timetable.lastFetchedAt.takeIf { it.isNotBlank() }?.let { raw ->
        runCatching {
            val parsed = ZonedDateTime.parse(raw)
            "${Formatters.date(parsed.toLocalDate())} ${Formatters.time(parsed)}"
        }.getOrDefault(raw)
    }
    val statusText = when {
        !timetable.enabled -> Strings.text("calculatedTimingsDefault", lang)
        refreshing -> localizeText(lang, "Checking community timings...", "കമ്മ്യൂണിറ്റി സമയം പരിശോധിക്കുന്നു...")
        sourceActive && timetable.status == com.malayaliprayer.app.data.CommunityTimetableStatus.ERROR ->
            localizeText(lang, "Using saved community timings", "സംരക്ഷിച്ച കമ്മ്യൂണിറ്റി സമയങ്ങളാണ് ഉപയോഗിക്കുന്നത്")
        sourceActive && matchesTrustedCalculation -> localizeText(lang, "Timings already correct", "സമയങ്ങൾ ഇതിനകം ശരിയാണ്")
        sourceActive -> localizeText(lang, "Community timings active", "കമ്മ്യൂണിറ്റി സമയം സജീവമാണ്")
        timetable.status == com.malayaliprayer.app.data.CommunityTimetableStatus.UNAVAILABLE &&
            timetable.lastAttemptLocationFingerprint == fingerprint ->
            communityTimetableUnavailableText(lang)
        timetable.status == com.malayaliprayer.app.data.CommunityTimetableStatus.ERROR &&
            timetable.lastAttemptLocationFingerprint == fingerprint ->
            localizeText(lang, "Couldn't refresh now. Using calculated timings.", "ഇപ്പോൾ റിഫ്രെഷ് ചെയ്യാനായില്ല. കണക്കാക്കിയ സമയങ്ങളാണ് ഉപയോഗിക്കുന്നത്.")
        else -> Strings.text("calculatedTimingsActive", lang)
    }
    SectionCard(
        Strings.text("prayerTimesSource", lang),
        prayerTimesSourceLabel(
            if (hasCachedToday) PrayerTimesSourceKind.COMMUNITY_TIMETABLE else PrayerTimesSourceKind.CALCULATED,
            lang
        ),
        Icons.Outlined.DateRange
    ) {
        ToggleRow(
            title = Strings.text("communityTimetableTitle", lang),
            subtitle = Strings.text("communityTimetableHint", lang),
            checked = timetable.enabled,
            onChecked = onEnabledChange
        )
        if (timetable.enabled) {
            Spacer(Modifier.height(8.dp))
            if (sourceActive) {
                CompactStatusChip(Strings.text("communityTimetableShort", lang))
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = statusText,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            FilledTonalButton(
                onClick = onRefresh,
                enabled = !refreshing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (refreshing) {
                        Strings.text("communityTimetableRefreshing", lang)
                    } else {
                        Strings.text("refreshCommunityTimetable", lang)
                    }
                )
            }
            if (showAdvanced) {
                if (lastUpdatedText != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${Strings.text("lastUpdated", lang)}: $lastUpdatedText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (timetable.sourceIdentifier.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Source: ${timetable.sourceIdentifier}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (timetable.lastErrorMessage.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = timetable.lastErrorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AdvancedSettingsToggle(
    expanded: Boolean,
    lang: Language,
    onToggle: () -> Unit
) {
    SectionCard(Strings.text("advanced", lang), Strings.text("advancedDataTools", lang), Icons.Outlined.Settings) {
        Text(
            text = Strings.text("advancedDataToolsHint", lang),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FilledTonalButton(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
            Text(if (expanded) Strings.text("hideAdvanced", lang) else Strings.text("showAdvanced", lang))
        }
    }
}

@Composable
private fun RamadanSettingsCard(state: AppState, onState: (AppState) -> Unit) {
    val lang = state.settings.language
    val settings = state.settings
    val ramadanProfile = settings.iqamaProfiles.firstOrNull { it.type == IqamaProfileType.RAMADAN }
    SectionCard(Strings.text("ramadanMode", lang), Strings.text("ramadanModeHint", lang), Icons.Outlined.DateRange) {
        SelectableChips(
            options = listOf(
                RamadanReminderMode.AUTO_RAMADAN to Strings.text("autoInRamadan", lang),
                RamadanReminderMode.ALWAYS to Strings.text("always", lang),
                RamadanReminderMode.OFF to Strings.text("off", lang)
            ),
            selected = settings.ramadanReminderMode,
            onSelected = { onState(state.copy(settings = settings.copy(ramadanReminderMode = it))) }
        )
        ToggleRow(
            title = Strings.text("taraweehReminder", lang),
            subtitle = Strings.text("taraweehReminderHint", lang),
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
            Text(Strings.text("useRamadanProfile", lang))
        }
    }
}

@Composable
private fun FridayReminderSettingsCard(state: AppState, onState: (AppState) -> Unit) {
    val lang = state.settings.language
    val profile = state.settings.selectedIqamaProfile
    SectionCard(
        title = Strings.text("fridayReminders", lang),
        subtitle = "${Strings.text("jumuahTime", lang)} ${profile.jumuahTime}",
        icon = Icons.Outlined.DateRange
    ) {
        InfoTile(
            label = Strings.text("khutbahReminder", lang),
            value = "${profile.khutbahReminderMinutes} ${Strings.text("minutes", lang)}",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        ToggleRow(
            title = Strings.text("surahKahf", lang),
            subtitle = Strings.text("fridayReminders", lang),
            checked = state.settings.jumuahSurahKahfReminderEnabled,
            onChecked = { onState(state.copy(settings = state.settings.copy(jumuahSurahKahfReminderEnabled = it))) }
        )
        Spacer(Modifier.height(8.dp))
        ToggleRow(
            title = Strings.text("ghusl", lang),
            subtitle = Strings.text("fridayReminders", lang),
            checked = state.settings.jumuahGhuslReminderEnabled,
            onChecked = { onState(state.copy(settings = state.settings.copy(jumuahGhuslReminderEnabled = it))) }
        )
        Spacer(Modifier.height(8.dp))
        ToggleRow(
            title = Strings.text("mosqueDeparture", lang),
            subtitle = Strings.text("fridayReminders", lang),
            checked = state.settings.jumuahDepartureReminderEnabled,
            onChecked = { onState(state.copy(settings = state.settings.copy(jumuahDepartureReminderEnabled = it))) }
        )
    }
}

@Composable
private fun SunnahFastingSettingsCard(state: AppState, onState: (AppState) -> Unit) {
    val lang = state.settings.language
    val settings = state.settings
    SectionCard(Strings.text("sunnahFasting", lang), Strings.text("sunnahFastingHint", lang), Icons.Outlined.DateRange) {
        ToggleRow(
            title = Strings.text("mondayThursday", lang),
            subtitle = Strings.text("fastingReminderAt", lang),
            checked = settings.mondayThursdayFastingReminderEnabled,
            onChecked = { onState(state.copy(settings = settings.copy(mondayThursdayFastingReminderEnabled = it))) }
        )
        Spacer(Modifier.height(8.dp))
        ToggleRow(
            title = Strings.text("ayyamAlBid", lang),
            subtitle = Strings.text("ayyamAlBidHint", lang),
            checked = settings.ayyamAlBidFastingReminderEnabled,
            onChecked = { onState(state.copy(settings = settings.copy(ayyamAlBidFastingReminderEnabled = it))) }
        )
    }
}

@Composable
private fun HijriImportCard(state: AppState, onState: (AppState) -> Unit) {
    val context = LocalContext.current
    val lang = state.settings.language
    var raw by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    SectionCard(Strings.text("keralaHijriImport", lang), Strings.text("manualMonthOverrides", lang), Icons.Outlined.DateRange) {
        val importedCount = state.settings.hijriOverrides.size
        Text(
            text = if (importedCount == 0) {
                Strings.text("noImportedOverrides", lang)
            } else {
                "$importedCount ${Strings.text("overridesFrom", lang)} ${state.settings.hijriImportSourceLabel.ifBlank { Strings.text("manualImport", lang) }}"
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (state.settings.hijriImportTimestamp.isNotBlank()) {
            Text(
                text = "${Strings.text("lastImport", lang)}: ${state.settings.hijriImportTimestamp}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        OutlinedTextField(
            value = raw,
            onValueChange = { raw = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
            label = { Text(Strings.text("pasteJson", lang)) },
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
                            message = "${Strings.text("imported", lang)} ${result.overrides.size} ${Strings.text("overrides", lang)}."
                        }
                        .onFailure { message = it.message ?: Strings.text("importFailed", lang) }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(Strings.text("import", lang))
            }
            OutlinedButton(
                onClick = {
                    shareText(
                        context,
                        Strings.text("keralaHijriImport", lang),
                        KeralaHijriImport.export(state.settings.hijriOverrides, state.settings.hijriImportSourceLabel)
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(Strings.text("export", lang))
            }
        }
        if (message.isNotBlank()) {
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MosqueProfileDetails(state: AppState, profile: IqamaProfile, onState: (AppState) -> Unit) {
    val lang = state.settings.language
    var nameText by rememberSaveable(profile.id, profile.name) { mutableStateOf(profile.name) }
    OutlinedTextField(
        value = nameText,
        onValueChange = { next ->
            nameText = next.take(40)
            updateProfile(state, profile.copy(name = nameText.ifBlank { "My Mosque" }), onState)
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(localizeText(lang, "Mosque name", "മസ്ജിദ് പേര്")) },
        singleLine = true
    )
    Text(
        text = localizeText(
            lang,
            "Fixed times here are used everywhere in the app.",
            "ഇവിടെയുള്ള സ്ഥിരസമയങ്ങൾ ആപ്പിലുടനീളം ഉപയോഗിക്കും."
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun BackupRestoreCard(state: AppState, onState: (AppState) -> Unit) {
    val context = LocalContext.current
    val lang = state.settings.language
    var raw by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    SectionCard(Strings.text("backupRestore", lang), Strings.text("settingsProfilesLogs", lang), Icons.Outlined.Info) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    shareText(context, Strings.text("backupRestore", lang), AppPreferences(context).exportState(state))
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(Strings.text("shareBackup", lang))
            }
            OutlinedButton(
                onClick = {
                    runCatching { AppPreferences(context).importState(raw) }
                        .onSuccess {
                            onState(it)
                            message = Strings.text("backupRestored", lang)
                        }
                        .onFailure { message = it.message ?: Strings.text("restoreFailed", lang) }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(Strings.text("restore", lang))
            }
        }
        OutlinedTextField(
            value = raw,
            onValueChange = { raw = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
            label = { Text(Strings.text("pasteBackupJson", lang)) },
            minLines = 3
        )
        if (message.isNotBlank()) {
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SourcesCard(state: AppState) {
    val lang = state.settings.language
    SectionCard(Strings.text("sources", lang), Strings.text("sourcesHint", lang), Icons.Outlined.Info) {
        val hijriSource = state.settings.hijriImportSourceLabel.ifBlank {
            Strings.text("hijriBundledSource", lang)
        }
        Text(Strings.text("sourcePrayerTimes", lang))
        Text("${Strings.text("hijri", lang)}: $hijriSource.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(Strings.text("sourceQibla", lang), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(Strings.text("sourceBattery", lang), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = if (SystemAlertScheduler.canScheduleExact(LocalContext.current)) {
                Strings.text("alarmsExact", lang)
            } else {
                Strings.text("alarmsInexact", lang)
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
    autoRefresh: Boolean,
    onAutoRefreshConsumed: () -> Unit,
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
            autoRefresh = autoRefresh,
            onAutoRefreshConsumed = onAutoRefreshConsumed,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun LocationChooserContent(
    state: AppState,
    onState: (AppState) -> Unit,
    autoRefresh: Boolean = false,
    onAutoRefreshConsumed: () -> Unit = {},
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

    fun openLocationSettings() {
        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }

    fun useApproximateKerala() {
        saveLocation(approximateKeralaFallbackLocation())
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
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(autoRefresh) {
        if (autoRefresh) {
            onAutoRefreshConsumed()
            useGps()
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
            if (it == Strings.text("gpsNoFix", lang)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { useGps() }, modifier = Modifier.weight(1f)) {
                        Text(Strings.text("retryGps", lang), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(onClick = { openLocationSettings() }, modifier = Modifier.weight(1f)) {
                        Text(Strings.text("openSettings", lang), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (it == Strings.text("gpsNoFix", lang) || it == Strings.text("gpsPermissionDenied", lang)) {
                FilledTonalButton(onClick = { useApproximateKerala() }, modifier = Modifier.fillMaxWidth()) {
                    Text(Strings.text("useApproxKerala", lang))
                }
                Text(
                    text = Strings.text("approxKeralaWarning", lang),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    currentGps?.let { location ->
        SectionCard(Strings.text("gpsCurrent", lang), locationDisplayLabel(location), Icons.Outlined.CheckCircle) {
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

private const val APPROX_KERALA_LOCATION_ID = "approx-kerala-default"

private fun approximateKeralaFallbackLocation(): LocationProfile {
    return LocationProfile(
        id = APPROX_KERALA_LOCATION_ID,
        name = "Kerala approximate",
        latitude = 10.8505,
        longitude = 76.2711,
        sourceLabel = "Approximate Kerala fallback; update GPS when available"
    )
}

private fun LocationProfile.isDistrictFallback(): Boolean {
    return sourceLabel.contains("district", ignoreCase = true)
}

private fun LocationProfile.isApproximateFallback(): Boolean {
    return id == APPROX_KERALA_LOCATION_ID || sourceLabel.contains("approximate", ignoreCase = true)
}

private fun LocationProfile.isGpsLocation(): Boolean {
    return id == GPS_LOCATION_ID || sourceLabel.contains("GPS", ignoreCase = true)
}

private fun locationDisplayLabel(location: LocationProfile): String {
    val name = location.name.trim()
    return if (name.isNotBlank() && !name.matches(Regex(".*[-+]?\\d{1,2}\\.\\d{3,}.*"))) name else "Current place"
}

private fun locationTrustLabel(location: LocationProfile, lang: Language): String {
    return when {
        location.isApproximateFallback() -> Strings.text("approxKeralaWarning", lang)
        location.isGpsLocation() -> Strings.text("gpsPlaceVerified", lang)
        else -> Strings.text("placeSettingsHint", lang)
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
                Text(locationDisplayLabel(location), fontWeight = FontWeight.SemiBold)
                Text(
                    text = locationTrustLabel(location, lang),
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

private data class MetricTileData(
    val label: String,
    val value: String,
    val supporting: String? = null
)

@Composable
private fun heroGradientBrush(): Brush {
    return Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.secondary
        )
    )
}

@Composable
private fun AdaptiveTwoPane(
    modifier: Modifier = Modifier,
    spacing: androidx.compose.ui.unit.Dp = 10.dp,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth < 320.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                first()
                second()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                Box(modifier = Modifier.weight(1f)) { first() }
                Box(modifier = Modifier.weight(1f)) { second() }
            }
        }
    }
}

@Composable
private fun SoftLabelPill(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(shape = CircleShape, color = containerColor) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GradientInfoTile(label: String, value: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetricGrid(items: List<MetricTileData>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { row ->
            if (row.size == 1) {
                MetricTile(row.first())
            } else {
                AdaptiveTwoPane(
                    first = { MetricTile(row[0]) },
                    second = { MetricTile(row[1]) }
                )
            }
        }
    }
}

@Composable
private fun MetricTile(data: MetricTileData) {
    InfoTile(
        label = data.label,
        value = data.value,
        supporting = data.supporting,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun CompactInsetPanel(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                content()
            }
        )
    }
}

@Composable
private fun InlineKeyValue(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(8.dp).size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (subtitle.isNotBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
private fun SettingsGroupLabel(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InfoTile(
    label: String,
    value: String,
    supporting: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 68.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            supporting?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
    FlowRow(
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Switch(checked = checked, onCheckedChange = onChecked)
        }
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
    AdaptiveTwoPane(
        first = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("$value $suffix", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        },
        second = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onValue((value - 1).coerceIn(range.first, range.last)) },
                    enabled = value > range.first,
                    modifier = Modifier.size(40.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("-", fontSize = 20.sp)
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    modifier = Modifier.width(54.dp).height(40.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(value.toString(), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(8.dp))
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
    )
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
