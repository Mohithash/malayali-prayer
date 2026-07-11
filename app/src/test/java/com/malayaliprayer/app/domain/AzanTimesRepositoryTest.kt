package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AppSettings
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.CalculationProfile
import com.malayaliprayer.app.data.CommunityTimetableIssue
import com.malayaliprayer.app.data.CommunityTimetableState
import com.malayaliprayer.app.data.CommunityTimetableStatus
import com.malayaliprayer.app.data.LocationProfile
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.defaultPrayerCorrectionMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.net.UnknownHostException
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import java.security.Principal
import java.security.cert.Certificate
import javax.net.ssl.HttpsURLConnection

class AzanTimesRepositoryTest {
    @Test
    fun httpFetcherRetriesTransientDnsFailureAndBuildsExactIndexUrl() {
        val attempts = mutableListOf<FakeHttpsURLConnection>()
        val fetcher = HttpAzanTimesFetcher(
            openConnection = { url ->
                FakeHttpsURLConnection(
                    url = url,
                    responseCodeValue = 200,
                    body = "[]",
                    failure = if (attempts.size < 2) UnknownHostException("dns") else null
                ).also(attempts::add)
            },
            retryDelayMillis = { 0L }
        )

        val response = kotlinx.coroutines.runBlocking { fetcher.fetchIndexJson() }

        assertEquals("[]", response)
        assertEquals(3, attempts.size)
        assertEquals(
            "https://api.azantimes.in/v1/timesheets/index.json",
            attempts.last().url.toString()
        )
        assertEquals("MalayaliPrayer/1.0", attempts.last().getRequestProperty("User-Agent"))
        assertEquals("application/json", attempts.last().getRequestProperty("Accept"))
        assertEquals(7_000, attempts.last().connectTimeout)
        assertEquals(7_000, attempts.last().readTimeout)
        assertEquals(3, attempts.count { it.disconnected })
    }

    @Test
    fun httpFetcherDoesNotRetryClientHttpErrors() {
        val attempts = mutableListOf<FakeHttpsURLConnection>()
        val fetcher = HttpAzanTimesFetcher(
            openConnection = { url ->
                FakeHttpsURLConnection(url = url, responseCodeValue = 404).also(attempts::add)
            },
            retryDelayMillis = { error("No retry expected") }
        )

        try {
            kotlinx.coroutines.runBlocking { fetcher.fetchTodayJson("Kuttiady_Assembly_Constituency") }
            error("Expected HTTP failure")
        } catch (error: AzanTimesHttpException) {
            assertEquals(404, error.statusCode)
        }

        assertEquals(1, attempts.size)
        assertEquals(
            "https://api.azantimes.in/v1/timesheets/Kuttiady_Assembly_Constituency/today.json",
            attempts.single().url.toString()
        )
        assertEquals(1, attempts.count { it.disconnected })
    }

    @Test
    fun exactPlaceMatchWinsButAmbiguousDistrictMatchIsRejected() {
        val repository = AzanTimesRepository(FakeFetcher("[]"))

        val exact = repository.matchLocation(
            "Pandalam",
            listOf("Pandalam", "Palakkad_Assembly_Constituency")
        )
        val ambiguous = repository.matchLocation(
            "Kozhikode",
            listOf(
                "Kozhikode_North_Assembly_Constituency",
                "Kozhikode_South_Assembly_Constituency"
            )
        )

        assertEquals("Pandalam", exact?.identifier)
        assertNull(ambiguous)
    }

    @Test
    fun commaSeparatedGpsLabelStillMatchesLocality() {
        val repository = AzanTimesRepository(FakeFetcher("[]"))

        val match = repository.matchLocation(
            "Pandalam, Pathanamthitta",
            listOf("Pandalam")
        )

        assertEquals("Pandalam", match?.identifier)
    }

    @Test
    fun highConfidenceAliasMatchesCanonicalIdentifier() {
        val repository = AzanTimesRepository(FakeFetcher("[]"))

        val match = repository.matchLocation(
            "Calicut",
            listOf("Kozhikode")
        )

        assertEquals("Kozhikode", match?.identifier)
    }

    @Test
    fun fallbackGpsCoordinatesChooseErnakulamMethodVariant() {
        val repository = AzanTimesRepository(FakeFetcher("[]"))
        val gps = LocationProfile(
            id = "gps-current",
            name = "Current place",
            latitude = 10.03454428,
            longitude = 76.27568178,
            sourceLabel = "GPS place"
        )
        val identifiers = listOf(
            "Thrissur_Shafi",
            "Ernakulam_Hanafi",
            "Ernakulam_Shafi"
        )

        val shafi = repository.matchLocation(gps, CalculationMethod.SHAFI, identifiers)
        val hanafi = repository.matchLocation(gps, CalculationMethod.HANAFI, identifiers)
        val salafi = repository.matchLocation(gps, CalculationMethod.SALAFI, identifiers)

        assertEquals("Ernakulam_Shafi", shafi?.identifier)
        assertEquals("Ernakulam_Hanafi", hanafi?.identifier)
        assertNull(salafi)
    }

