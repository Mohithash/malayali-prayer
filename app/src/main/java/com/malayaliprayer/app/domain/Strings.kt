package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.AlertMode
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.HijriStatus
import com.malayaliprayer.app.data.IqamaProfileType
import com.malayaliprayer.app.data.Language

object Strings {
    fun text(key: String, lang: Language): String = when (lang) {
        Language.EN -> english.getValue(key)
        Language.ML -> malayalam.getValue(key)
    }

    fun method(method: CalculationMethod, lang: Language): String = when (lang) {
        Language.EN -> when (method) {
            CalculationMethod.SHAFI -> "Shafi"
            CalculationMethod.HANAFI -> "Hanafi"
            CalculationMethod.SALAFI -> "Salafi"
        }

        Language.ML -> when (method) {
            CalculationMethod.SHAFI -> "ശാഫിഈ"
            CalculationMethod.HANAFI -> "ഹനഫി"
            CalculationMethod.SALAFI -> "സലഫി"
        }
    }

    fun alertMode(mode: AlertMode, lang: Language): String = when (lang) {
        Language.EN -> when (mode) {
            AlertMode.BEEP -> "Beep"
            AlertMode.VIBRATE -> "Vibrate"
            AlertMode.BOTH -> "Both"
            AlertMode.SILENT -> "Silent"
        }

        Language.ML -> when (mode) {
            AlertMode.BEEP -> "ബീപ്"
            AlertMode.VIBRATE -> "വൈബ്രേറ്റ്"
            AlertMode.BOTH -> "രണ്ടും"
            AlertMode.SILENT -> "നിശ്ശബ്ദം"
        }
    }

    fun profileType(type: IqamaProfileType, lang: Language): String = when (lang) {
        Language.EN -> when (type) {
            IqamaProfileType.HOME -> "Home"
            IqamaProfileType.MOSQUE -> "Mosque"
            IqamaProfileType.OFFICE -> "Office"
            IqamaProfileType.RAMADAN -> "Ramadan"
            IqamaProfileType.FRIDAY -> "Friday"
        }

        Language.ML -> when (type) {
            IqamaProfileType.HOME -> "വീട്"
            IqamaProfileType.MOSQUE -> "മസ്ജിദ്"
            IqamaProfileType.OFFICE -> "ഓഫീസ്"
            IqamaProfileType.RAMADAN -> "റമദാൻ"
            IqamaProfileType.FRIDAY -> "വെള്ളി"
        }
    }

    fun hijriStatus(status: HijriStatus, lang: Language): String = when (lang) {
        Language.EN -> when (status) {
            HijriStatus.CONFIRMED -> "Confirmed"
            HijriStatus.ESTIMATED -> "Estimated"
        }

        Language.ML -> when (status) {
            HijriStatus.CONFIRMED -> "സ്ഥിരീകരിച്ചു"
            HijriStatus.ESTIMATED -> "അനുമാനം"
        }
    }

