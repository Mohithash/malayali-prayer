package com.malayaliprayer.app.domain

import android.content.Context
import android.net.ConnectivityManager
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.CommunityTimetableIssue
import com.malayaliprayer.app.data.CommunityTimetableState
import com.malayaliprayer.app.data.CommunityTimetableStatus
import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.LocationProfile
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.PrayerTime
import com.malayaliprayer.app.data.mainPrayerNames
import com.malayaliprayer.app.data.defaultLocations
import com.malayaliprayer.app.safeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

enum class PrayerTimesSourceKind {
    CALCULATED,
    COMMUNITY_TIMETABLE
}

data class PrayerTimesResolution(
    val daily: DailyPrayerTimes,
    val sourceKind: PrayerTimesSourceKind,
    val sourceIdentifier: String = "",
    val sourceLocationLabel: String = ""
)

data class AzanTimesLocationMatch(
    val identifier: String,
    val displayName: String
)

data class AzanTimesDay(
    val date: LocalDate,
    val subh: String,
    val sunrise: String,
    val duhr: String,
    val asar: String,
    val maghrib: String,
    val isha: String
)

interface AzanTimesFetcher {
    suspend fun fetchIndexJson(): String
    suspend fun fetchTodayJson(locationIdentifier: String): String
}

internal class AzanTimesHttpException(
    val statusCode: Int,
    val url: String
) : IOException("AzanTimes request failed with HTTP $statusCode for $url.")

internal class AzanTimesDateMismatchException(
    expected: LocalDate,
    actual: LocalDate
) : IllegalStateException("AzanTimes returned $actual for expected date $expected.")

class HttpAzanTimesFetcher(
    context: Context? = null,
    private val baseUrl: String = BASE_URL,
    private val openConnection: (URL) -> HttpsURLConnection = context?.applicationContext?.let { appContext ->
        { url: URL -> openHttpsConnection(appContext, url) }
    } ?: { url: URL ->
        url.openConnection() as HttpsURLConnection
    },
    private val retryDelayMillis: (Int) -> Long = { attempt ->
        RETRY_BACKOFF_MILLIS[attempt.coerceIn(0, RETRY_BACKOFF_MILLIS.lastIndex)]
    }
) : AzanTimesFetcher {
    override suspend fun fetchIndexJson(): String {
        return getJson("$baseUrl/v1/timesheets/index.json")
    }

    override suspend fun fetchTodayJson(locationIdentifier: String): String {
        return getJson("$baseUrl/v1/timesheets/$locationIdentifier/today.json")
    }

    private suspend fun getJson(url: String): String = withContext(Dispatchers.IO) {
        var lastFailure: IOException? = null
        repeat(MAX_ATTEMPTS) { attempt ->
            var connection: HttpsURLConnection? = null
            try {
                connection = openConnection(URL(url)).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MILLIS
                    readTimeout = READ_TIMEOUT_MILLIS
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "application/json")
                }
                val code = connection.responseCode
                if (code !in 200..299) {
                    throw AzanTimesHttpException(code, url)
                }
                return@withContext connection.inputStream.bufferedReader().use { reader -> reader.readText() }
            } catch (error: IOException) {
                lastFailure = error
                if (!isRetryable(error) || attempt == MAX_ATTEMPTS - 1) {
                    throw error
                }
                Thread.sleep(retryDelayMillis(attempt))
            } finally {
                connection?.disconnect()
            }
        }
        throw lastFailure ?: IOException("AzanTimes request failed without a response.")
    }

    private fun isRetryable(error: IOException): Boolean {
        return error is UnknownHostException ||
            error is SocketException ||
            error is ConnectException ||
            error is SocketTimeoutException
    }

    companion object {
        const val BASE_URL = "https://api.azantimes.in"
        private const val MAX_ATTEMPTS = 3
        private const val CONNECT_TIMEOUT_MILLIS = 7_000
        private const val READ_TIMEOUT_MILLIS = 7_000
        private const val USER_AGENT = "MalayaliPrayer/1.0"
        private val RETRY_BACKOFF_MILLIS = longArrayOf(250L, 500L)

        private fun openHttpsConnection(context: Context, url: URL): HttpsURLConnection {
            val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
            val activeNetwork = connectivityManager?.activeNetwork
            val connection = if (activeNetwork != null) {
                activeNetwork.openConnection(url)
            } else {
                url.openConnection()
            }
            return connection as HttpsURLConnection
        }
    }
}

