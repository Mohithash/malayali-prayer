package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AiProvider
import com.malayaliprayer.app.data.Language
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AiAssistantTest {
    @Test
    fun parsesResponsesApiText() {
        val json = JSONObject(
            """
            {
              "output": [
                {
                  "content": [
                    { "text": "Assalamu alaikum" }
                  ]
                }
              ]
            }
            """.trimIndent()
        )

        assertEquals("Assalamu alaikum", AiResponseParser.extractText(AiProvider.OPENAI, json))
    }

    @Test
    fun parsesGeminiAnthropicAndChatCompletions() {
        val gemini = JSONObject("""{"candidates":[{"content":{"parts":[{"text":"Gemini text"}]}}]}""")
        val anthropic = JSONObject("""{"content":[{"type":"text","text":"Claude text"}]}""")
        val router = JSONObject("""{"choices":[{"message":{"content":"Router text"}}]}""")

        assertEquals("Gemini text", AiResponseParser.extractText(AiProvider.GEMINI, gemini))
        assertEquals("Claude text", AiResponseParser.extractText(AiProvider.ANTHROPIC, anthropic))
        assertEquals("Router text", AiResponseParser.extractText(AiProvider.OPENROUTER, router))
    }

    @Test
    fun weeklyInsightPromptAvoidsRawHistoryAndMentionsTotals() {
        val insights = PrayerInsights(
            weekly = PrayerLogSummary(days = 7, completedCount = 20, possibleCount = 35),
            monthly = PrayerLogSummary(days = 30, completedCount = 102, possibleCount = 150),
            recentDays = emptyList(),
            missedBreakdown = listOf(com.malayaliprayer.app.data.PrayerName.FAJR to 3),
            missedTrend = MissedTrend.STEADY,
            suggestion = LocalizedText(
                en = "Keep Fajr simpler this week.",
                ml = "ഈ ആഴ്ച ഫജ്റ് ലളിതമാക്കുക."
            )
        )

        val draft = AiPromptFactory.weeklyInsights(LocalDate.of(2026, 7, 11), insights, Language.EN)

        assertTrue(draft.promptText.contains("7-day completion 20/35"))
        assertTrue(draft.promptText.contains("Do not ask for location"))
        assertTrue(draft.payloadSummary.en.contains("No raw prayer history"))
    }
}