    private val english = mapOf(
        "app" to "Malayali Prayer",
        "home" to "Home",
        "locations" to "Places",
        "settings" to "Settings",
        "dates" to "Dates",
        "qibla" to "Qibla",
        "today" to "Today",
        "hijri" to "Hijri",
        "location" to "Place",
        "place" to "Place",
        "district" to "Place",
        "chooseDistrict" to "Set your location",
        "chooseDistrictHint" to "Use GPS for your place. This is used for prayer times, Qibla, Suhoor, and Iftar.",
        "locationSetupTitle" to "Set your location",
        "locationSetupHint" to "Use GPS for prayer times, Qibla, Suhoor, and Iftar.",
        "useGps" to "Use GPS",
        "updateGps" to "Update GPS location",
        "gpsHint" to "Let the phone set your current GPS place for prayer times, Qibla, Suhoor, and Iftar.",
        "gpsLocating" to "Finding your location...",
        "gpsPermissionDenied" to "Location permission was denied. Allow location in Android settings, then try GPS again.",
        "gpsNoFix" to "Could not get a GPS fix. Try again near a window or outside.",
        "openSettings" to "Open settings",
        "gpsCurrent" to "Current GPS location",
        "currentGpsPlace" to "Current place",
        "gpsPlaceVerified" to "GPS place saved",
        "searchPlace" to "Search place",
        "searchPlaceHint" to "Type a town, city, or place name. Results come from Android Geocoder when available.",
        "searchQuery" to "Place name",
        "search" to "Search",
        "searching" to "Searching...",
        "searchHint" to "Enter a place name to search.",
        "searchNoResults" to "No place found. Try a more specific name or use Advanced coordinates.",
        "yourPlace" to "Your place",
        "changePlace" to "Change place",
        "next" to "Next prayer",
        "daily" to "Daily prayers",
        "method" to "Prayer method",
        "language" to "Language",
        "addLocation" to "Custom place",
        "name" to "Place name",
        "latitude" to "Latitude",
        "longitude" to "Longitude",
        "timezone" to "Timezone",
        "add" to "Add",
        "delete" to "Delete",
        "select" to "Select",
        "selected" to "Selected",
        "iqama" to "Iqamah",
        "minutes" to "min",
        "foregroundOnly" to "Alerts work while the app is open.",
        "importantDates" to "Important dates",
        "approx" to "Confirmed means a Kerala Hijri override is available. Estimated means the app calculated the date.",
        "fullOverlay" to "Iqamah in",
        "emptyInvalid" to "Enter a valid place name, latitude, and longitude.",
        "azan" to "Azan",
        "iqamaAt" to "Iqamah",
        "on" to "On",
        "off" to "Off",
        "focus" to "Focus",
        "close" to "Close",
        "dismiss" to "Dismiss",
        "mute" to "Mute",
        "stop" to "Stop",
        "calculation" to "Prayer method",
        "savedLocations" to "Saved places",
        "coordinates" to "Coordinates",
        "timezoneHint" to "Example: Asia/Kolkata",
        "noIqama" to "No iqamah",
        "upcoming" to "Upcoming",
        "current" to "Current",
        "completed" to "Completed",
        "markDone" to "Tap rows to mark completed",
        "prayerTime" to "Prayer time",
        "datesSubtitle" to "Kerala Hijri dates",
        "sound" to "Alerts",
        "profile" to "Profile",
        "offsetsHelp" to "Set how many minutes after Azan the Iqamah starts.",
        "reminder" to "Pre-Azan reminder",
        "hijriAdjust" to "Manual date adjustment",
        "source" to "Source",
        "importantAlerts" to "Important-date alerts",
        "jumuah" to "Jumu'ah",
        "jumuahTime" to "Jumu'ah time",
        "khutbahReminder" to "Khutbah reminder",
        "taraweeh" to "Taraweeh",
        "ramadan" to "Ramadan",
        "suhoor" to "Suhoor",
        "iftar" to "Iftar",
        "bearing" to "Bearing",
        "direction" to "Direction",
        "distance" to "Distance",
        "heading" to "Phone heading",
        "waiting" to "Waiting",
        "todaySummary" to "Today",
        "qiblaShort" to "Qibla",
        "shareToday" to "Share",
        "keralaProfile" to "Kerala-first prayer settings",
        "mosquePreset" to "Add mosque preset",
        "selectMosqueProfile" to "Use the Mosque profile for fixed Jama'ah/Iqamah times.",
        "mosqueProfileReady" to "Mosque profile is selected. Edit offsets or fixed times above.",
        "fixedTimesActive" to "Fixed HH:mm times override offset minutes for the selected profile.",
        "fixedTime" to "Fixed time HH:mm",
        "advanced" to "Advanced",
        "advancedIqamah" to "Fixed Iqamah times",
        "advancedPlace" to "Advanced coordinates",
        "advancedDetails" to "Coordinates, timezone, source labels, and mosque presets.",
        "districtPreset" to "Saved place",
        "customPlace" to "Custom place",
        "qiblaUsesPlace" to "Qibla uses your GPS location",
        "qiblaUsesGps" to "Qibla uses your GPS location",
        "gpsNeededForQibla" to "GPS location needed",
        "changePlaceHint" to "Qibla direction is calculated only from your current GPS location.",
        "staticBearing" to "Static Qibla bearing is shown. Live compass will appear if sensors are available.",
        "calibrateCompass" to "Move the phone in a figure 8 to improve compass accuracy.",
        "qiblaLocked" to "Aligned to Qibla",
        "sensorUnavailable" to "Compass sensor unavailable",
        "sensorCalibrating" to "Move phone to read compass",
        "sensorNeedsCalibration" to "Compass needs calibration",
        "sensorActive" to "Live compass active",
        "alignedToQibla" to "Aligned to Qibla",
        "placeSettingsHint" to "Used only to calculate prayer times, Qibla, Suhoor, and Iftar for your area.",
        "advancedPlaceHint" to "Use coordinates only if GPS or search cannot find your place.",
        "methodHint" to "Choose the timing style your family or mosque follows.",
        "alertsHint" to "Choose sound, vibration, and reminder timing.",
        "iqamahHint" to "Choose a profile and adjust Iqamah minutes.",
        "hijriHint" to "Show Kerala confirmed or estimated Hijri dates.",
        "languageHint" to "Switch English or Malayalam.",
        "day" to "day",
        "weekly" to "Weekly",
        "progress" to "Daily progress",
        "screenOn" to "Screen stays on while this countdown is visible.",
        "doneSoon" to "Iqamah time reached",
        "widgetTodo" to "Home-screen widget is documented as future work."
    )