class AzanTimesRepository(
    private val fetcher: AzanTimesFetcher
) {
    constructor(context: Context) : this(HttpAzanTimesFetcher(context.applicationContext))

    fun resolve(
        state: AppState,
        date: LocalDate,
        location: LocationProfile = state.selectedLocation,
        method: CalculationMethod = state.settings.calculationProfile.method,
        correctionMinutes: Map<PrayerName, Int> = state.settings.prayerCorrectionMinutes
    ): PrayerTimesResolution {
        val calculated = PrayerCalculator.calculate(date, location, method, correctionMinutes)
        val cache = state.communityTimetable
        val fingerprint = location.communityTimetableFingerprint()
        val cached = cache.toDailyPrayerTimesOrNull(date, fingerprint, location, correctionMinutes)
            ?: return PrayerTimesResolution(calculated, PrayerTimesSourceKind.CALCULATED)
        return PrayerTimesResolution(
            daily = cached,
            sourceKind = PrayerTimesSourceKind.COMMUNITY_TIMETABLE,
            sourceIdentifier = cache.sourceIdentifier,
            sourceLocationLabel = cache.matchedLocationLabel
        )
    }

    fun shouldAutoRefresh(state: AppState, today: LocalDate): Boolean {
        val cache = state.communityTimetable
        return cache.enabled && cache.lastAttemptDate != today.toString()
    }

    suspend fun refresh(state: AppState, today: LocalDate): CommunityTimetableState {
        val current = state.communityTimetable
        val location = state.selectedLocation
        val method = state.settings.calculationProfile.method
        val fingerprint = location.communityTimetableFingerprint()
        val placeLabel = location.communityLookupName()
        val attempted = current.copy(
            lastAttemptDate = today.toString(),
            lastAttemptLocationFingerprint = fingerprint,
            lastAttemptPlaceLabel = placeLabel
        )
        return runCatching {
            val index = parseIndex(fetcher.fetchIndexJson())
            val match = matchLocation(location, method, index)
                ?: return attempted.copy(
                    status = CommunityTimetableStatus.UNAVAILABLE,
                    issue = CommunityTimetableIssue.PLACE_NOT_LISTED,
                    matchedLocationLabel = "",
                    sourceIdentifier = "",
                    lastErrorMessage = noMatchDiagnostic(placeLabel)
                )
            val day = parseToday(fetcher.fetchTodayJson(match.identifier))
            if (day.date != today) {
                throw AzanTimesDateMismatchException(today, day.date)
            }
            attempted.copy(
                status = CommunityTimetableStatus.AVAILABLE,
                issue = CommunityTimetableIssue.NONE,
                matchedLocationLabel = match.displayName,
                sourceIdentifier = "azantimes:${match.identifier}",
                cachedLocationFingerprint = fingerprint,
                cachedDate = day.date.toString(),
                subh = day.subh,
                sunrise = day.sunrise,
                duhr = day.duhr,
                asar = day.asar,
                maghrib = day.maghrib,
                isha = day.isha,
                lastFetchedAt = ZonedDateTime.now(safeZone(location.timeZoneId))
                    .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                lastErrorMessage = ""
            )
        }.getOrElse { error ->
            attempted.copy(
                status = CommunityTimetableStatus.ERROR,
                issue = classifyIssue(error),
                lastErrorMessage = diagnosticMessage(error)
            )
        }
    }

    fun parseIndex(raw: String): List<String> {
        val trimmed = raw.trim()
        val array = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val objectRoot = JSONObject(trimmed)
                objectRoot.optJSONArray("locations")
                    ?: objectRoot.optJSONArray("data")
                    ?: objectRoot.optJSONArray("timesheets")
                    ?: JSONArray()
            }
            else -> JSONArray()
        }
        return List(array.length()) { index ->
            when (val item = array.opt(index)) {
                is String -> item.trim()
                is JSONObject -> listOf("identifier", "slug", "id", "name")
                    .firstNotNullOfOrNull { key ->
                        item.optString(key).trim().takeIf { it.isNotBlank() }
                    }.orEmpty()
                else -> ""
            }
        }.filter { it.isNotBlank() }
    }

    fun parseToday(raw: String): AzanTimesDay {
        val json = JSONObject(raw)
        return AzanTimesDay(
            date = LocalDate.parse(
                json.getString("date"),
                AZAN_TIMES_DATE_FORMATTER
            ),
            subh = json.getString("subh"),
            sunrise = json.getString("sunrise"),
            duhr = json.getString("duhr"),
            asar = json.getString("asar"),
            maghrib = json.getString("maghrib"),
            isha = json.getString("isha")
        )
    }

    fun matchLocation(placeLabel: String, identifiers: List<String>): AzanTimesLocationMatch? {
        return matchLocation(placeLabel, identifiers, method = null)
    }

    fun matchLocation(
        location: LocationProfile,
        method: CalculationMethod,
        identifiers: List<String>
    ): AzanTimesLocationMatch? {
        if (method.communityTimetableToken() == null) return null

        val placeLabel = location.communityLookupName()
        if (!isFallbackGpsPlaceLabel(placeLabel)) {
            return matchLocation(placeLabel, identifiers, method)
        }

        if (!location.isGpsCommunityLocation()) return null
        val fallbackArea = nearestKeralaCommunityArea(location) ?: return null
        return matchLocation(fallbackArea.lookupName, identifiers, method)
    }

    private fun matchLocation(
        placeLabel: String,
        identifiers: List<String>,
        method: CalculationMethod?
    ): AzanTimesLocationMatch? {
        val variants = queryVariants(placeLabel)
        if (variants.isEmpty()) return null
        val methodToken = method?.communityTimetableToken()
        val candidates = identifiers.map { identifier ->
            val normalized = normalizeText(identifier.replace('_', ' ').replace('-', ' '))
            val canonical = canonicalizeTokens(normalized)
            if (methodToken != null && hasConflictingMethodToken(normalized, methodToken)) {
                return@map ScoredIdentifier(identifier, normalized, canonical, 0)
            }
            val score = variants.maxOfOrNull { query ->
                scoreCandidate(query, normalized, canonical)
            } ?: 0
            val methodBonus = if (methodToken != null && methodToken in tokenize(normalized)) 20 else 0
            ScoredIdentifier(identifier, normalized, canonical, score + methodBonus)
        }.filter { it.score > 0 }
        val methodSpecificCandidates = methodToken?.let { token ->
            candidates.filter { candidate -> token in tokenize(candidate.normalized) }
        }.orEmpty()
        val scored = (methodSpecificCandidates.ifEmpty { candidates })
            .sortedByDescending { it.score }
        val best = scored.firstOrNull() ?: return null
        val second = scored.getOrNull(1)
        val isConfident = when {
            best.score >= 120 -> second == null || second.score <= 110
            best.score >= 110 -> second == null || second.score <= 95
            best.score >= 92 -> second == null || best.score - second.score >= 12
            else -> false
        }
        if (!isConfident) return null
        return AzanTimesLocationMatch(
            identifier = best.identifier,
            displayName = best.identifier.replace('_', ' ')
        )
    }

    private fun scoreCandidate(query: String, normalized: String, canonical: String): Int {
        if (query.isBlank()) return 0
        if (normalized == query) return 120
        if (canonical == query) return 110
        val queryTokens = tokenize(query)
        if (queryTokens.isEmpty()) return 0
        val candidateTokens = tokenize(canonical.ifBlank { normalized })
        if (candidateTokens == queryTokens) return 105
        val prefixSource = canonical.ifBlank { normalized }
        if (prefixSource.startsWith("$query ")) {
            val extra = candidateTokens.size - queryTokens.size
            return if (extra == 1) 92 else 0
        }
        if (queryTokens.all { token -> token in candidateTokens }) {
            val extra = candidateTokens.size - queryTokens.size
            return if (extra == 1) 88 else 0
        }
        return 0
    }

    private fun queryVariants(placeLabel: String): List<String> {
        val raw = placeLabel.trim()
        val rawVariants = buildList {
            if (raw.isNotBlank()) add(raw)
            raw.split(',', '/', '|')
                .map(String::trim)
                .filter { it.isNotBlank() }
                .forEach(::add)
        }
        return rawVariants.flatMap { variant ->
            val aliases = aliasVariants(variant)
            listOf(variant) + aliases
        }.flatMap { variant ->
            val normalized = normalizeText(variant)
            listOf(normalized, canonicalizeTokens(normalized))
        }.map(::normalizeText)
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun normalizeText(raw: String): String {
        return raw
            .lowercase(Locale.ENGLISH)
            .replace(Regex("[^a-z0-9]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun canonicalizeTokens(raw: String): String {
        return tokenize(raw)
            .filterNot { token -> token in IGNORED_MATCH_TOKENS }
            .joinToString(" ")
    }

    private fun tokenize(raw: String): List<String> {
        return normalizeText(raw)
            .split(' ')
            .filter { it.isNotBlank() }
    }

    private fun aliasVariants(raw: String): List<String> {
        val normalized = normalizeText(raw)
        val englishAliases = KNOWN_PLACE_ALIASES[normalized].orEmpty()
        val rawAliases = KNOWN_RAW_PLACE_ALIASES.entries
            .filter { (token, _) -> raw.contains(token, ignoreCase = true) }
            .flatMap { (_, aliases) -> aliases }
        return (englishAliases + rawAliases).distinct()
    }

    private fun classifyIssue(error: Throwable): CommunityTimetableIssue {
        return when (error) {
            is AzanTimesDateMismatchException -> CommunityTimetableIssue.DATE_MISMATCH
            is AzanTimesHttpException -> CommunityTimetableIssue.ENDPOINT
            is IOException -> CommunityTimetableIssue.NETWORK
            is JSONException, is DateTimeParseException -> CommunityTimetableIssue.PARSE
            else -> CommunityTimetableIssue.PARSE
        }
    }

    private fun diagnosticMessage(error: Throwable): String {
        return when (error) {
            is AzanTimesHttpException -> "AzanTimes HTTP ${error.statusCode} while loading its timetable endpoint."
            is AzanTimesDateMismatchException ->
                error.message ?: "AzanTimes returned a different date than today."
            is IOException -> "Network request failed${error.message?.let { ": ${it.take(120)}" }.orEmpty()}."
            is JSONException, is DateTimeParseException ->
                "AzanTimes returned JSON that did not match its documented timetable format."
            else -> "AzanTimes returned an unexpected response."
        }
    }

    private fun noMatchDiagnostic(placeLabel: String): String {
        return if (placeLabel.isBlank()) {
            "No reverse-geocoded GPS place name or confident Kerala coordinate match was available for AzanTimes."
        } else {
            "No confident AzanTimes timetable matched the GPS place \"${placeLabel.take(80)}\"."
        }
    }

    private data class ScoredIdentifier(
        val identifier: String,
        val normalized: String,
        val canonical: String,
        val score: Int
    )

    private val keralaCommunityAreas = defaultLocations.map { location ->
        KeralaCommunityArea(
            lookupName = if (location.id == "kochi") "Ernakulam" else location.name,
            latitude = location.latitude,
            longitude = location.longitude
        )
    }
    private val methodTokens = setOf("shafi", "hanafi")

    private fun CalculationMethod.communityTimetableToken(): String? {
        return when (this) {
            CalculationMethod.SHAFI -> "shafi"
            CalculationMethod.HANAFI -> "hanafi"
            CalculationMethod.SALAFI -> null
        }
    }

    private fun hasConflictingMethodToken(normalized: String, expectedToken: String): Boolean {
        val tokens = tokenize(normalized).toSet()
        return methodTokens.any { token -> token != expectedToken && token in tokens }
    }

    private fun isFallbackGpsPlaceLabel(placeLabel: String): Boolean {
        val normalized = normalizeText(placeLabel)
        return normalized.isBlank() || normalized == "current place"
    }

    private fun LocationProfile.isGpsCommunityLocation(): Boolean {
        return id == GPS_LOCATION_ID || sourceLabel.contains("GPS", ignoreCase = true)
    }

    private fun nearestKeralaCommunityArea(location: LocationProfile): KeralaCommunityArea? {
        return keralaCommunityAreas
            .map { area -> area to distanceKm(location.latitude, location.longitude, area.latitude, area.longitude) }
            .minByOrNull { it.second }
            ?.takeIf { (_, distance) -> distance <= MAX_CONFIDENT_AREA_DISTANCE_KM }
            ?.first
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
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(lat1) * kotlin.math.cos(lat2) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        return earthRadiusKm * 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    }

    private data class KeralaCommunityArea(
        val lookupName: String,
        val latitude: Double,
        val longitude: Double
    )

    companion object {
        internal val AZAN_TIMES_TIME_FORMATTER = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
        private val AZAN_TIMES_DATE_FORMATTER = DateTimeFormatter.ofPattern("d-MM-uuuu", Locale.ENGLISH)
        private val IGNORED_MATCH_TOKENS = setOf(
            "assembly",
            "constituency",
            "hanafi",
            "shafi",
            "standard",
            "original",
            "market",
            "town",
            "old",
            "new",
            "district",
            "kerala",
            "india",
            "corporation",
            "municipality",
            "panchayat",
            "village",
            "taluk"
        )
        private val KNOWN_PLACE_ALIASES = mapOf(
            "alleppey" to listOf("alappuzha"),
            "calicut" to listOf("kozhikode"),
            "cannanore" to listOf("kannur"),
            "cochin" to listOf("ernakulam"),
            "kochin" to listOf("ernakulam"),
            "ernad" to listOf("eranad"),
            "palghat" to listOf("palakkad"),
            "tiruvananthapuram" to listOf("thiruvananthapuram", "tvm"),
            "trivandrum" to listOf("thiruvananthapuram", "tvm")
        )
        private val KNOWN_RAW_PLACE_ALIASES = mapOf(
            "ആലപ്പുഴ" to listOf("alappuzha"),
            "എറണാകുളം" to listOf("ernakulam"),
            "കണ്ണൂർ" to listOf("kannur"),
            "കാസർഗോഡ്" to listOf("kasaragod"),
            "കോഴിക്കോട്" to listOf("kozhikode"),
            "തിരുവനന്തപുരം" to listOf("thiruvananthapuram", "tvm"),
            "തൃശ്ശൂർ" to listOf("thrissur"),
            "പാലക്കാട്" to listOf("palakkad"),
            "പത്തനംതിട്ട" to listOf("pathanamthitta"),
            "മലപ്പുറം" to listOf("malappuram")
        )

        private const val GPS_LOCATION_ID = "gps-current"
        private const val MAX_CONFIDENT_AREA_DISTANCE_KM = 80.0

        fun sourceLabel(kind: PrayerTimesSourceKind): String = when (kind) {
            PrayerTimesSourceKind.CALCULATED -> "calculated"
            PrayerTimesSourceKind.COMMUNITY_TIMETABLE -> "community"
        }

        private fun CommunityTimetableState.toDailyPrayerTimesOrNull(
            date: LocalDate,
            fingerprint: String,
            location: LocationProfile,
            correctionMinutes: Map<PrayerName, Int>
        ): DailyPrayerTimes? {
            if (!enabled) return null
            if (cachedDate != date.toString() || cachedLocationFingerprint != fingerprint) return null
            val zone = safeZone(location.timeZoneId)
            return DailyPrayerTimes(
                listOf(
                    PrayerTime(PrayerName.FAJR, parsePrayerTime(date, zone, subh)),
                    PrayerTime(PrayerName.SUNRISE, parsePrayerTime(date, zone, sunrise)),
                    PrayerTime(PrayerName.DHUHR, parsePrayerTime(date, zone, duhr)),
                    PrayerTime(PrayerName.ASR, parsePrayerTime(date, zone, asar)),
                    PrayerTime(PrayerName.MAGHRIB, parsePrayerTime(date, zone, maghrib)),
                    PrayerTime(PrayerName.ISHA, parsePrayerTime(date, zone, isha))
                ).map { prayer ->
                    if (prayer.name == PrayerName.SUNRISE) {
                        prayer
                    } else {
                        prayer.copy(
                            time = prayer.time.plusMinutes(
                                (correctionMinutes[prayer.name] ?: 0).coerceIn(-10, 10).toLong()
                            )
                        )
                    }
                }
            )
        }

        private fun parsePrayerTime(date: LocalDate, zone: java.time.ZoneId, raw: String): ZonedDateTime {
            val time = LocalTime.parse(raw.trim(), AZAN_TIMES_TIME_FORMATTER)
            return date.atTime(time).atZone(zone)
        }
    }
}

internal fun CommunityTimetableState.resolveDailyPrayerTimesOrNull(
    date: LocalDate,
    location: LocationProfile,
    correctionMinutes: Map<PrayerName, Int>
): DailyPrayerTimes? {
    val fingerprint = location.communityTimetableFingerprint()
    if (!enabled) return null
    if (cachedDate != date.toString() || cachedLocationFingerprint != fingerprint) return null
    val zone = safeZone(location.timeZoneId)
    return DailyPrayerTimes(
        listOf(
            PrayerTime(PrayerName.FAJR, parseCommunityPrayerTime(date, zone, subh)),
            PrayerTime(PrayerName.SUNRISE, parseCommunityPrayerTime(date, zone, sunrise)),
            PrayerTime(PrayerName.DHUHR, parseCommunityPrayerTime(date, zone, duhr)),
            PrayerTime(PrayerName.ASR, parseCommunityPrayerTime(date, zone, asar)),
            PrayerTime(PrayerName.MAGHRIB, parseCommunityPrayerTime(date, zone, maghrib)),
            PrayerTime(PrayerName.ISHA, parseCommunityPrayerTime(date, zone, isha))
        ).map { prayer ->
            if (prayer.name == PrayerName.SUNRISE) {
                prayer
            } else {
                prayer.copy(
                    time = prayer.time.plusMinutes(
                        (correctionMinutes[prayer.name] ?: 0).coerceIn(-10, 10).toLong()
                    )
                )
            }
        }
    )
}

internal fun CommunityTimetableState.matchesTrustedCalculation(
    date: LocalDate,
    location: LocationProfile,
    method: CalculationMethod,
    correctionMinutes: Map<PrayerName, Int>
): Boolean {
    val community = resolveDailyPrayerTimesOrNull(
        date = date,
        location = location,
        correctionMinutes = correctionMinutes
    ) ?: return false
    val calculated = PrayerCalculator.calculate(date, location, method, correctionMinutes)
    return mainPrayerNames.all { prayer ->
        community[prayer]?.time == calculated[prayer]?.time
    }
}

private fun parseCommunityPrayerTime(
    date: LocalDate,
    zone: java.time.ZoneId,
    raw: String
): ZonedDateTime {
    val time = LocalTime.parse(raw.trim(), AzanTimesRepository.AZAN_TIMES_TIME_FORMATTER)
    return date.atTime(time).atZone(zone)
}

internal fun LocationProfile.communityLookupName(): String {
    val cleaned = name.trim()
    return if (cleaned.matches(Regex(".*[-+]?\\d{1,2}\\.\\d{3,}.*"))) "" else cleaned
}

internal fun LocationProfile.communityTimetableFingerprint(): String {
    return buildString {
        append(communityLookupName().lowercase(Locale.ENGLISH))
        append('|')
        append(String.format(Locale.US, "%.4f", latitude))
        append('|')
        append(String.format(Locale.US, "%.4f", longitude))
    }
}
