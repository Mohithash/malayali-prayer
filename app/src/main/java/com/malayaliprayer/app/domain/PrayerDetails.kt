package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.data.PrayerName
import java.time.LocalDate

data class LocalizedText(
    val en: String,
    val ml: String
) {
    fun resolve(lang: Language): String = if (lang == Language.EN) en else ml
}

data class PrayerDetailsItem(
    val id: String,
    val title: LocalizedText,
    val supporting: LocalizedText? = null,
    val badge: String? = null
)

data class PrayerDetailsSection(
    val id: String,
    val title: LocalizedText,
    val subtitle: LocalizedText,
    val badges: List<LocalizedText> = emptyList(),
    val note: LocalizedText? = null,
    val sourceNote: LocalizedText? = null,
    val items: List<PrayerDetailsItem>
)

data class PrayerDetailsContent(
    val screenTitle: LocalizedText,
    val heroHint: LocalizedText,
    val sections: List<PrayerDetailsSection>
)

object PrayerDetailsGuide {
    private val screenTitle = LocalizedText(
        en = "Prayer Details",
        ml = "നമസ്കാര വിശദാംശങ്ങൾ"
    )
    private val heroHint = LocalizedText(
        en = "Local checklist plus optional ChatGPT prompts",
        ml = "ലോക്കൽ checklist കൂടാതെ optional ChatGPT prompt-കളും"
    )
    private val optionalGuidance = LocalizedText(
        en = "Optional guidance",
        ml = "ഐച്ഛിക മാർഗനിർദേശം"
    )
    private val variesBySchool = LocalizedText(
        en = "Varies by school",
        ml = "മതപാഠശാല അനുസരിച്ച് മാറാം"
    )
    private val oneEstablishedOption = LocalizedText(
        en = "One established option",
        ml = "സ്ഥിരപ്പെട്ട ഒരു രീതി"
    )
    private val remembranceSourceNote = LocalizedText(
        en = "General remembrance after fard prayer is established; wording can vary.",
        ml = "ഫർദ് നമസ്കാരത്തിന് ശേഷമുള്ള പൊതുവായ ദിക്ർ സ്ഥിരമാണ്; വാചകം മാറാം."
    )
    private val askLocalImam = LocalizedText(
        en = "School-sensitive: follow your local imam or masjid where details differ.",
        ml = "വിശദാംശങ്ങൾ വ്യത്യാസമുള്ളിടത്ത് നിങ്ങളുടെ ലോക്കൽ ഇമാം അല്ലെങ്കിൽ മസ്ജിദ് പതിവ് പിന്തുടരുക."
    )

    fun content(prayer: PrayerName, method: CalculationMethod): PrayerDetailsContent {
        return PrayerDetailsContent(
            screenTitle = screenTitle,
            heroHint = heroHint,
            sections = listOf(
                sunnahSection(prayer, method),
                afterPrayerSection()
            )
        )
    }

    fun checklistKey(date: LocalDate, prayer: PrayerName): String = "${date}|${prayer.name}"

    fun checkedItems(state: AppState, date: LocalDate, prayer: PrayerName): Set<String> {
        return state.prayerDetailsChecks[checklistKey(date, prayer)].orEmpty()
    }

    fun toggleItem(state: AppState, date: LocalDate, prayer: PrayerName, itemId: String): AppState {
        val key = checklistKey(date, prayer)
        val current = state.prayerDetailsChecks[key].orEmpty()
        val next = if (itemId in current) current - itemId else current + itemId
        val nextChecks = if (next.isEmpty()) {
            state.prayerDetailsChecks - key
        } else {
            state.prayerDetailsChecks + (key to next)
        }
        return state.copy(prayerDetailsChecks = nextChecks)
    }

    fun prayerDetailsLabel(lang: Language): String = screenTitle.resolve(lang)