    private val malayalam = mapOf(
        "app" to "മലയാളി പ്രയർ",
        "home" to "ഹോം",
        "locations" to "സ്ഥലങ്ങൾ",
        "settings" to "ക്രമീകരണം",
        "dates" to "തിയതികൾ",
        "qibla" to "ഖിബ്‌ല",
        "today" to "ഇന്ന്",
        "hijri" to "ഹിജ്റ",
        "location" to "സ്ഥലം",
        "place" to "സ്ഥലം",
        "district" to "സ്ഥലം",
        "chooseDistrict" to "നിങ്ങളുടെ സ്ഥലം സജ്ജമാക്കുക",
        "chooseDistrictHint" to "GPS ഉപയോഗിക്കുക. നമസ്കാര സമയം, ഖിബ്‌ല, സുഹൂർ, ഇഫ്താർ എന്നിവയ്ക്ക് ഇത് ഉപയോഗിക്കുന്നു.",
        "locationSetupTitle" to "നിങ്ങളുടെ സ്ഥലം സജ്ജമാക്കുക",
        "locationSetupHint" to "GPS ഉപയോഗിക്കുക. നമസ്കാര സമയം, ഖിബ്‌ല, സുഹൂർ, ഇഫ്താർ എന്നിവയ്ക്ക് സ്ഥലം ഉപയോഗിക്കുന്നു.",
        "useGps" to "GPS ഉപയോഗിക്കുക",
        "updateGps" to "GPS സ്ഥലം പുതുക്കുക",
        "gpsHint" to "നമസ്കാര സമയത്തിനും ഖിബ്‌ലക്കും ഫോൺ നിങ്ങളുടെ ഇപ്പോഴത്തെ സ്ഥലം കണ്ടെത്തട്ടെ.",
        "gpsLocating" to "സ്ഥലം കണ്ടെത്തുന്നു...",
        "gpsPermissionDenied" to "ലൊക്കേഷൻ അനുമതി നിഷേധിച്ചു. Android settings-ൽ location അനുവദിച്ച് GPS വീണ്ടും ശ്രമിക്കുക.",
        "gpsNoFix" to "GPS സ്ഥലം കണ്ടെത്താനായില്ല. ജനലിന് സമീപം അല്ലെങ്കിൽ പുറത്തുവച്ച് വീണ്ടും ശ്രമിക്കുക.",
        "openSettings" to "സെറ്റിംഗ്സ് തുറക്കുക",
        "gpsCurrent" to "ഇപ്പോഴത്തെ GPS സ്ഥലം",
        "currentGpsPlace" to "ഇപ്പോഴത്തെ സ്ഥലം",
        "gpsPlaceVerified" to "GPS സ്ഥലം സേവ് ചെയ്തു",
        "searchPlace" to "സ്ഥലം തിരയുക",
        "searchPlaceHint" to "നഗരം, പട്ടണം, അല്ലെങ്കിൽ സ്ഥലനാമം നൽകുക. Android Geocoder ലഭ്യമെങ്കിൽ ഫലം കാണിക്കും.",
        "searchQuery" to "സ്ഥലനാമം",
        "search" to "തിരയുക",
        "searching" to "തിരയുന്നു...",
        "searchHint" to "തിരയാൻ സ്ഥലനാമം നൽകുക.",
        "searchNoResults" to "സ്ഥലം കണ്ടെത്തിയില്ല. കൂടുതൽ വ്യക്തമായ പേര് ശ്രമിക്കുക, അല്ലെങ്കിൽ അഡ്വാൻസ്ഡ് കോർഡിനേറ്റുകൾ ഉപയോഗിക്കുക.",
        "yourPlace" to "നിങ്ങളുടെ സ്ഥലം",
        "changePlace" to "സ്ഥലം മാറ്റുക",
        "next" to "അടുത്ത നമസ്കാരം",
        "daily" to "ഇന്നത്തെ സമയം",
        "method" to "നമസ്കാര രീതി",
        "language" to "ഭാഷ",
        "addLocation" to "സ്വന്തം സ്ഥലം",
        "name" to "സ്ഥലത്തിന്റെ പേര്",
        "latitude" to "അക്ഷാംശം",
        "longitude" to "രേഖാംശം",
        "timezone" to "ടൈംസോൺ",
        "add" to "ചേർക്കുക",
        "delete" to "നീക്കം",
        "select" to "തിരഞ്ഞെടുക്കുക",
        "selected" to "തിരഞ്ഞെടുത്തു",
        "iqama" to "ഇഖാമ",
        "minutes" to "മിനിറ്റ്",
        "foregroundOnly" to "ആപ്പ് തുറന്നിരിക്കുമ്പോൾ അലർട്ടുകൾ പ്രവർത്തിക്കും.",
        "importantDates" to "പ്രധാന തിയതികൾ",
        "approx" to "സ്ഥിരീകരിച്ചത് കേരള ഹിജ്റി തിരുത്തൽ ലഭ്യമാണ് എന്നർത്ഥം. അനുമാനം ആപ്പ് കണക്കാക്കിയ തീയതിയാണ്.",
        "fullOverlay" to "ഇഖാമയ്ക്ക് ഇനി",
        "emptyInvalid" to "ശരിയായ സ്ഥലം, അക്ഷാംശം, രേഖാംശം നൽകുക.",
        "azan" to "അദാൻ",
        "iqamaAt" to "ഇഖാമ",
        "on" to "ഓൺ",
        "off" to "ഓഫ്",
        "focus" to "ഫോക്കസ്",
        "close" to "അടയ്ക്കുക",
        "dismiss" to "ഒഴിവാക്കുക",
        "mute" to "മ്യൂട്ട്",
        "stop" to "നിർത്തുക",
        "calculation" to "നമസ്കാര രീതി",
        "savedLocations" to "സേവ് ചെയ്ത സ്ഥലങ്ങൾ",
        "coordinates" to "കോർഡിനേറ്റുകൾ",
        "timezoneHint" to "ഉദാ: Asia/Kolkata",
        "noIqama" to "ഇഖാമ ഇല്ല",
        "upcoming" to "വരുന്നത്",
        "current" to "നിലവിൽ",
        "completed" to "പൂർത്തിയായി",
        "markDone" to "പൂർത്തിയായി അടയാളപ്പെടുത്താൻ വരി ടാപ്പ് ചെയ്യുക",
        "prayerTime" to "നമസ്കാര സമയം",
        "datesSubtitle" to "കേരള ഹിജ്റി തീയതികൾ",
        "sound" to "അലർട്ടുകൾ",
        "profile" to "പ്രൊഫൈൽ",
        "offsetsHelp" to "അദാനിന് ശേഷം എത്ര മിനിറ്റിൽ ഇഖാമ തുടങ്ങണം എന്ന് ക്രമീകരിക്കുക.",
        "reminder" to "അദാനിന് മുമ്പ് റിമൈൻഡർ",
        "hijriAdjust" to "തീയതി തിരുത്തൽ",
        "source" to "സ്രോതസ്",
        "importantAlerts" to "പ്രധാന ദിന അലർട്ടുകൾ",
        "jumuah" to "ജുമുഅ",
        "jumuahTime" to "ജുമുഅ സമയം",
        "khutbahReminder" to "ഖുത്ബ റിമൈൻഡർ",
        "taraweeh" to "തറാവീഹ്",
        "ramadan" to "റമദാൻ",
        "suhoor" to "സുഹൂർ",
        "iftar" to "ഇഫ്താർ",
        "bearing" to "ദിശാകോണം",
        "direction" to "ദിശ",
        "distance" to "ദൂരം",
        "heading" to "ഫോൺ ദിശ",
        "waiting" to "കാത്തിരിക്കുന്നു",
        "todaySummary" to "ഇന്ന്",
        "qiblaShort" to "ഖിബ്‌ല",
        "shareToday" to "ഷെയർ",
        "keralaProfile" to "കേരളത്തിനുള്ള നമസ്കാര ക്രമീകരണം",
        "mosquePreset" to "മസ്ജിദ് പ്രീസെറ്റ് ചേർക്കുക",
        "selectMosqueProfile" to "മസ്ജിദ്/Jama'ah ഇഖാമ സമയങ്ങൾക്ക് Mosque പ്രൊഫൈൽ ഉപയോഗിക്കുക.",
        "mosqueProfileReady" to "Mosque പ്രൊഫൈൽ തിരഞ്ഞെടുത്തു. മുകളിലെ offset അല്ലെങ്കിൽ fixed time തിരുത്തുക.",
        "fixedTimesActive" to "Fixed HH:mm സമയം തിരഞ്ഞെടുത്ത പ്രൊഫൈലിലെ offset minutes-നെ override ചെയ്യും.",
        "fixedTime" to "സ്ഥിര സമയം HH:mm",
        "advanced" to "അഡ്വാൻസ്ഡ്",
        "advancedIqamah" to "സ്ഥിര ഇഖാമ സമയം",
        "advancedPlace" to "അഡ്വാൻസ്ഡ് കോർഡിനേറ്റുകൾ",
        "advancedDetails" to "കോർഡിനേറ്റുകൾ, ടൈംസോൺ, സ്രോതസ്, മസ്ജിദ് പ്രീസെറ്റുകൾ.",
        "districtPreset" to "സേവ് ചെയ്ത സ്ഥലം",
        "customPlace" to "സ്വന്തം സ്ഥലം",
        "qiblaUsesPlace" to "ഖിബ്‌ല നിങ്ങളുടെ GPS സ്ഥലം ഉപയോഗിക്കുന്നു",
        "qiblaUsesGps" to "ഖിബ്‌ല നിങ്ങളുടെ GPS സ്ഥലം ഉപയോഗിക്കുന്നു",
        "gpsNeededForQibla" to "ഖിബ്‌ലക്ക് GPS സ്ഥലം വേണം",
        "changePlaceHint" to "ഇപ്പോഴത്തെ GPS സ്ഥലം മാത്രം ഉപയോഗിച്ചാണ് ഖിബ്‌ല ദിശ കണക്കാക്കുന്നത്.",
        "staticBearing" to "സ്റ്റാറ്റിക് ഖിബ്‌ല ദിശയാണ് കാണിക്കുന്നത്. സെൻസർ ലഭ്യമായാൽ ലൈവ് കോമ്പസ് കാണും.",
        "calibrateCompass" to "കോമ്പസ് മെച്ചപ്പെടുത്താൻ ഫോൺ figure 8 പോലെ ചലിപ്പിക്കുക.",
        "qiblaLocked" to "ഖിബ്‌ലയിൽ ശരിയായി",
        "sensorUnavailable" to "കോമ്പസ് സെൻസർ ലഭ്യമല്ല",
        "sensorCalibrating" to "കോമ്പസ് വായിക്കാൻ ഫോൺ ചലിപ്പിക്കുക",
        "sensorNeedsCalibration" to "കോമ്പസ് കലിബ്രേഷൻ വേണം",
        "sensorActive" to "ലൈവ് കോമ്പസ് പ്രവർത്തിക്കുന്നു",
        "alignedToQibla" to "ഖിബ്‌ലയിൽ ശരിയായി",
        "placeSettingsHint" to "നിങ്ങളുടെ പ്രദേശത്തെ നമസ്കാര സമയം, ഖിബ്‌ല, സുഹൂർ, ഇഫ്താർ എന്നിവ കണക്കാക്കാൻ മാത്രം ഉപയോഗിക്കുന്നു.",
        "advancedPlaceHint" to "GPS അല്ലെങ്കിൽ തിരയൽ സ്ഥലം കണ്ടെത്താത്തപ്പോൾ മാത്രം കോർഡിനേറ്റുകൾ ഉപയോഗിക്കുക.",
        "methodHint" to "നിങ്ങളുടെ കുടുംബം/മസ്ജിദ് പിന്തുടരുന്ന രീതി തിരഞ്ഞെടുക്കുക.",
        "alertsHint" to "ശബ്ദം, വൈബ്രേഷൻ, റിമൈൻഡർ സമയം തിരഞ്ഞെടുക്കുക.",
        "iqamahHint" to "പ്രൊഫൈൽ തിരഞ്ഞെടുത്ത് ഇഖാമ മിനിറ്റുകൾ ക്രമീകരിക്കുക.",
        "hijriHint" to "കേരള സ്ഥിരീകരിച്ച അല്ലെങ്കിൽ അനുമാനിച്ച ഹിജ്റി തീയതികൾ കാണിക്കുക.",
        "languageHint" to "ഇംഗ്ലീഷ് അല്ലെങ്കിൽ മലയാളം മാറ്റുക.",
        "day" to "ദിവസം",
        "weekly" to "ആഴ്ച",
        "progress" to "ഇന്നത്തെ പുരോഗതി",
        "screenOn" to "ഈ കൗണ്ട്ഡൗൺ കാണുമ്പോൾ സ്ക്രീൻ ഓണായിരിക്കും.",
        "doneSoon" to "ഇഖാമ സമയം ആയി",
        "widgetTodo" to "ഹോം-സ്ക്രീൻ വിഡ്ജറ്റ് ഭാവി പ്രവൃത്തിയായി രേഖപ്പെടുത്തി."
    )
}
