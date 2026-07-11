package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AiProvider
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.CommunityTimetableState
import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.data.LocationProfile
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.mainPrayerNames
import com.malayaliprayer.app.data.defaultLocations
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class VerificationCoordinates(
    val latitude: Double,
    val longitude: Double
)

data class PrayerTimeVerificationSnapshot(
    val date: LocalDate,
    val gpsLocation: LocationProfile,
    val timeZoneId: String,
    val method: CalculationMethod,
    val currentCorrectionMinutes: Map<PrayerName, Int>,
    val displayedPrayerTimes: DailyPrayerTimes,
    val communityTimetable: CommunityTimetableState,
    val nearestKeralaArea: String,
    val coordinates: VerificationCoordinates
)

data class PrayerTimeVerificationPrompt(
    val promptText: String,
    val payloadPreview: LocalizedText,
    val liveSearchRequested: Boolean,
    val includesExactCoordinates: Boolean
)

enum class PrayerTimeVerificationSourceStatus {
    LOCAL_ONLY,
    AI_INTERPRETATION,
    UNVERIFIED,
    LIVE_VERIFIED
}

data class PrayerTimeVerificationDifference(
    val prayer: PrayerName,
    val minutes: Int?,
    val reason: String
)

data class PrayerCorrectionSuggestion(
    val prayer: PrayerName,
    val currentMinutes: Int,
    val suggestedMinutes: Int,
    val reason: String
)

data class PrayerTimeVerificationReport(
    val normalizedPlace: String,
    val likelyKeralaArea: String,
    val locationPlausible: Boolean,
    val currentTimesNeedReview: Boolean,
    val confidencePercent: Int,
    val conciseExplanation: String,
    val sourceStatus: PrayerTimeVerificationSourceStatus,
    val sourceUrls: List<String>,
    val differences: List<PrayerTimeVerificationDifference>,
    val suggestedCorrectionMinutes: Map<PrayerName, Int>
)

internal fun PrayerTimeVerificationReport.applicableSuggestions(
    currentCorrectionMinutes: Map<PrayerName, Int>
): List<PrayerCorrectionSuggestion> {
    return mainPrayerNames.mapNotNull { prayer ->
        val suggested = suggestedCorrectionMinutes[prayer] ?: return@mapNotNull null
        val current = currentCorrectionMinutes[prayer] ?: 0
        if (suggested == current) return@mapNotNull null
        val reason = differences.firstOrNull { it.prayer == prayer }?.reason
            ?: conciseExplanation
        PrayerCorrectionSuggestion(
            prayer = prayer,
            currentMinutes = current,
            suggestedMinutes = suggested,
            reason = reason
        )
    }
}

internal object PrayerTimeVerificationFactory {
    fun buildSnapshot(
        date: LocalDate,
        gpsLocation: LocationProfile,
        method: CalculationMethod,
        correctionMinutes: Map<PrayerName, Int>,
        communityTimetable: CommunityTimetableState
    ): PrayerTimeVerificationSnapshot {
        return PrayerTimeVerificationSnapshot(
            date = date,
            gpsLocation = gpsLocation,
            timeZoneId = gpsLocation.timeZoneId,
            method = method,
            currentCorrectionMinutes = correctionMinutes,
            displayedPrayerTimes = PrayerCalculator.calculate(date, gpsLocation, method, correctionMinutes),
            communityTimetable = communityTimetable,
            nearestKeralaArea = nearestKeralaArea(gpsLocation),
            coordinates = VerificationCoordinates(
                latitude = gpsLocation.latitude,
                longitude = gpsLocation.longitude
            )
        )
    }

    fun supportsLiveSearch(provider: AiProvider): Boolean {
        return provider == AiProvider.OPENAI || provider == AiProvider.GEMINI
    }