    private fun sunnahSection(prayer: PrayerName, method: CalculationMethod): PrayerDetailsSection {
        return PrayerDetailsSection(
            id = "sunnah",
            title = LocalizedText(
                en = "Sunnah and nafl",
                ml = "സുന്നത്തും നഫലും"
            ),
            subtitle = optionalGuidance,
            badges = listOf(variesBySchool),
            note = LocalizedText(
                en = "Use your family's or mosque's practice when there is a difference.",
                ml = "വ്യത്യാസമുള്ളിടത്ത് വീട്ടിലോ മസ്ജിദിലോ ഉള്ള പതിവ് പിന്തുടരുക."
            ),
            items = when (prayer) {
                PrayerName.FAJR -> listOf(
                    PrayerDetailsItem(
                        id = "sunnah-before-main",
                        title = LocalizedText(
                            en = "2 sunnah before Fajr",
                            ml = "ഫജ്റിന് മുമ്പ് 2 സുന്നത്ത്"
                        ),
                        supporting = LocalizedText(
                            en = "Highly emphasized regular sunnah.",
                            ml = "വളരെ പ്രധാനമായ സ്ഥിര സുന്നത്ത്."
                        )
                    )
                )
                PrayerName.DHUHR -> listOf(
                    PrayerDetailsItem(
                        id = "sunnah-before-main",
                        title = LocalizedText(
                            en = "2 or 4 before Dhuhr",
                            ml = "ദുഹ്റിന് മുമ്പ് 2 അല്ലെങ്കിൽ 4"
                        ),
                        supporting = when (method) {
                            CalculationMethod.SHAFI,
                            CalculationMethod.HANAFI -> LocalizedText(
                                en = "Many keep 4 before; 2 before is also reported.",
                                ml = "പലരും 4 മുമ്പ് നിൽക്കുന്നു; 2 മുമ്പും റിപ്പോർട്ടുണ്ട്."
                            )
                            CalculationMethod.SALAFI -> LocalizedText(
                                en = "Both 2 and 4 before are reported in authentic narrations.",
                                ml = "2 ഉം 4 ഉം മുമ്പ് ചെയ്യുന്നതായി വിശ്വസനീയ റിപ്പോർട്ടുകളുണ്ട്."
                            )
                        }
                    ),
                    PrayerDetailsItem(
                        id = "sunnah-after-main",
                        title = LocalizedText(
                            en = "2 after Dhuhr",
                            ml = "ദുഹ്റിന് ശേഷം 2"
                        ),
                        supporting = LocalizedText(
                            en = "Regular sunnah kept by many.",
                            ml = "പലരും തുടരുന്ന സ്ഥിര സുന്നത്ത്."
                        )
                    )
                )
                PrayerName.ASR -> listOf(
                    PrayerDetailsItem(
                        id = "sunnah-before-main",
                        title = LocalizedText(
                            en = "Optional 4 before Asr",
                            ml = "അസ്റിന് മുമ്പ് ഐച്ഛിക 4"
                        ),
                        supporting = LocalizedText(
                            en = "Optional nafl kept by many; varies by school.",
                            ml = "പലരും ചെയ്യുന്ന ഐച്ഛിക നഫൽ; മതപാഠശാല അനുസരിച്ച് മാറാം."
                        )
                    )
                )
                PrayerName.MAGHRIB -> listOf(
                    PrayerDetailsItem(
                        id = "sunnah-after-main",
                        title = LocalizedText(
                            en = "2 after Maghrib",
                            ml = "മഗ്റിബിന് ശേഷം 2"
                        ),
                        supporting = LocalizedText(
                            en = "Regular sunnah after the fard prayer.",
                            ml = "ഫർദ് നമസ്കാരത്തിന് ശേഷമുള്ള സ്ഥിര സുന്നത്ത്."
                        )
                    )
                )
                PrayerName.ISHA -> listOf(
                    PrayerDetailsItem(
                        id = "sunnah-after-main",
                        title = LocalizedText(
                            en = "2 after Isha",
                            ml = "ഇശാക്ക് ശേഷം 2"
                        ),
                        supporting = LocalizedText(
                            en = "Regular sunnah after the fard prayer.",
                            ml = "ഫർദ് നമസ്കാരത്തിന് ശേഷമുള്ള സ്ഥിര സുന്നത്ത്."
                        )
                    ),
                    PrayerDetailsItem(
                        id = "sunnah-witr",
                        title = LocalizedText(
                            en = "Witr before sleep or later in the night",
                            ml = "വിത്ര് ഉറങ്ങുന്നതിനുമുമ്പ് അല്ലെങ്കിൽ പിന്നീട് രാത്രി"
                        ),
                        supporting = LocalizedText(
                            en = "A gentle reminder in this prayer block.",
                            ml = "ഈ നമസ്കാര ഘട്ടത്തിനുള്ള ചെറിയ ഓർമ്മപ്പെടുത്തൽ."
                        )
                    )
                )
                PrayerName.SUNRISE -> emptyList()
            }
        )
    }

    private fun afterPrayerSection(): PrayerDetailsSection {
        return PrayerDetailsSection(
            id = "after-prayer",
            title = LocalizedText(
                en = "After prayer",
                ml = "നമസ്കാരത്തിന് ശേഷം"
            ),
            subtitle = LocalizedText(
                en = "Compact dhikr and dua checklist",
                ml = "ചുരുക്ക ദിക്ർ, ദുആ checklist"
            ),
            badges = listOf(oneEstablishedOption),
            note = LocalizedText(
                en = "33/33/34 is one established format. Other authentic formats exist.",
                ml = "33/33/34 എന്നത് സ്ഥിരപ്പെട്ട ഒരു രീതിയാണ്. മറ്റു വിശ്വസനീയ രീതികളും ഉണ്ട്."
            ),
            sourceNote = remembranceSourceNote,
            items = listOf(
                PrayerDetailsItem(
                    id = "dhikr-subhanallah",
                    title = LocalizedText(
                        en = "SubhanAllah",
                        ml = "സുബ്ഹാനല്ലാഹ്"
                    ),
                    badge = "33"
                ),
                PrayerDetailsItem(
                    id = "dhikr-alhamdulillah",
                    title = LocalizedText(
                        en = "Alhamdulillah",
                        ml = "അൽഹംദുലില്ലാഹ്"
                    ),
                    badge = "33"
                ),
                PrayerDetailsItem(
                    id = "dhikr-allahu-akbar",
                    title = LocalizedText(
                        en = "Allahu Akbar",
                        ml = "അല്ലാഹു അക്ബർ"
                    ),
                    badge = "34"
                ),
                PrayerDetailsItem(
                    id = "dhikr-ayat-al-kursi",
                    title = LocalizedText(
                        en = "Read Ayat al-Kursi",
                        ml = "ആയത്തുൽ കുർസി വായിക്കുക"
                    )
                ),
                PrayerDetailsItem(
                    id = "dhikr-dua",
                    title = LocalizedText(
                        en = "Make a short personal dua",
                        ml = "ചുരുക്ക വ്യക്തിപരമായ ദുആ ചെയ്യുക"
                    )
                )
            )
        )
    }