    @Test
    fun namedGpsLocalityWinsBeforeCoordinateFallback() {
        val repository = AzanTimesRepository(FakeFetcher("[]"))
        val gps = LocationProfile(
            id = "gps-current",
            name = "Pandalam",
            latitude = 10.03454428,
            longitude = 76.27568178,
            sourceLabel = "GPS place"
        )

        val match = repository.matchLocation(
            gps,
            CalculationMethod.SHAFI,
            listOf("Ernakulam_Shafi", "Pandalam_Shafi")
        )

        assertEquals("Pandalam_Shafi", match?.identifier)
    }

    @Test
    fun refreshCachesMatchedLocationAndResolveUsesTodayOnly() {
        val date = LocalDate.of(2026, 7, 11)
        val location = LocationProfile("gps-current", "Pandalam", 9.224, 76.681)
        val repository = AzanTimesRepository(
            FakeFetcher(
                indexJson = """["Pandalam"]""",
                todayByIdentifier = mapOf(
                    "Pandalam" to """
                        {
                          "date": "11-07-2026",
                          "subh": "4:45 AM",
                          "duhr": "12:36 PM",
                          "asar": "4:00 PM",
                          "maghrib": "6:58 PM",
                          "isha": "8:14 PM",
                          "sunrise": "6:11 AM"
                        }
                    """.trimIndent()
                )
            )
        )
        val state = AppState(
            locations = listOf(location),
            selectedLocationId = location.id,
            settings = AppSettings(
                prayerCorrectionMinutes = defaultPrayerCorrectionMinutes + (PrayerName.FAJR to 5)
            ),
            communityTimetable = CommunityTimetableState(enabled = true)
        )

        val refreshed = kotlinx.coroutines.runBlocking {
            repository.refresh(state, date)
        }
        val updatedState = state.copy(communityTimetable = refreshed)
        val todayResolution = repository.resolve(updatedState, date)
        val tomorrowResolution = repository.resolve(updatedState, date.plusDays(1))

        assertEquals(CommunityTimetableStatus.AVAILABLE, refreshed.status)
        assertEquals("azantimes:Pandalam", refreshed.sourceIdentifier)
        assertNotNull(refreshed.lastFetchedAt.takeIf { it.isNotBlank() })
        assertEquals(PrayerTimesSourceKind.COMMUNITY_TIMETABLE, todayResolution.sourceKind)
        assertEquals(LocalTime.of(4, 50), todayResolution.daily[PrayerName.FAJR]!!.time.toLocalTime())
        assertEquals(LocalTime.of(6, 11), todayResolution.daily[PrayerName.SUNRISE]!!.time.toLocalTime())
        assertEquals(PrayerTimesSourceKind.CALCULATED, tomorrowResolution.sourceKind)
    }

    @Test
    fun cachedCommunityTimesCanMatchTrustedCalculationExactly() {
        val date = LocalDate.of(2026, 7, 11)
        val location = LocationProfile("gps-current", "Pandalam", 9.224, 76.681)
        val calculated = PrayerCalculator.calculate(
            date = date,
            location = location,
            method = CalculationMethod.SHAFI,
            correctionMinutes = defaultPrayerCorrectionMinutes
        )
        val state = CommunityTimetableState(
            enabled = true,
            cachedLocationFingerprint = location.communityTimetableFingerprint(),
            cachedDate = date.toString(),
            subh = calculated[PrayerName.FAJR]!!.time.format(AzanTimesRepository.AZAN_TIMES_TIME_FORMATTER),
            sunrise = calculated[PrayerName.SUNRISE]!!.time.format(AzanTimesRepository.AZAN_TIMES_TIME_FORMATTER),
            duhr = calculated[PrayerName.DHUHR]!!.time.format(AzanTimesRepository.AZAN_TIMES_TIME_FORMATTER),
            asar = calculated[PrayerName.ASR]!!.time.format(AzanTimesRepository.AZAN_TIMES_TIME_FORMATTER),
            maghrib = calculated[PrayerName.MAGHRIB]!!.time.format(AzanTimesRepository.AZAN_TIMES_TIME_FORMATTER),
            isha = calculated[PrayerName.ISHA]!!.time.format(AzanTimesRepository.AZAN_TIMES_TIME_FORMATTER)
        )

        assertTrue(
            state.matchesTrustedCalculation(
                date = date,
                location = location,
                method = CalculationMethod.SHAFI,
                correctionMinutes = defaultPrayerCorrectionMinutes
            )
        )
    }

