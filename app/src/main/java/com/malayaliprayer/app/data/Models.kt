package com.malayaliprayer.app.data

import java.time.ZonedDateTime
import java.time.LocalDate

enum class Language {
    EN,
    ML
}

enum class PrayerName {
    FAJR,
    SUNRISE,
    DHUHR,
    ASR,
    MAGHRIB,
    ISHA
}

enum class CalculationMethod(
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaFixedMinutes: Int?,
    val asrShadowFactor: Double
) {
    SHAFI(
        fajrAngle = 18.0,
        ishaAngle = 17.0,
        ishaFixedMinutes = null,
        asrShadowFactor = 1.0
    ),
    HANAFI(
        fajrAngle = 18.0,
        ishaAngle = 17.0,
        ishaFixedMinutes = null,
        asrShadowFactor = 2.0
    ),
    SALAFI(
        fajrAngle = 18.5,
        ishaAngle = null,
        ishaFixedMinutes = 90,
        asrShadowFactor = 1.0
    )
}

enum class AlertMode {
    BEEP,
    VIBRATE,
    BOTH,
    SILENT
}

data class PrayerAlertPreference(
    val azanEnabled: Boolean = true,
    val iqamahEnabled: Boolean = true
)

enum class IqamaProfileType {
    HOME,
    MOSQUE,
    OFFICE,
    RAMADAN,
    FRIDAY
}

enum class HijriStatus {
    CONFIRMED,
    ESTIMATED
}

enum class RamadanReminderMode {
    OFF,
    AUTO_RAMADAN,
    ALWAYS
}

enum class AiProvider {
    OPENAI,
    GEMINI,
    ANTHROPIC,
    OPENROUTER,
    CUSTOM_OPENAI
}

enum class CommunityTimetableStatus {
    IDLE,
    AVAILABLE,
    UNAVAILABLE,
    ERROR
}

enum class CommunityTimetableIssue {
    NONE,
    PLACE_NOT_LISTED,
    NETWORK,
    ENDPOINT,
    PARSE,
    DATE_MISMATCH
}

data class LocationProfile(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String = "Asia/Kolkata",
    val sourceLabel: String = "Kerala district preset"
)

data class CalculationProfile(
    val method: CalculationMethod = CalculationMethod.SHAFI
)

data class IqamaProfile(
    val id: String,
    val name: String,
    val type: IqamaProfileType,
    val offsetsMinutes: Map<PrayerName, Int> = defaultIqamaOffsets,
    val fixedIqamaTimes: Map<PrayerName, String> = emptyMap(),
    val jumuahTime: String = "13:15",
    val khutbahReminderMinutes: Int = 15,
    val taraweehOffsetMinutes: Int = 20,
    val mosqueLocationId: String? = null
)

data class AppSettings(
    val language: Language = Language.EN,
    val hasChosenPlace: Boolean = false,
    val calculationProfile: CalculationProfile = CalculationProfile(),
    val alertMode: AlertMode = AlertMode.BEEP,
    val prayerAlertPreferences: Map<PrayerName, PrayerAlertPreference> = defaultPrayerAlertPreferences,
    val prayerCorrectionMinutes: Map<PrayerName, Int> = defaultPrayerCorrectionMinutes,
    val selectedIqamaProfileId: String = defaultIqamaProfiles.first().id,
    val iqamaProfiles: List<IqamaProfile> = defaultIqamaProfiles,
    val preAzanReminderMinutes: Int = 10,
    val hijriManualAdjustment: Int = 0,
    val showKeralaHijriStatus: Boolean = true,
    val importantDateAlertsEnabled: Boolean = true,
    val importantDateAlertDayBefore: Boolean = true,
    val importantDateAlertDayOf: Boolean = true,
    val onboardingDismissed: Boolean = false,
    val ramadanReminderMode: RamadanReminderMode = RamadanReminderMode.AUTO_RAMADAN,
    val taraweehReminderEnabled: Boolean = true,
    val mondayThursdayFastingReminderEnabled: Boolean = false,
    val ayyamAlBidFastingReminderEnabled: Boolean = false,
    val jumuahSurahKahfReminderEnabled: Boolean = false,
    val jumuahGhuslReminderEnabled: Boolean = false,
    val jumuahDepartureReminderEnabled: Boolean = false,
    val aiAssistant: AiAssistantSettings = AiAssistantSettings(),
    val hijriOverrides: List<KeralaHijriOverride> = emptyList(),
    val hijriImportSourceLabel: String = "",
    val hijriImportTimestamp: String = ""
) {
    val beepEnabled: Boolean
        get() = alertMode == AlertMode.BEEP || alertMode == AlertMode.BOTH

    val selectedIqamaProfile: IqamaProfile
        get() = iqamaProfiles.firstOrNull { it.id == selectedIqamaProfileId } ?: iqamaProfiles.first()
}

data class AiAssistantSettings(
    val enabled: Boolean = false,
    val provider: AiProvider = AiProvider.OPENAI,
    val model: String = "gpt-4.1-mini",
    val customBaseUrl: String = ""
)

data class AppState(
    val locations: List<LocationProfile> = defaultLocations,
    val selectedLocationId: String = defaultLocations.first().id,
    val settings: AppSettings = AppSettings(),
    val communityTimetable: CommunityTimetableState = CommunityTimetableState(),
    val completedPrayers: Map<String, Set<PrayerName>> = emptyMap(),
    val missedPrayers: Map<String, Set<PrayerName>> = emptyMap(),
    val prayerDetailsChecks: Map<String, Set<String>> = emptyMap(),
    val assistantChecks: Map<String, Set<String>> = emptyMap()
) {
    val selectedLocation: LocationProfile
        get() = locations.firstOrNull { it.id == selectedLocationId } ?: locations.first()
}