    fun buildPrompt(
        snapshot: PrayerTimeVerificationSnapshot,
        provider: AiProvider,
        allowExactCoordinates: Boolean
    ): PrayerTimeVerificationPrompt {
        val liveSearchRequested = supportsLiveSearch(provider)
        val formattedTimes = snapshot.displayedPrayerTimes.prayers
            .filter { it.name in mainPrayerNames }
            .joinToString(separator = "\n") { prayer ->
                "${prayer.name.name}: ${Formatters.time(prayer.time)}"
            }
        val correctionSummary = mainPrayerNames.joinToString(separator = ", ") { prayer ->
            "${prayer.name}=${snapshot.currentCorrectionMinutes[prayer] ?: 0}"
        }
        val communityStatus = buildString {
            append(snapshot.communityTimetable.status.name)
            if (snapshot.communityTimetable.matchedLocationLabel.isNotBlank()) {
                append(" matched=")
                append(snapshot.communityTimetable.matchedLocationLabel)
            }
            if (snapshot.communityTimetable.sourceIdentifier.isNotBlank()) {
                append(" source=")
                append(snapshot.communityTimetable.sourceIdentifier)
            }
            if (snapshot.communityTimetable.lastErrorMessage.isNotBlank()) {
                append(" note=")
                append(snapshot.communityTimetable.lastErrorMessage.take(160))
            }
        }
        val coordinateBlock = if (allowExactCoordinates) {
            "Exact GPS coordinates for this user-confirmed check: ${"%.6f".format(Locale.US, snapshot.coordinates.latitude)}, ${"%.6f".format(Locale.US, snapshot.coordinates.longitude)}"
        } else {
            "Exact GPS coordinates are withheld for this check. Do not infer or fabricate them."
        }
        val sourceInstruction = if (liveSearchRequested) {
            "Use provider-supported live search/grounding only if it is genuinely available in this request. If you do not actually obtain cited sources, return an empty sources array."
        } else {
            "No live web verification is enabled for this provider in this app. Treat this as AI interpretation only and return an empty sources array unless the provider itself returned cited URLs."
        }
        val prompt = """
            You are reviewing prayer-time plausibility for a Kerala-focused prayer app. Do not invent prayer times. Do not return replacement prayer times. Only review the provided location and timings, explain plausibility, and optionally suggest bounded correction offsets.

            App context:
            - Friendly place: ${snapshot.gpsLocation.name}
            - Nearest Kerala area: ${snapshot.nearestKeralaArea}
            - Timezone: ${snapshot.timeZoneId}
            - Date: ${snapshot.date}
            - Calculation method: ${snapshot.method.name}
            - Current correction offsets (minutes): $correctionSummary
            - Displayed prayer times:
            $formattedTimes
            - Community timetable status: $communityStatus
            - Local calculation authority: the app's offline calculation remains authoritative unless the user manually applies bounded correction offsets.
            - $coordinateBlock

            Rules:
            - Never fabricate sources.
            - Never fabricate live verification.
            - Never output raw coordinates anywhere except acknowledging whether they were provided.
            - Prefer Kerala district or area naming when relevant.
            - If correction suggestions are not clearly warranted, use null values.
            - Suggested correction offsets must be integers within -10..10 and represent replacement app correction values, not prayer times.
            - ${sourceInstruction}

            Return JSON only, with this exact shape:
            {
              "normalized_place": "string",
              "likely_kerala_area": "string",
              "location_plausible": true,
              "current_times_need_review": false,
              "confidence": 0.0,
              "concise_explanation": "string",
              "differences": [
                { "prayer": "FAJR", "minutes": 0, "reason": "string" }
              ],
              "suggested_corrections_minutes": {
                "FAJR": null,
                "DHUHR": null,
                "ASR": null,
                "MAGHRIB": null,
                "ISHA": null
              },
              "sources": [
                { "title": "string", "url": "https://example.com", "note": "string" }
              ]
            }
        """.trimIndent()
        return PrayerTimeVerificationPrompt(
            promptText = prompt,
            payloadPreview = LocalizedText(
                en = buildPreviewText(snapshot, allowExactCoordinates),
                ml = buildPreviewText(snapshot, allowExactCoordinates, malayalam = true)
            ),
            liveSearchRequested = liveSearchRequested,
            includesExactCoordinates = allowExactCoordinates
        )
    }

    private fun buildPreviewText(
        snapshot: PrayerTimeVerificationSnapshot,
        allowExactCoordinates: Boolean,
        malayalam: Boolean = false
    ): String {
        val gpsText = if (allowExactCoordinates) {
            if (malayalam) {
                "ഈ പരിശോധനയ്ക്കായി കൃത്യമായ GPS കോർഡിനേറ്റുകൾ അയക്കും."
            } else {
                "Exact GPS coordinates will be sent for this check."
            }
        } else {
            if (malayalam) {
                "ഈ പരിശോധനയിൽ കൃത്യമായ GPS കോർഡിനേറ്റുകൾ അയക്കില്ല."
            } else {
                "Exact GPS coordinates will not be sent for this check."
            }
        }
        return if (malayalam) {
            "${snapshot.gpsLocation.name}, ${snapshot.nearestKeralaArea}, ${snapshot.timeZoneId}, ${snapshot.method.name} സമയരീതി, ഇന്നത്തെ നമസ്കാര സമയങ്ങൾ. $gpsText"
        } else {
            "${snapshot.gpsLocation.name}, ${snapshot.nearestKeralaArea}, ${snapshot.timeZoneId}, ${snapshot.method.name} method, and today's prayer times. $gpsText"
        }
    }

    private fun nearestKeralaArea(location: LocationProfile): String {
        return defaultLocations
            .map { candidate ->
                candidate.name to distanceKm(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    areaLatitude = candidate.latitude,
                    areaLongitude = candidate.longitude
                )
            }
            .minByOrNull { it.second }
            ?.first
            ?: "Kerala"
    }

