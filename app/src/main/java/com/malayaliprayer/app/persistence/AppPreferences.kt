package com.malayaliprayer.app.persistence

import android.content.Context
import com.malayaliprayer.app.data.AlertMode
import com.malayaliprayer.app.data.AppSettings
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.CalculationProfile
import com.malayaliprayer.app.data.IqamaProfile
import com.malayaliprayer.app.data.IqamaProfileType
import com.malayaliprayer.app.data.HijriStatus
import com.malayaliprayer.app.data.KeralaHijriOverride
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.data.LocationProfile
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.RamadanReminderMode
import com.malayaliprayer.app.data.defaultIqamaOffsets
import com.malayaliprayer.app.data.defaultIqamaProfiles
import com.malayaliprayer.app.data.defaultLocations
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("malayali_prayer", Context.MODE_PRIVATE)

    fun load(): AppState {
        val raw = prefs.getString(KEY_STATE, null) ?: return AppState()
        return runCatching { decode(JSONObject(raw)) }.getOrElse { AppState() }
    }

    fun save(state: AppState) {
        prefs.edit().putString(KEY_STATE, encode(state).toString()).apply()
    }

    fun exportState(state: AppState): String {
        return BackupFormat.envelope(encode(state)).toString(2)
    }

    fun importState(raw: String): AppState {
        return decode(BackupFormat.stateFromEnvelope(raw))
    }

    private fun encode(state: AppState): JSONObject {
        return JSONObject()
            .put("selectedLocationId", state.selectedLocationId)
            .put("language", state.settings.language.name)
            .put("hasChosenPlace", state.settings.hasChosenPlace)
            .put("method", state.settings.calculationProfile.method.name)
            .put("alertMode", state.settings.alertMode.name)
            .put("selectedIqamaProfileId", state.settings.selectedIqamaProfileId)
            .put("preAzanReminderMinutes", state.settings.preAzanReminderMinutes)
            .put("hijriManualAdjustment", state.settings.hijriManualAdjustment)
            .put("showKeralaHijriStatus", state.settings.showKeralaHijriStatus)
            .put("importantDateAlertsEnabled", state.settings.importantDateAlertsEnabled)
            .put("importantDateAlertDayBefore", state.settings.importantDateAlertDayBefore)
            .put("importantDateAlertDayOf", state.settings.importantDateAlertDayOf)
            .put("onboardingDismissed", state.settings.onboardingDismissed)
            .put("ramadanReminderMode", state.settings.ramadanReminderMode.name)
            .put("taraweehReminderEnabled", state.settings.taraweehReminderEnabled)
            .put("hijriOverrides", encodeHijriOverrides(state.settings.hijriOverrides))
            .put("hijriImportSourceLabel", state.settings.hijriImportSourceLabel)
            .put("hijriImportTimestamp", state.settings.hijriImportTimestamp)
            .put("iqamaProfiles", encodeIqamaProfiles(state.settings.iqamaProfiles))
            .put("locations", encodeLocations(state.locations))
            .put("completedPrayers", encodeCompleted(state.completedPrayers))
    }

    private fun decode(json: JSONObject): AppState {
        val locations = decodeLocations(json.optJSONArray("locations")).ifEmpty { defaultLocations }
        val legacyIqama = decodePrayerMap(json.optJSONObject("iqama"), defaultIqamaOffsets)
        val profiles = decodeIqamaProfiles(json.optJSONArray("iqamaProfiles"), legacyIqama)
        val selectedProfile = json.optString("selectedIqamaProfileId", profiles.first().id)
            .takeIf { id -> profiles.any { it.id == id } }
            ?: profiles.first().id
        val selected = json.optString("selectedLocationId", locations.first().id)
            .takeIf { id -> locations.any { it.id == id } }
            ?: locations.first().id

        val alertMode = runCatching {
            AlertMode.valueOf(json.optString("alertMode"))
        }.getOrElse {
            if (json.optBoolean("beepEnabled", true)) AlertMode.BEEP else AlertMode.SILENT
        }

        return AppState(
            locations = locations,
            selectedLocationId = selected,
            settings = AppSettings(
                language = runCatching {
                    Language.valueOf(json.optString("language", Language.EN.name))
                }.getOrDefault(Language.EN),
                hasChosenPlace = json.optBoolean("hasChosenPlace", false),
                alertMode = alertMode,
                calculationProfile = CalculationProfile(
                    method = runCatching {
                        CalculationMethod.valueOf(json.optString("method", CalculationMethod.SHAFI.name))
                    }.getOrDefault(CalculationMethod.SHAFI)
                ),
                selectedIqamaProfileId = selectedProfile,
                iqamaProfiles = profiles,
                preAzanReminderMinutes = json.optInt("preAzanReminderMinutes", 10).takeIf { it in listOf(0, 5, 10, 15) } ?: 10,
                hijriManualAdjustment = json.optInt("hijriManualAdjustment", 0).coerceIn(-2, 2),
                showKeralaHijriStatus = json.optBoolean("showKeralaHijriStatus", true),
                importantDateAlertsEnabled = json.optBoolean("importantDateAlertsEnabled", true),
                importantDateAlertDayBefore = json.optBoolean("importantDateAlertDayBefore", true),
                importantDateAlertDayOf = json.optBoolean("importantDateAlertDayOf", true),
                onboardingDismissed = json.optBoolean("onboardingDismissed", false),
                ramadanReminderMode = runCatching {
                    RamadanReminderMode.valueOf(json.optString("ramadanReminderMode", RamadanReminderMode.AUTO_RAMADAN.name))
                }.getOrDefault(RamadanReminderMode.AUTO_RAMADAN),
                taraweehReminderEnabled = json.optBoolean("taraweehReminderEnabled", true),
                hijriOverrides = decodeHijriOverrides(json.optJSONArray("hijriOverrides")),
                hijriImportSourceLabel = json.optString("hijriImportSourceLabel", ""),
                hijriImportTimestamp = json.optString("hijriImportTimestamp", "")
            ),
            completedPrayers = decodeCompleted(json.optJSONObject("completedPrayers"))
        )
    }

    private fun encodeLocations(locations: List<LocationProfile>): JSONArray {
        return JSONArray().also { array ->
            locations.forEach { location ->
                array.put(
                    JSONObject()
                        .put("id", location.id)
                        .put("name", location.name)
                        .put("latitude", location.latitude)
                        .put("longitude", location.longitude)
                        .put("timeZoneId", location.timeZoneId)
                        .put("sourceLabel", location.sourceLabel)
                )
            }
        }
    }

    private fun decodeLocations(array: JSONArray?): List<LocationProfile> {
        if (array == null) return emptyList()
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            LocationProfile(
                id = item.getString("id"),
                name = item.getString("name"),
                latitude = item.getDouble("latitude"),
                longitude = item.getDouble("longitude"),
                timeZoneId = item.optString("timeZoneId", "Asia/Kolkata"),
                sourceLabel = item.optString("sourceLabel", "Kerala/user location")
            )
        }
    }

    private fun encodeIqamaProfiles(profiles: List<IqamaProfile>): JSONArray {
        return JSONArray().also { array ->
            profiles.forEach { profile ->
                array.put(
                    JSONObject()
                        .put("id", profile.id)
                        .put("name", profile.name)
                        .put("type", profile.type.name)
                        .put("offsets", encodePrayerMap(profile.offsetsMinutes))
                        .put("fixedTimes", encodeStringPrayerMap(profile.fixedIqamaTimes))
                        .put("jumuahTime", profile.jumuahTime)
                        .put("khutbahReminderMinutes", profile.khutbahReminderMinutes)
                        .put("taraweehOffsetMinutes", profile.taraweehOffsetMinutes)
                        .put("mosqueLocationId", profile.mosqueLocationId)
                )
            }
        }
    }

    private fun decodeIqamaProfiles(array: JSONArray?, legacyIqama: Map<PrayerName, Int>): List<IqamaProfile> {
        if (array == null) {
            return defaultIqamaProfiles.mapIndexed { index, profile ->
                if (index == 0) profile.copy(offsetsMinutes = legacyIqama) else profile
            }
        }
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            IqamaProfile(
                id = item.getString("id"),
                name = item.getString("name"),
                type = runCatching {
                    IqamaProfileType.valueOf(item.optString("type", IqamaProfileType.HOME.name))
                }.getOrDefault(IqamaProfileType.HOME),
                offsetsMinutes = decodePrayerMap(item.optJSONObject("offsets"), defaultIqamaOffsets),
                fixedIqamaTimes = decodeStringPrayerMap(item.optJSONObject("fixedTimes")),
                jumuahTime = item.optString("jumuahTime", "13:15"),
                khutbahReminderMinutes = item.optInt("khutbahReminderMinutes", 15),
                taraweehOffsetMinutes = item.optInt("taraweehOffsetMinutes", 20),
                mosqueLocationId = item.optString("mosqueLocationId").takeIf { it.isNotBlank() && it != "null" }
            )
        }.ifEmpty { defaultIqamaProfiles }
    }

    private fun encodePrayerMap(map: Map<PrayerName, Int>): JSONObject {
        return JSONObject().also { obj ->
            map.forEach { (name, minutes) -> obj.put(name.name, minutes) }
        }
    }

    private fun decodePrayerMap(json: JSONObject?, defaults: Map<PrayerName, Int>): Map<PrayerName, Int> {
        return defaults.mapValues { (name, default) -> json?.optInt(name.name, default) ?: default }
    }

    private fun encodeStringPrayerMap(map: Map<PrayerName, String>): JSONObject {
        return JSONObject().also { obj ->
            map.forEach { (name, value) -> obj.put(name.name, value) }
        }
    }

    private fun decodeStringPrayerMap(json: JSONObject?): Map<PrayerName, String> {
        if (json == null) return emptyMap()
        return PrayerName.entries.mapNotNull { name ->
            json.optString(name.name).takeIf { it.isNotBlank() }?.let { name to it }
        }.toMap()
    }

    private fun encodeHijriOverrides(overrides: List<KeralaHijriOverride>): JSONArray {
        return JSONArray().also { array ->
            overrides.forEach { override ->
                array.put(
                    JSONObject()
                        .put("hijriYear", override.hijriYear)
                        .put("hijriMonth", override.hijriMonth)
                        .put("gregorianStart", override.gregorianStart.toString())
                        .put("sourceLabel", override.sourceLabel)
                        .put("status", override.status.name)
                )
            }
        }
    }

    private fun decodeHijriOverrides(array: JSONArray?): List<KeralaHijriOverride> {
        if (array == null) return emptyList()
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            KeralaHijriOverride(
                hijriYear = item.getInt("hijriYear"),
                hijriMonth = item.getInt("hijriMonth"),
                gregorianStart = LocalDate.parse(item.getString("gregorianStart")),
                sourceLabel = item.optString("sourceLabel", "Manual Kerala Hijri import"),
                status = runCatching {
                    HijriStatus.valueOf(item.optString("status", HijriStatus.CONFIRMED.name))
                }.getOrDefault(HijriStatus.CONFIRMED)
            )
        }.sortedBy { it.gregorianStart }
    }

    private fun encodeCompleted(completed: Map<String, Set<PrayerName>>): JSONObject {
        return JSONObject().also { obj ->
            completed.forEach { (key, prayers) ->
                obj.put(
                    key,
                    JSONArray().also { array -> prayers.forEach { array.put(it.name) } }
                )
            }
        }
    }

    private fun decodeCompleted(json: JSONObject?): Map<String, Set<PrayerName>> {
        if (json == null) return emptyMap()
        return json.keys().asSequence().associateWith { key ->
            val array = json.optJSONArray(key) ?: JSONArray()
            List(array.length()) { index ->
                runCatching { PrayerName.valueOf(array.getString(index)) }.getOrNull()
            }.filterNotNull().toSet()
        }
    }

    private companion object {
        const val KEY_STATE = "state_json"
    }
}