data class CommunityTimetableState(
    val enabled: Boolean = false,
    val status: CommunityTimetableStatus = CommunityTimetableStatus.IDLE,
    val issue: CommunityTimetableIssue = CommunityTimetableIssue.NONE,
    val lastAttemptDate: String = "",
    val lastAttemptLocationFingerprint: String = "",
    val lastAttemptPlaceLabel: String = "",
    val matchedLocationLabel: String = "",
    val sourceIdentifier: String = "",
    val cachedLocationFingerprint: String = "",
    val cachedDate: String = "",
    val subh: String = "",
    val sunrise: String = "",
    val duhr: String = "",
    val asar: String = "",
    val maghrib: String = "",
    val isha: String = "",
    val lastFetchedAt: String = "",
    val lastErrorMessage: String = ""
)

data class PrayerTime(
    val name: PrayerName,
    val time: ZonedDateTime
)

data class DailyPrayerTimes(
    val prayers: List<PrayerTime>
) {
    operator fun get(name: PrayerName): PrayerTime? = prayers.firstOrNull { it.name == name }
}

data class HijriDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val status: HijriStatus = HijriStatus.ESTIMATED,
    val sourceLabel: String = "Civil/tabular Hijri estimate"
)

data class KeralaHijriOverride(
    val hijriYear: Int,
    val hijriMonth: Int,
    val gregorianStart: LocalDate,
    val sourceLabel: String,
    val status: HijriStatus = HijriStatus.CONFIRMED
)

data class ImportantDate(
    val titleEn: String,
    val titleMl: String,
    val month: Int,
    val day: Int,
    val noteEn: String,
    val noteMl: String
)

data class ImportantDateOccurrence(
    val date: ImportantDate,
    val gregorianDate: java.time.LocalDate,
    val status: HijriStatus,
    val sourceLabel: String
)

val defaultIqamaOffsets = mapOf(
    PrayerName.FAJR to 20,
    PrayerName.DHUHR to 15,
    PrayerName.ASR to 15,
    PrayerName.MAGHRIB to 5,
    PrayerName.ISHA to 15
)

val mainPrayerNames = PrayerName.entries.filter { it != PrayerName.SUNRISE }

val defaultPrayerAlertPreferences = mainPrayerNames.associateWith { PrayerAlertPreference() }

val defaultPrayerCorrectionMinutes = mainPrayerNames.associateWith { 0 }

val defaultIqamaProfiles = listOf(
    IqamaProfile(
        id = "home",
        name = "Home",
        type = IqamaProfileType.HOME,
        offsetsMinutes = defaultIqamaOffsets
    ),
    IqamaProfile(
        id = "mosque",
        name = "Mosque",
        type = IqamaProfileType.MOSQUE,
        offsetsMinutes = mapOf(
            PrayerName.FAJR to 25,
            PrayerName.DHUHR to 15,
            PrayerName.ASR to 15,
            PrayerName.MAGHRIB to 5,
            PrayerName.ISHA to 15
        )
    ),
    IqamaProfile(
        id = "office",
        name = "Office",
        type = IqamaProfileType.OFFICE,
        offsetsMinutes = mapOf(
            PrayerName.FAJR to 20,
            PrayerName.DHUHR to 10,
            PrayerName.ASR to 10,
            PrayerName.MAGHRIB to 5,
            PrayerName.ISHA to 15
        )
    ),
    IqamaProfile(
        id = "ramadan",
        name = "Ramadan",
        type = IqamaProfileType.RAMADAN,
        offsetsMinutes = defaultIqamaOffsets + (PrayerName.ISHA to 20),
        taraweehOffsetMinutes = 25
    ),
    IqamaProfile(
        id = "friday",
        name = "Friday",
        type = IqamaProfileType.FRIDAY,
        offsetsMinutes = defaultIqamaOffsets,
        jumuahTime = "13:15",
        khutbahReminderMinutes = 15
    )
)

val defaultLocations = listOf(
    LocationProfile("tvm", "Thiruvananthapuram", 8.5241, 76.9366),
    LocationProfile("kollam", "Kollam", 8.8932, 76.6141),
    LocationProfile("pathanamthitta", "Pathanamthitta", 9.2648, 76.7870),
    LocationProfile("alappuzha", "Alappuzha", 9.4981, 76.3388),
    LocationProfile("kottayam", "Kottayam", 9.5916, 76.5222),
    LocationProfile("idukki", "Idukki", 9.8498, 76.9688),
    LocationProfile("kochi", "Ernakulam / Kochi", 9.9312, 76.2673),
    LocationProfile("thrissur", "Thrissur", 10.5276, 76.2144),
    LocationProfile("palakkad", "Palakkad", 10.7867, 76.6548),
    LocationProfile("malappuram", "Malappuram", 11.0510, 76.0711),
    LocationProfile("kozhikode", "Kozhikode", 11.2588, 75.7804),
    LocationProfile("wayanad", "Wayanad", 11.6854, 76.1320),
    LocationProfile("kannur", "Kannur", 11.8745, 75.3704),
    LocationProfile("kasaragod", "Kasaragod", 12.4996, 74.9869)
)
