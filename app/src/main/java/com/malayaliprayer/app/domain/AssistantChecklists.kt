package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AppState
import java.time.LocalDate

data class AssistantChecklistItem(
    val id: String,
    val title: LocalizedText,
    val supporting: LocalizedText? = null
)

object AssistantChecklists {
    private const val RAMADAN = "ramadan"

    fun checkedRamadanItems(state: AppState, date: LocalDate): Set<String> {
        return state.assistantChecks[key(RAMADAN, date)].orEmpty()
    }

    fun toggleRamadanItem(state: AppState, date: LocalDate, itemId: String): AppState {
        return toggle(state, RAMADAN, date, itemId)
    }

    fun ramadanItems(): List<AssistantChecklistItem> {
        return listOf(
            AssistantChecklistItem(
                id = "hydrate-suhoor",
                title = LocalizedText(
                    en = "Hydration before Fajr",
                    ml = "ഫജ്റിന് മുമ്പ് വെള്ളം കുടിക്കുക"
                ),
                supporting = LocalizedText(
                    en = "Keep Suhoor practical and light.",
                    ml = "സുഹൂർ ലളിതവും പ്രായോഗികവുമായി വെക്കുക."
                )
            ),
            AssistantChecklistItem(
                id = "quran-window",
                title = LocalizedText(
                    en = "Qur'an or dhikr window",
                    ml = "ഖുർആൻ അല്ലെങ്കിൽ ദിക്ർ സമയം"
                ),
                supporting = LocalizedText(
                    en = "Even 10 focused minutes counts.",
                    ml = "ശ്രദ്ധയോടെ 10 മിനിറ്റ് പോലും മതി."
                )
            ),
            AssistantChecklistItem(
                id = "family-check-in",
                title = LocalizedText(
                    en = "Family check-in",
                    ml = "കുടുംബവുമായി ബന്ധപ്പെടുക"
                ),
                supporting = LocalizedText(
                    en = "Plan Suhoor, Iftar, or a short dua together.",
                    ml = "സുഹൂർ, ഇഫ്താർ, അല്ലെങ്കിൽ ചെറിയ ഒരു ദുആ ഒരുമിച്ച് ആലോചിക്കുക."
                )
            ),
            AssistantChecklistItem(
                id = "community-touch",
                title = LocalizedText(
                    en = "Community touchpoint",
                    ml = "സമൂഹ ബന്ധം"
                ),
                supporting = LocalizedText(
                    en = "A small act of service, sadaqah, or masjid support.",
                    ml = "ചെറിയ സേവനം, സദഖ, അല്ലെങ്കിൽ മസ്ജിദ് പിന്തുണ."
                )
            )
        )
    }

    private fun toggle(state: AppState, group: String, date: LocalDate, itemId: String): AppState {
        val key = key(group, date)
        val current = state.assistantChecks[key].orEmpty()
        val next = if (itemId in current) current - itemId else current + itemId
        val updated = if (next.isEmpty()) {
            state.assistantChecks - key
        } else {
            state.assistantChecks + (key to next)
        }
        return state.copy(assistantChecks = updated)
    }

    private fun key(group: String, date: LocalDate): String = "$group|$date"
}
