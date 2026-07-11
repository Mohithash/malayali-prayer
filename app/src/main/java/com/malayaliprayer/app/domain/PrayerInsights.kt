package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.PrayerName
import java.time.LocalDate

enum class MissedTrend {
    IMPROVING,
    STEADY,
    NEEDS_ATTENTION
}

data class PrayerInsights(
    val weekly: PrayerLogSummary,
    val monthly: PrayerLogSummary,
    val recentDays: List<PrayerLogDay>,
    val missedBreakdown: List<Pair<PrayerName, Int>>,
    val missedTrend: MissedTrend,
    val suggestion: LocalizedText
)

object PrayerInsightsEngine {
    fun build(
        state: AppState,
        today: LocalDate,
        locationId: String = state.selectedLocationId
    ): PrayerInsights {
        val weekly = PrayerProgress.summary(
            completedByDate = state.completedPrayers,
            endDate = today,
            days = 7,
            missedByDate = state.missedPrayers,
            legacyLocationId = locationId
        )
        val monthly = PrayerProgress.summary(
            completedByDate = state.completedPrayers,
            endDate = today,
            days = 30,
            missedByDate = state.missedPrayers,
            legacyLocationId = locationId
        )
        val recentDays = PrayerProgress.daysEndingOn(
            completedByDate = state.completedPrayers,
            endDate = today,
            days = 7,
            missedByDate = state.missedPrayers,
            legacyLocationId = locationId
        )
        val previousDays = PrayerProgress.daysEndingOn(
            completedByDate = state.completedPrayers,
            endDate = today.minusDays(7),
            days = 7,
            missedByDate = state.missedPrayers,
            legacyLocationId = locationId
        )

        val missedBreakdown = PrayerProgress.trackablePrayers.map { prayer ->
            prayer to recentDays.count { prayer in it.missed }
        }.sortedByDescending { it.second }

        val recentMissed = recentDays.sumOf { it.missed.size }
        val previousMissed = previousDays.sumOf { it.missed.size }
        val trend = when {
            recentMissed + 2 <= previousMissed -> MissedTrend.IMPROVING
            recentMissed >= previousMissed + 2 -> MissedTrend.NEEDS_ATTENTION
            else -> MissedTrend.STEADY
        }

        return PrayerInsights(
            weekly = weekly,
            monthly = monthly,
            recentDays = recentDays,
            missedBreakdown = missedBreakdown,
            missedTrend = trend,
            suggestion = suggestionFor(
                weekly = weekly,
                trend = trend,
                topMissedPrayer = missedBreakdown.firstOrNull()?.takeIf { it.second > 0 }?.first
            )
        )
    }

    private fun suggestionFor(
        weekly: PrayerLogSummary,
        trend: MissedTrend,
        topMissedPrayer: PrayerName?
    ): LocalizedText {
        if (weekly.completedCount == weekly.possibleCount && weekly.possibleCount > 0) {
            return LocalizedText(
                en = "You kept a strong week. Protect the same rhythm for the next few days.",
                ml = "ഈ ആഴ്ച നല്ല സ്ഥിരത ഉണ്ടായിരുന്നു. അടുത്ത ദിവസങ്ങളിലും ഇതേ റിതം നിലനിർത്താൻ ശ്രമിക്കുക."
            )
        }

        return when (topMissedPrayer) {
            PrayerName.FAJR -> LocalizedText(
                en = "Fajr seems hardest this week. Sleep a little earlier and keep a gentler wake-up plan.",
                ml = "ഈ ആഴ്ച ഫജ്റാണ് കൂടുതൽ നഷ്ടമായത്. കുറച്ച് നേരത്തെ ഉറങ്ങുകയും സാവധാനമായ എഴുന്നേൽപ്പ് പദ്ധതി വയ്ക്കുകയും ചെയ്യുക."
            )
            PrayerName.DHUHR,
            PrayerName.ASR -> LocalizedText(
                en = "Mid-day prayers need a little support. A short work or study break can protect them.",
                ml = "ഉച്ച സമയ നമസ്കാരങ്ങൾക്ക് കുറച്ച് പിന്തുണ വേണം. ചെറിയ ജോലി/പഠന ഇടവേള അത് സംരക്ഷിക്കാൻ സഹായിക്കും."
            )
            PrayerName.MAGHRIB,
            PrayerName.ISHA -> LocalizedText(
                en = "Evening prayers are slipping most. Preparing wudu and the prayer space early may help.",
                ml = "സന്ധ്യയും രാത്രി നമസ്കാരങ്ങളുമാണ് കൂടുതലായി നഷ്ടമാകുന്നത്. മുൻകൂട്ടി വുദൂവും നമസ്കാര സ്ഥലവും തയ്യാറാക്കുന്നത് സഹായിക്കും."
            )
            else -> when (trend) {
                MissedTrend.IMPROVING -> LocalizedText(
                    en = "The missed trend is getting lighter. Keep the same gentle consistency this week.",
                    ml = "നഷ്ടമായ നമസ്കാരങ്ങളുടെ പ്രവണതി കുറയുന്നു. ഈ ആഴ്ചയും അതേ സൗമ്യമായ സ്ഥിരത തുടരുക."
                )
                MissedTrend.NEEDS_ATTENTION -> LocalizedText(
                    en = "This week looks heavier than the last one. Pick one prayer window and make it easier first.",
                    ml = "ഈ ആഴ്ച കഴിഞ്ഞ ആഴ്ചയെക്കാൾ കൂടുതൽ ഭാരമുള്ളതായി തോന്നുന്നു. ആദ്യം ഒരു നമസ്കാര സമയത്തെ എളുപ്പമാക്കാൻ ശ്രമിക്കുക."
                )
                MissedTrend.STEADY -> LocalizedText(
                    en = "Your rhythm is fairly steady. A small reminder around the toughest prayer can still help.",
                    ml = "നിങ്ങളുടെ റിതം സാധാരണ സ്ഥിരമാണ്. ബുദ്ധിമുട്ടുള്ള നമസ്കാര സമയത്തിന് ചുറ്റുമൊരു ചെറിയ ഓർമ്മപ്പെടുത്തൽ ഇപ്പോഴും സഹായിക്കും."
                )
            }
        }
    }
}