    private fun janazahSection(): PrayerDetailsSection {
        return PrayerDetailsSection(
            id = "janazah",
            title = LocalizedText(
                en = "Janazah / Mayyit",
                ml = "ജനാസ / മയ്യിത്ത്"
            ),
            subtitle = LocalizedText(
                en = "Simple funeral-prayer overview",
                ml = "ലളിതമായ funeral prayer അവലോകനം"
            ),
            badges = listOf(variesBySchool),
            note = askLocalImam,
            items = listOf(
                PrayerDetailsItem(
                    id = "janazah-intention",
                    title = LocalizedText(
                        en = "Stand with intention for Janazah prayer",
                        ml = "ജനാസ നമസ്കാരത്തിനുള്ള നിയ്യത്തോടെ നിൽക്കുക"
                    )
                ),
                PrayerDetailsItem(
                    id = "janazah-takbirs",
                    title = LocalizedText(
                        en = "Extra takbirs are part of the prayer",
                        ml = "അധിക തക്ബീറുകൾ ഈ നമസ്കാരത്തിന്റെ ഭാഗമാണ്"
                    ),
                    supporting = LocalizedText(
                        en = "The count and wording can vary by school and local masjid practice.",
                        ml = "എണ്ണവും വാചകവും മതപാഠശാലയും ലോക്കൽ മസ്ജിദ് പതിവും അനുസരിച്ച് മാറാം."
                    )
                ),
                PrayerDetailsItem(
                    id = "janazah-dua",
                    title = LocalizedText(
                        en = "Make dua for the deceased and the family",
                        ml = "മരിച്ചവർക്കും കുടുംബത്തിനും ദുആ ചെയ്യുക"
                    )
                ),
                PrayerDetailsItem(
                    id = "janazah-no-ruku",
                    title = LocalizedText(
                        en = "There is no ruku or sujood in Janazah prayer",
                        ml = "ജനാസ നമസ്കാരത്തിൽ റുകൂവും സുജൂദും ഇല്ല"
                    )
                )
            )
        )
    }

    private fun eidSection(): PrayerDetailsSection {
        return PrayerDetailsSection(
            id = "eid",
            title = LocalizedText(
                en = "Eid prayer overview",
                ml = "ഈദ് നമസ്കാര അവലോകനം"
            ),
            subtitle = LocalizedText(
                en = "Short Eid salah refresher",
                ml = "ഈദ് നമസ്കാരത്തിന്റെ ചുരുക്ക refresher"
            ),
            badges = listOf(variesBySchool),
            note = askLocalImam,
            items = listOf(
                PrayerDetailsItem(
                    id = "eid-before-prayer",
                    title = LocalizedText(
                        en = "Arrive early and join the Eid takbir atmosphere",
                        ml = "വേഗം എത്തി ഈദ് തക്ബീർ അന്തരീക്ഷത്തിൽ ചേരുക"
                    )
                ),
                PrayerDetailsItem(
                    id = "eid-extra-takbirs",
                    title = LocalizedText(
                        en = "Extra takbirs are part of the prayer flow",
                        ml = "അധിക തക്ബീറുകൾ നമസ്കാരത്തിന്റെ ഭാഗമാണ്"
                    ),
                    supporting = LocalizedText(
                        en = "The exact count can vary by school.",
                        ml = "കൃത്യമായ എണ്ണം മതപാഠശാല അനുസരിച്ച് മാറാം."
                    )
                ),
                PrayerDetailsItem(
                    id = "eid-khutbah",
                    title = LocalizedText(
                        en = "The khutbah follows the prayer",
                        ml = "നമസ്കാരത്തിന് ശേഷം ഖുത്ബ ഉണ്ടാകും"
                    )
                ),
                PrayerDetailsItem(
                    id = "eid-greetings",
                    title = LocalizedText(
                        en = "Keep Eid greetings, family ties, and charity in mind",
                        ml = "ഈദ് ആശംസകൾ, കുടുംബബന്ധം, ദാനം എന്നിവ ഓർക്കുക"
                    )
                )
            )
        )
    }
}