    private fun distanceKm(
        latitude: Double,
        longitude: Double,
        areaLatitude: Double,
        areaLongitude: Double
    ): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(areaLatitude - latitude)
        val dLon = Math.toRadians(areaLongitude - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(areaLatitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        return earthRadiusKm * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}

internal object PrayerTimeVerificationParser {
    fun parse(
        rawText: String,
        providerSourceUrls: List<String>,
        liveSearchRequested: Boolean
    ): PrayerTimeVerificationReport {
        val jsonText = extractJsonObject(rawText)
            ?: throw IllegalArgumentException("AI returned an unreadable verification format.")
        val json = JSONObject(jsonText)
        val sources = (providerSourceUrls + parseSourceUrls(json))
            .map(String::trim)
            .filter { it.startsWith("http://") || it.startsWith("https://") }
            .distinct()
        val sourceStatus = when {
            liveSearchRequested && sources.isNotEmpty() -> PrayerTimeVerificationSourceStatus.LIVE_VERIFIED
            liveSearchRequested -> PrayerTimeVerificationSourceStatus.UNVERIFIED
            sources.isNotEmpty() -> PrayerTimeVerificationSourceStatus.AI_INTERPRETATION
            else -> PrayerTimeVerificationSourceStatus.AI_INTERPRETATION
        }
        return PrayerTimeVerificationReport(
            normalizedPlace = json.optString("normalized_place").ifBlank { "Current place" },
            likelyKeralaArea = json.optString("likely_kerala_area").ifBlank { "Kerala" },
            locationPlausible = json.optBoolean("location_plausible", true),
            currentTimesNeedReview = json.optBoolean("current_times_need_review", false),
            confidencePercent = parseConfidencePercent(json.opt("confidence")),
            conciseExplanation = json.optString("concise_explanation").ifBlank {
                "No concise explanation was returned."
            },
            sourceStatus = sourceStatus,
            sourceUrls = sources,
            differences = parseDifferences(json.optJSONArray("differences")),
            suggestedCorrectionMinutes = parseSuggestedCorrections(
                json.optJSONObject("suggested_corrections_minutes")
            )
        )
    }

    private fun parseConfidencePercent(raw: Any?): Int {
        return when (raw) {
            is Number -> {
                val number = raw.toDouble()
                if (number <= 1.0) (number * 100.0).roundToInt() else number.roundToInt()
            }
            is String -> {
                val normalized = raw.trim().removeSuffix("%")
                normalized.toDoubleOrNull()?.let { value ->
                    if (value <= 1.0) (value * 100.0).roundToInt() else value.roundToInt()
                } ?: 0
            }
            else -> 0
        }.coerceIn(0, 100)
    }

    private fun parseDifferences(array: JSONArray?): List<PrayerTimeVerificationDifference> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val prayer = runCatching {
                    PrayerName.valueOf(item.optString("prayer").uppercase(Locale.ENGLISH))
                }.getOrNull() ?: continue
                if (prayer == PrayerName.SUNRISE) continue
                val minutes = item.opt("minutes")?.toString()?.toIntOrNull()
                add(
                    PrayerTimeVerificationDifference(
                        prayer = prayer,
                        minutes = minutes,
                        reason = item.optString("reason").ifBlank { "No reason provided." }
                    )
                )
            }
        }
    }

    private fun parseSuggestedCorrections(json: JSONObject?): Map<PrayerName, Int> {
        if (json == null) return emptyMap()
        return buildMap {
            mainPrayerNames.forEach { prayer ->
                val raw = json.opt(prayer.name) ?: return@forEach
                val value = raw.toString().toIntOrNull() ?: return@forEach
                if (value in -10..10) {
                    put(prayer, value)
                }
            }
        }
    }

    private fun parseSourceUrls(json: JSONObject): List<String> {
        val sources = json.optJSONArray("sources") ?: return emptyList()
        return buildList {
            for (index in 0 until sources.length()) {
                val item = sources.optJSONObject(index) ?: continue
                val url = item.optString("url").trim()
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    add(url)
                }
            }
        }
    }

    private fun extractJsonObject(rawText: String): String? {
        val fenced = Regex("```(?:json)?\\s*(\\{.*})\\s*```", RegexOption.DOT_MATCHES_ALL)
            .find(rawText)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
        if (!fenced.isNullOrBlank()) return fenced

        val start = rawText.indexOf('{')
        if (start < 0) return null
        var depth = 0
        var inString = false
        var escaping = false
        for (index in start until rawText.length) {
            val char = rawText[index]
            if (escaping) {
                escaping = false
                continue
            }
            when (char) {
                '\\' -> if (inString) escaping = true
                '"' -> inString = !inString
                '{' -> if (!inString) depth++
                '}' -> if (!inString) {
                    depth--
                    if (depth == 0) {
                        return rawText.substring(start, index + 1)
                    }
                }
            }
        }
        return null
    }
}