    @Test
    fun refreshClearsStaleErrorAfterFallbackGpsMatchSucceeds() {
        val date = LocalDate.of(2026, 7, 11)
        val location = LocationProfile(
            id = "gps-current",
            name = "Current place",
            latitude = 10.03454428,
            longitude = 76.27568178,
            sourceLabel = "GPS place"
        )
        val repository = AzanTimesRepository(
            FakeFetcher(
                indexJson = """["Ernakulam_Hanafi","Ernakulam_Shafi"]""",
                todayByIdentifier = mapOf("Ernakulam_Shafi" to todayJson(date))
            )
        )
        val state = AppState(
            locations = listOf(location),
            selectedLocationId = location.id,
            settings = AppSettings(
                calculationProfile = CalculationProfile(method = CalculationMethod.SHAFI)
            ),
            communityTimetable = CommunityTimetableState(
                enabled = true,
                status = CommunityTimetableStatus.ERROR,
                issue = CommunityTimetableIssue.NETWORK,
                lastAttemptDate = date.toString(),
                lastAttemptLocationFingerprint = location.communityTimetableFingerprint(),
                lastErrorMessage = "Network request failed: stale."
            )
        )

        val refreshed = kotlinx.coroutines.runBlocking {
            repository.refresh(state, date)
        }

        assertEquals(CommunityTimetableStatus.AVAILABLE, refreshed.status)
        assertEquals(CommunityTimetableIssue.NONE, refreshed.issue)
        assertEquals("azantimes:Ernakulam_Shafi", refreshed.sourceIdentifier)
        assertEquals("Ernakulam Shafi", refreshed.matchedLocationLabel)
        assertEquals("", refreshed.lastErrorMessage)
    }

    @Test
    fun refreshRunsEvenWhenAutoRefreshWouldSkipToday() {
        val date = LocalDate.of(2026, 7, 11)
        val location = LocationProfile("gps-current", "Pandalam", 9.224, 76.681, sourceLabel = "GPS place")
        var indexFetches = 0
        var todayFetches = 0
        val repository = AzanTimesRepository(
            object : AzanTimesFetcher {
                override suspend fun fetchIndexJson(): String {
                    indexFetches++
                    return """["Pandalam_Shafi"]"""
                }

                override suspend fun fetchTodayJson(locationIdentifier: String): String {
                    todayFetches++
                    assertEquals("Pandalam_Shafi", locationIdentifier)
                    return todayJson(date)
                }
            }
        )
        val state = AppState(
            locations = listOf(location),
            selectedLocationId = location.id,
            settings = AppSettings(
                calculationProfile = CalculationProfile(method = CalculationMethod.SHAFI)
            ),
            communityTimetable = CommunityTimetableState(
                enabled = true,
                lastAttemptDate = date.toString()
            )
        )

        assertFalse(repository.shouldAutoRefresh(state, date))

        val refreshed = kotlinx.coroutines.runBlocking {
            repository.refresh(state, date)
        }

        assertEquals(1, indexFetches)
        assertEquals(1, todayFetches)
        assertEquals(CommunityTimetableStatus.AVAILABLE, refreshed.status)
    }

    @Test
    fun refreshMarksPlaceUnavailableWhenMatchIsNotConfident() {
        val date = LocalDate.of(2026, 7, 11)
        val location = LocationProfile("gps-current", "Kozhikode", 11.2588, 75.7804)
        val repository = AzanTimesRepository(
            FakeFetcher(
                indexJson = """
                    [
                      "Kozhikode_North_Assembly_Constituency",
                      "Kozhikode_South_Assembly_Constituency"
                    ]
                """.trimIndent()
            )
        )
        val state = AppState(
            locations = listOf(location),
            selectedLocationId = location.id,
            communityTimetable = CommunityTimetableState(enabled = true)
        )

        val refreshed = kotlinx.coroutines.runBlocking {
            repository.refresh(state, date)
        }

        assertEquals(CommunityTimetableStatus.UNAVAILABLE, refreshed.status)
        assertEquals(CommunityTimetableIssue.PLACE_NOT_LISTED, refreshed.issue)
        assertFalse(refreshed.cachedDate.isNotBlank())
        assertEquals(location.communityTimetableFingerprint(), refreshed.lastAttemptLocationFingerprint)
    }

