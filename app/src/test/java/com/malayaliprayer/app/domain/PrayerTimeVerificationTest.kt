package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AiProvider
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.CommunityTimetableState
import com.malayaliprayer.app.data.LocationProfile
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.defaultPrayerCorrectionMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerTimeVerificationTest {
    @Test
    fun promptPreviewRedactsCoordinatesWhilePromptIncludesThem() {
        val snapshot = PrayerTimeVerificationFactory.buildSnapshot(
            date = LocalDate.of(2026, 7, 11),
            gpsLocation = LocationProfile(
                id = "gps-current",
                name = "Kondotty, Malappuram",
                latitude = 10.123456,
                longitude = 76.654321,
                timeZoneId = "Asia/Kolkata",
                sourceLabel = "GPS place"
            ),
            method = CalculationMethod.SHAFI,
            correctionMinutes = defaultPrayerCorrectionMinutes,
            communityTimetable = CommunityTimetableState()
        )

        val prompt = PrayerTimeVerificationFactory.buildPrompt(
            snapshot = snapshot,
            provider = AiProvider.OPENAI,
            allowExactCoordinates = true
        )

        assertTrue(prompt.promptText.contains("10.123456"))
        assertTrue(prompt.promptText.contains("76.654321"))
        assertFalse(prompt.payloadPreview.en.contains("10.123456"))
        assertFalse(prompt.payloadPreview.en.contains("76.654321"))
        assertFalse(prompt.payloadPreview.ml.contains("10.123456"))
        assertFalse(prompt.payloadPreview.ml.contains("76.654321"))
    }

    @Test
    fun parserReadsStructuredVerificationReport() {
        val report = PrayerTimeVerificationParser.parse(
            rawText = """
                ```json
                {
                  "normalized_place": "Kondotty, Kerala",
                  "likely_kerala_area": "Malappuram",
                  "location_plausible": true,
                  "current_times_need_review": true,
                  "confidence": 0.82,
                  "concise_explanation": "The place looks plausible, but Fajr appears a little early for the cited timetable.",
                  "differences": [
                    { "prayer": "FAJR", "minutes": 3, "reason": "Nearby timetable trends slightly later." }
                  ],
                  "suggested_corrections_minutes": {
                    "FAJR": 3,
                    "DHUHR": null,
                    "ASR": null,
                    "MAGHRIB": 0,
                    "ISHA": null
                  },
                  "sources": [
                    { "title": "Example", "url": "https://example.com/timetable", "note": "Kerala timetable" }
                  ]
                }
                ```
            """.trimIndent(),
            providerSourceUrls = listOf("https://example.com/provider-search"),
            liveSearchRequested = true
        )

        assertEquals("Kondotty, Kerala", report.normalizedPlace)
        assertEquals("Malappuram", report.likelyKeralaArea)
        assertTrue(report.locationPlausible)
        assertTrue(report.currentTimesNeedReview)
        assertEquals(82, report.confidencePercent)
        assertEquals(PrayerTimeVerificationSourceStatus.LIVE_VERIFIED, report.sourceStatus)
        assertEquals(2, report.sourceUrls.size)
        assertEquals(3, report.suggestedCorrectionMinutes[PrayerName.FAJR])
        assertEquals(0, report.suggestedCorrectionMinutes[PrayerName.MAGHRIB])
        assertEquals(1, report.differences.size)
    }

    @Test
    fun parserKeepsOnlyBoundedCorrectionSuggestions() {
        val report = PrayerTimeVerificationParser.parse(
            rawText = """
                {
                  "normalized_place": "Perinthalmanna",
                  "likely_kerala_area": "Malappuram",
                  "location_plausible": true,
                  "current_times_need_review": false,
                  "confidence": 71,
                  "concise_explanation": "No strong correction needed.",
                  "differences": [],
                  "suggested_corrections_minutes": {
                    "FAJR": 14,
                    "DHUHR": -10,
                    "ASR": -11,
                    "MAGHRIB": 0,
                    "ISHA": "5"
                  },
                  "sources": []
                }
            """.trimIndent(),
            providerSourceUrls = emptyList(),
            liveSearchRequested = false
        )

        assertFalse(report.suggestedCorrectionMinutes.containsKey(PrayerName.FAJR))
        assertEquals(-10, report.suggestedCorrectionMinutes[PrayerName.DHUHR])
        assertFalse(report.suggestedCorrectionMinutes.containsKey(PrayerName.ASR))
        assertEquals(0, report.suggestedCorrectionMinutes[PrayerName.MAGHRIB])
        assertEquals(5, report.suggestedCorrectionMinutes[PrayerName.ISHA])
    }

    @Test
    fun noSourcesDoesNotCountAsVerified() {
        val report = PrayerTimeVerificationParser.parse(
            rawText = """
                {
                  "normalized_place": "Kochi",
                  "likely_kerala_area": "Ernakulam",
                  "location_plausible": true,
                  "current_times_need_review": false,
                  "confidence": 0.66,
                  "concise_explanation": "Looks plausible.",
                  "differences": [],
                  "suggested_corrections_minutes": {
                    "FAJR": null,
                    "DHUHR": null,
                    "ASR": null,
                    "MAGHRIB": null,
                    "ISHA": null
                  },
                  "sources": []
                }
            """.trimIndent(),
            providerSourceUrls = emptyList(),
            liveSearchRequested = true
        )

        assertEquals(PrayerTimeVerificationSourceStatus.UNVERIFIED, report.sourceStatus)
        assertTrue(report.sourceUrls.isEmpty())
    }

    @Test
    fun applicableSuggestionsOnlyIncludesRealChanges() {
        val report = PrayerTimeVerificationReport(
            normalizedPlace = "Kochi",
            likelyKeralaArea = "Ernakulam",
            locationPlausible = true,
            currentTimesNeedReview = true,
            confidencePercent = 84,
            conciseExplanation = "Nearby mosque data suggests a slightly later fajr.",
            sourceStatus = PrayerTimeVerificationSourceStatus.LIVE_VERIFIED,
            sourceUrls = listOf("https://example.com"),
            differences = listOf(
                PrayerTimeVerificationDifference(
                    prayer = PrayerName.FAJR,
                    minutes = 2,
                    reason = "Nearby timetable trends a little later."
                )
            ),
            suggestedCorrectionMinutes = mapOf(
                PrayerName.FAJR to 2,
                PrayerName.MAGHRIB to 0
            )
        )

        val applicable = report.applicableSuggestions(
            currentCorrectionMinutes = defaultPrayerCorrectionMinutes + (PrayerName.MAGHRIB to 0)
        )

        assertEquals(1, applicable.size)
        assertEquals(PrayerName.FAJR, applicable.single().prayer)
        assertEquals(0, applicable.single().currentMinutes)
        assertEquals(2, applicable.single().suggestedMinutes)
    }
}
