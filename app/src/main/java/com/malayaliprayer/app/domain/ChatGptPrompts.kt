package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.IqamaProfile
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.PrayerTime
import java.time.ZonedDateTime

data class ChatGptPromptAction(
    val label: LocalizedText,
    val prompt: String
)

object ChatGptPromptFactory {
    fun prayerDetailsActions(
        prayer: PrayerTime,
        method: CalculationMethod,
        lang: Language
    ): List<ChatGptPromptAction> {
        return listOf(
            ChatGptPromptAction(
                label = LocalizedText(
                    en = "Ask ChatGPT: Janazah prayer",
                    ml = "ChatGPT-à´¨àµ‹à´Ÿàµ à´šàµ‹à´¦à´¿à´•àµà´•àµà´•: à´œà´¨à´¾à´¸ à´¨à´®à´¸àµà´•à´¾à´°à´‚"
                ),
                prompt = janazahPrompt(method, lang)
            ),
            ChatGptPromptAction(
                label = LocalizedText(
                    en = "Ask ChatGPT: Eid prayer",
                    ml = "ChatGPT-à´¨àµ‹à´Ÿàµ à´šàµ‹à´¦à´¿à´•àµà´•àµà´•: à´ˆà´¦àµ à´¨à´®à´¸àµà´•à´¾à´°à´‚"
                ),
                prompt = eidPrompt(method, lang)
            ),
            ChatGptPromptAction(
                label = LocalizedText(
                    en = "Ask ChatGPT: Sunnah after this prayer",
                    ml = "ChatGPT-à´¨àµ‹à´Ÿàµ à´šàµ‹à´¦à´¿à´•àµà´•àµà´•: à´ˆ à´¨à´®à´¸àµà´•à´¾à´°à´¤àµà´¤à´¿à´¨àµ à´¶àµ‡à´·à´®àµà´³àµà´³ à´¸àµà´¨àµà´¨à´¤àµà´¤àµ"
                ),
                prompt = sunnahAfterPrayerPrompt(prayer, method, lang)
            ),
            ChatGptPromptAction(
                label = LocalizedText(
                    en = "Ask ChatGPT: Ramadan plan",
                    ml = "ChatGPT-à´¨àµ‹à´Ÿàµ à´šàµ‹à´¦à´¿à´•àµà´•àµà´•: à´±à´®à´¦à´¾àµ» à´ªàµà´²à´¾àµ»"
                ),
                prompt = ramadanPlanPrompt(method, lang)
            )
        )
    }

    fun ramadanPlanAction(
        now: ZonedDateTime,
        daily: DailyPrayerTimes,
        profile: IqamaProfile,
        method: CalculationMethod,
        lang: Language
    ): ChatGptPromptAction {
        val fajr = daily[PrayerName.FAJR]?.time?.let(Formatters::time) ?: "-"
        val maghrib = daily[PrayerName.MAGHRIB]?.time?.let(Formatters::time) ?: "-"
        val taraweeh = daily[PrayerName.ISHA]?.time
            ?.plusMinutes(profile.taraweehOffsetMinutes.toLong())
            ?.let(Formatters::time)
            ?: "-"
        return ChatGptPromptAction(
            label = LocalizedText(
                en = "Ask ChatGPT: Ramadan plan",
                ml = "ChatGPT-à´¨àµ‹à´Ÿàµ à´šàµ‹à´¦à´¿à´•àµà´•àµà´•: à´±à´®à´¦à´¾àµ» à´ªàµà´²à´¾àµ»"
            ),
            prompt = buildString {
                append("Please answer in ${answerLanguage(lang)} for a Malayali Muslim user in Kerala. ")
                append("Current app method/madhhab context: ${Strings.method(method, Language.EN)}. ")
                append("Today is ${Formatters.date(now.toLocalDate())}. ")
                append("Use this simple Ramadan timing summary only: ")
                append("Suhoor/Fajr $fajr, Iftar/Maghrib $maghrib, Taraweeh around $taraweeh. ")
                append("Give a concise Ramadan plan with 5 short bullets covering worship, hydration, family, and community balance. ")
                append("Do not ask for location, coordinates, or personal secrets.")
            }
        )
    }

    private fun janazahPrompt(method: CalculationMethod, lang: Language): String {
        return buildString {
            append("Please answer in ${answerLanguage(lang)} for a Malayali Muslim user in Kerala. ")
            append("Current app method/madhhab context: ${Strings.method(method, Language.EN)}. ")
            append("Give a concise Janazah prayer overview, the broad flow, and what may differ by madhhab. ")
            append("Please remind me to confirm Janazah details with my local imam or masjid team. ")
            append("Do not ask for location, coordinates, or personal secrets.")
        }
    }

    private fun eidPrompt(method: CalculationMethod, lang: Language): String {
        return buildString {
            append("Please answer in ${answerLanguage(lang)} for a Malayali Muslim user in Kerala. ")
            append("Current app method/madhhab context: ${Strings.method(method, Language.EN)}. ")
            append("Give a concise Eid prayer overview, extra takbirs in broad terms, and the khutbah order. ")
            append("Please remind me to confirm Eid details with my local imam or masjid. ")
            append("Do not ask for location, coordinates, or personal secrets.")
        }
    }

    private fun sunnahAfterPrayerPrompt(
        prayer: PrayerTime,
        method: CalculationMethod,
        lang: Language
    ): String {
        return buildString {
            append("Please answer in ${answerLanguage(lang)} for a Malayali Muslim user in Kerala. ")
            append("Current app method/madhhab context: ${Strings.method(method, Language.EN)}. ")
            append("I just opened prayer details for ${Formatters.prayerName(prayer.name, Language.EN)}. ")
            append("Give a concise reminder about Sunnah or nafl after this prayer, plus one short dhikr or dua suggestion. ")
            append("If practice can vary by madhhab, please say so briefly. ")
            append("Do not ask for location, coordinates, or personal secrets.")
        }
    }

    private fun ramadanPlanPrompt(method: CalculationMethod, lang: Language): String {
        return buildString {
            append("Please answer in ${answerLanguage(lang)} for a Malayali Muslim user in Kerala. ")
            append("Current app method/madhhab context: ${Strings.method(method, Language.EN)}. ")
            append("Give a concise Ramadan plan with 5 short bullets covering worship, hydration, family, and community balance. ")
            append("Keep it general and practical without asking for location, coordinates, or personal secrets.")
        }
    }

    private fun answerLanguage(lang: Language): String {
        return if (lang == Language.EN) "English" else "Malayalam"
    }
}