    @Test
    fun refreshKeepsSavedCacheWhenNetworkFails() {
        val date = LocalDate.of(2026, 7, 11)
        val location = LocationProfile("gps-current", "Pandalam", 9.224, 76.681)
        val state = AppState(
            locations = listOf(location),
            selectedLocationId = location.id,
            communityTimetable = CommunityTimetableState(
                enabled = true,
                status = CommunityTimetableStatus.AVAILABLE,
                matchedLocationLabel = "Pandalam",
                sourceIdentifier = "azantimes:Pandalam",
                cachedLocationFingerprint = location.communityTimetableFingerprint(),
                cachedDate = date.toString(),
                subh = "4:45 AM",
                sunrise = "6:11 AM",
                duhr = "12:36 PM",
                asar = "4:00 PM",
                maghrib = "6:58 PM",
                isha = "8:14 PM"
            )
        )
        val repository = AzanTimesRepository(
            object : AzanTimesFetcher {
                override suspend fun fetchIndexJson(): String {
                    throw IOException("timeout")
                }

                override suspend fun fetchTodayJson(locationIdentifier: String): String {
                    error("Not expected")
                }
            }
        )

        val refreshed = kotlinx.coroutines.runBlocking {
            repository.refresh(state, date)
        }

        assertEquals(CommunityTimetableStatus.ERROR, refreshed.status)
        assertEquals(CommunityTimetableIssue.NETWORK, refreshed.issue)
        assertEquals(date.toString(), refreshed.cachedDate)
        assertEquals(location.communityTimetableFingerprint(), refreshed.cachedLocationFingerprint)
        val resolution = repository.resolve(state.copy(communityTimetable = refreshed), date)
        assertEquals(PrayerTimesSourceKind.COMMUNITY_TIMETABLE, resolution.sourceKind)
        assertEquals(
            "Network request failed: timeout.",
            refreshed.lastErrorMessage
        )
    }

    @Test
    fun refreshClassifiesDateMismatchForTodayEndpoint() {
        val date = LocalDate.of(2026, 7, 11)
        val location = LocationProfile("gps-current", "Pandalam", 9.224, 76.681)
        val repository = AzanTimesRepository(
            FakeFetcher(
                indexJson = """["Pandalam"]""",
                todayByIdentifier = mapOf(
                    "Pandalam" to """
                        {
                          "date": "10-07-2026",
                          "subh": "4:45 AM",
                          "duhr": "12:36 PM",
                          "asar": "4:00 PM",
                          "maghrib": "6:58 PM",
                          "isha": "8:14 PM",
                          "sunrise": "6:11 AM"
                        }
                    """.trimIndent()
                )
            )
        )
        val state = AppState(
            locations = listOf(location),
            selectedLocationId = location.id,
            communityTimetable = CommunityTimetableState(enabled = true)
        )

        val refreshed = kotlinx.coroutines.runBlocking {
            repository.refresh(state, date)
        }

        assertEquals(CommunityTimetableStatus.ERROR, refreshed.status)
        assertEquals(CommunityTimetableIssue.DATE_MISMATCH, refreshed.issue)
        assertEquals(
            "AzanTimes returned 2026-07-10 for expected date 2026-07-11.",
            refreshed.lastErrorMessage
        )
    }

    private class FakeFetcher(
        private val indexJson: String,
        private val todayByIdentifier: Map<String, String> = emptyMap()
    ) : AzanTimesFetcher {
        override suspend fun fetchIndexJson(): String = indexJson

        override suspend fun fetchTodayJson(locationIdentifier: String): String {
            return todayByIdentifier[locationIdentifier]
                ?: error("Missing fake AzanTimes response for $locationIdentifier")
        }
    }

    private fun todayJson(date: LocalDate): String {
        return """
            {
              "date": "${date.dayOfMonth.toString().padStart(2, '0')}-${date.monthValue.toString().padStart(2, '0')}-${date.year}",
              "subh": "4:45 AM",
              "duhr": "12:36 PM",
              "asar": "4:00 PM",
              "maghrib": "6:58 PM",
              "isha": "8:14 PM",
              "sunrise": "6:11 AM"
            }
        """.trimIndent()
    }

    private class FakeHttpsURLConnection(
        url: URL,
        private val responseCodeValue: Int,
        private val body: String = "",
        private val failure: IOException? = null
    ) : HttpsURLConnection(url) {
        var disconnected: Boolean = false

        override fun connect() = Unit

        override fun disconnect() {
            disconnected = true
        }

        override fun usingProxy(): Boolean = false

        override fun getResponseCode(): Int {
            failure?.let { throw it }
            return responseCodeValue
        }

        override fun getInputStream() = ByteArrayInputStream(body.toByteArray())

        override fun getCipherSuite(): String? = null

        override fun getLocalCertificates(): Array<Certificate>? = null

        override fun getServerCertificates(): Array<Certificate>? = null

        override fun getPeerPrincipal(): Principal? = null

        override fun getLocalPrincipal(): Principal? = null
    }
}
