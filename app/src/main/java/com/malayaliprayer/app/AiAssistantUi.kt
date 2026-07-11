package com.malayaliprayer.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Settings
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.AiAssistantSettings
import com.malayaliprayer.app.data.AiProvider
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.mainPrayerNames
import com.malayaliprayer.app.domain.AiAssistantReply
import com.malayaliprayer.app.domain.AiAssistantRepository
import com.malayaliprayer.app.domain.AiErrors
import com.malayaliprayer.app.domain.Formatters
import com.malayaliprayer.app.domain.AiPromptDraft
import com.malayaliprayer.app.domain.PrayerTimeVerificationFactory
import com.malayaliprayer.app.domain.PrayerTimeVerificationReport
import com.malayaliprayer.app.domain.PrayerTimeVerificationSnapshot
import com.malayaliprayer.app.domain.PrayerTimeVerificationSourceStatus
import com.malayaliprayer.app.domain.AiProviderDefaults
import com.malayaliprayer.app.domain.LocalizedText
import com.malayaliprayer.app.domain.PrayerCorrectionSuggestion
import java.time.LocalDate
import kotlinx.coroutines.launch
import com.malayaliprayer.app.domain.applicableSuggestions
import com.malayaliprayer.app.domain.communityTimetableFingerprint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AiAssistantSettingsCard(
    settings: AiAssistantSettings,
    lang: Language,
    onSettingsChanged: (AiAssistantSettings) -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context.applicationContext) {
        AiAssistantRepository(context.applicationContext)
    }
    val scope = rememberCoroutineScope()
    var providerExpanded by rememberSaveable { mutableStateOf(false) }
    var apiKeyInput by rememberSaveable { mutableStateOf("") }
    var storedMask by remember { mutableStateOf(repository.maskedKey()) }
    var statusMessage by rememberSaveable { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    val effectiveModel = settings.model.ifBlank { AiProviderDefaults.model(settings.provider) }

    fun persistPendingKeyIfAny() {
        if (apiKeyInput.isNotBlank()) {
            repository.saveKey(apiKeyInput)
            apiKeyInput = ""
            storedMask = repository.maskedKey()
        }
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = localize(
                    lang,
                    en = "AI Assistant",
                    ml = "AI അസിസ്റ്റന്റ്"
                ),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = localize(
                    lang,
                    en = "Optional network guidance only after you enable it or tap Test. Offline guidance stays available.",
                    ml = "നിങ്ങൾ enable ചെയ്യുകയോ Test അമർത്തുകയോ ചെയ്താൽ മാത്രമേ network guidance ഉപയോഗിക്കൂ. Offline guidance എപ്പോഴും ലഭ്യമാണ്."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = localize(lang, "Enable AI assistant", "AI അസിസ്റ്റന്റ് ഓണാക്കുക"),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = localize(lang, "Off by default", "സ്വതേ ഓഫ് ആണ്"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = {
                        persistPendingKeyIfAny()
                        onSettingsChanged(settings.copy(enabled = it, model = effectiveModel))
                    }
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = AiProviderDefaults.label(settings.provider),
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    label = { Text(localize(lang, "Provider", "Provider")) }
                )
                DropdownMenu(
                    expanded = providerExpanded,
                    onDismissRequest = { providerExpanded = false }
                ) {
                    AiProvider.entries.forEach { provider ->
                        DropdownMenuItem(
                            text = { Text(AiProviderDefaults.label(provider)) },
                            onClick = {
                                providerExpanded = false
                                val previousDefault = AiProviderDefaults.model(settings.provider)
                                val nextDefault = AiProviderDefaults.model(provider)
                                val model = if (settings.model.isBlank() || settings.model == previousDefault) {
                                    nextDefault
                                } else {
                                    settings.model
                                }
                                onSettingsChanged(
                                    settings.copy(
                                        provider = provider,
                                        model = model
                                    )
                                )
                            }
                        )
                    }
                }
                TextButton(
                    onClick = { providerExpanded = true },
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(localize(lang, "Change provider", "Provider മാറ്റുക"))
                }
            }

            OutlinedTextField(
                value = effectiveModel,
                onValueChange = { onSettingsChanged(settings.copy(model = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(localize(lang, "Model", "Model")) },
                singleLine = true
            )

            if (settings.provider == AiProvider.CUSTOM_OPENAI) {
                OutlinedTextField(
                    value = settings.customBaseUrl,
                    onValueChange = { onSettingsChanged(settings.copy(customBaseUrl = it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(localize(lang, "Base URL", "Base URL")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )
            }

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it.trimStart() },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(localize(lang, "API key", "API key")) },
                placeholder = {
                    Text(
                        if (storedMask.isBlank()) {
                            localize(lang, "No key saved", "ഒരു keyയും സേവ് ചെയ്തിട്ടില്ല")
                        } else {
                            storedMask
                        }
                    )
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )

            Text(
                text = if (storedMask.isBlank()) {
                    localize(
                        lang,
                        en = "The key is stored securely outside normal backup/export JSON.",
                        ml = "ഈ key സാധാരണ backup/export JSON-നു പുറത്തായി സുരക്ഷിതമായി സൂക്ഷിക്കും."
                    )
                } else {
                    localize(
                        lang,
                        en = "Saved key: $storedMask. The full key never appears in JSON export, logs, or screenshots.",
                        ml = "സേവ് ചെയ്ത key: $storedMask. മുഴുവൻ key JSON export-ലോ logs-ലോ screenshots-ലോ കാണിക്കില്ല."
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        testing = true
                        scope.launch {
                            persistPendingKeyIfAny()
                            val result = repository.test(settings.copy(model = effectiveModel))
                            statusMessage = result.fold(
                                onSuccess = { reply ->
                                    formatReplyStatus(
                                        lang = lang,
                                        reply = reply,
                                        success = true
                                    )
                                },
                                onFailure = { error ->
                                    localize(
                                        lang,
                                        en = "Test failed: ${AiErrors.userFacingMessage(error)}",
                                        ml = "Test പരാജയപ്പെട്ടു: ${AiErrors.userFacingMessage(error)}"
                                    )
                                }
                            )
                            storedMask = repository.maskedKey()
                            testing = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !testing
                ) {
                    Text(
                        if (testing) {
                            localize(lang, "Testing...", "ടെസ്റ്റ് ചെയ്യുന്നു...")
                        } else {
                            localize(lang, "Test", "Test")
                        }
                    )
                }
                OutlinedButton(
                    onClick = {
                        repository.clearKey()
                        apiKeyInput = ""
                        storedMask = ""
                        statusMessage = localize(
                            lang,
                            en = "Saved API key cleared.",
                            ml = "സേവ് ചെയ്ത API key നീക്കി."
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(localize(lang, "Clear", "Clear"))
                }
            }

            if (statusMessage.isNotBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun AiLocationVerificationCard(
    state: AppState,
    today: LocalDate,
    showAdvanced: Boolean,
    onApplyCorrections: (Map<PrayerName, Int>) -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context.applicationContext) {
        AiAssistantRepository(context.applicationContext)
    }
    val scope = rememberCoroutineScope()
    val lang = state.settings.language
    val aiSettings = state.settings.aiAssistant
    var locating by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var gpsMessage by rememberSaveable { mutableStateOf("") }
    var aiMessage by rememberSaveable { mutableStateOf("") }
    var localSnapshot by remember { mutableStateOf<PrayerTimeVerificationSnapshot?>(null) }
    var verificationReport by remember { mutableStateOf<PrayerTimeVerificationReport?>(null) }
    var allowExactGps by rememberSaveable { mutableStateOf(false) }
    var confirmApply by rememberSaveable { mutableStateOf(false) }
    val communitySourceActive = state.communityTimetable.enabled &&
        state.communityTimetable.cachedDate == today.toString() &&
        state.communityTimetable.cachedLocationFingerprint == state.selectedLocation.communityTimetableFingerprint()

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        context.startActivity(intent)
    }

    fun loadLocalSnapshot() {
        scope.launch {
            locating = true
            gpsMessage = localize(lang, "Finding your GPS location...", "GPS സ്ഥലം കണ്ടെത്തുന്നു...")
            aiMessage = ""
            verificationReport = null
            confirmApply = false
            val gpsLocation = DeviceLocationResolver.currentLocationProfile(context)
            locating = false
            if (gpsLocation == null) {
                gpsMessage = localize(
                    lang,
                    "No fresh GPS fix was available. Check Android location permission and try again near a window or outside.",
                    "പുതിയ GPS സ്ഥലം ലഭിച്ചില്ല. Android location അനുമതി പരിശോധിച്ച് ജനലിന് സമീപമോ പുറത്തോ വീണ്ടും ശ്രമിക്കുക."
                )
                localSnapshot = null
            } else {
                localSnapshot = PrayerTimeVerificationFactory.buildSnapshot(
                    date = today,
                    gpsLocation = gpsLocation,
                    method = state.settings.calculationProfile.method,
                    correctionMinutes = state.settings.prayerCorrectionMinutes,
                    communityTimetable = state.communityTimetable
                )
                gpsMessage = localize(
                    lang,
                    "GPS fix captured locally. Nothing is sent until you run the AI check.",
                    "GPS സ്ഥലം ലോക്കലായി ലഭിച്ചു. AI check നടത്തും വരെ ഒന്നും അയക്കില്ല."
                )
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            loadLocalSnapshot()
        } else {
            gpsMessage = localize(
                lang,
                "Location permission was denied. Open Android settings to allow GPS for this explicit check.",
                "ഈ വ്യക്തമായ പരിശോധനയ്ക്കായി GPS അനുവദിക്കാൻ Android settings തുറക്കുക."
            )
        }
    }

    fun verifyGpsAndPrayerTimes() {
        if (DeviceLocationResolver.hasLocationPermission(context)) {
            loadLocalSnapshot()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = localize(lang, "Verify prayer timings", "നമസ്കാര സമയങ്ങൾ പരിശോധിക്കുക"),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = localize(
                    lang,
                    "Manual only. GPS is used only when you start this check.",
                    "പൂർണ്ണമായി manual. ഈ പരിശോധന തുടങ്ങുമ്പോൾ മാത്രമാണ് GPS ഉപയോഗിക്കുന്നത്."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { verifyGpsAndPrayerTimes() },
                enabled = !locating && !checking,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (locating) {
                        localize(lang, "Checking GPS...", "GPS പരിശോധിക്കുന്നു...")
                    } else {
                        localize(lang, "Verify prayer timings", "നമസ്കാര സമയങ്ങൾ പരിശോധിക്കുക")
                    }
                )
            }
            if (locating) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (gpsMessage.isNotBlank()) {
                Text(
                    text = gpsMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (gpsMessage.contains("denied", ignoreCase = true) || gpsMessage.contains("Android settings", ignoreCase = true)) {
                OutlinedButton(onClick = ::openAppSettings, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Settings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(localize(lang, "Open settings", "സെറ്റിംഗ്സ് തുറക്കുക"))
                }
            }

            localSnapshot?.let { snapshot ->
                VerificationStateBanner(
                    title = localize(lang, "GPS ready", "GPS തയ്യാറായി"),
                    body = localize(
                        lang,
                        "Nothing is sent until you run the AI check.",
                        "AI check നടത്തും വരെ ഒന്നും അയക്കില്ല."
                    ),
                    tone = VerificationBannerTone.NEUTRAL,
                    sourceLabel = if (communitySourceActive) {
                        localize(lang, "Community timetable", "കമ്മ്യൂണിറ്റി ടൈംടേബിൾ")
                    } else {
                        null
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = localize(lang, "Allow exact GPS for this check", "ഈ പരിശോധനയ്ക്ക് കൃത്യമായ GPS അനുവദിക്കുക"),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = localize(
                                lang,
                                "Off by default. Turn on only for this one provider-backed check.",
                                "സാധാരണ off. ഈ ഒരു provider-backed പരിശോധനയ്ക്ക് മാത്രം ഓൺ ചെയ്യുക."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = allowExactGps,
                        onCheckedChange = { allowExactGps = it }
                    )
                }

                val prompt = remember(snapshot, aiSettings.provider, allowExactGps) {
                    PrayerTimeVerificationFactory.buildPrompt(
                        snapshot = snapshot,
                        provider = aiSettings.provider,
                        allowExactCoordinates = allowExactGps
                    )
                }

                val hasKey = repository.hasStoredKey()
                val providerReady = aiSettings.enabled &&
                    hasKey &&
                    (aiSettings.provider != AiProvider.CUSTOM_OPENAI || aiSettings.customBaseUrl.isNotBlank())

                if (!providerReady) {
                    Text(
                        text = localize(
                            lang,
                            "Enable and test an AI provider in AI Assistant settings to run this optional check.",
                            "ഈ ഐച്ഛിക പരിശോധന നടത്താൻ AI Assistant settings-ൽ provider enable ചെയ്ത് test ചെയ്യുക."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Button(
                        onClick = {
                            checking = true
                            aiMessage = ""
                            verificationReport = null
                            confirmApply = false
                            scope.launch {
                                val result = repository.verifyPrayerTimes(aiSettings, prompt)
                                verificationReport = result.getOrNull()
                                aiMessage = result.exceptionOrNull()
                                    ?.let(AiErrors::userFacingMessage)
                                    .orEmpty()
                                checking = false
                            }
                        },
                        enabled = !checking,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (checking) {
                                localize(lang, "Running AI check...", "AI check നടത്തുന്നു...")
                            } else {
                                localize(lang, "Run AI check", "AI check നടത്തുക")
                            }
                        )
                    }
                }

                if (showAdvanced) {
                    LocalVerificationSummary(snapshot = snapshot, lang = lang)
                    Text(
                        text = prompt.payloadPreview.resolve(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (aiMessage.isNotBlank()) {
                VerificationStateBanner(
                    title = localize(lang, "Could not verify now", "ഇപ്പോൾ പരിശോധിക്കാനായില്ല"),
                    body = aiMessage,
                    tone = VerificationBannerTone.ERROR
                )
            }

            verificationReport?.let { report ->
                val applicableSuggestions = report.applicableSuggestions(state.settings.prayerCorrectionMinutes)
                if (applicableSuggestions.isEmpty()) {
                    VerificationStateBanner(
                        title = localize(lang, "Timings already correct", "സമയങ്ങൾ ഇതിനകം ശരിയാണ്"),
                        body = report.conciseExplanation,
                        tone = VerificationBannerTone.SUCCESS,
                        sourceLabel = if (communitySourceActive) {
                            localize(lang, "Community timetable", "കമ്മ്യൂണിറ്റി ടൈംടേബിൾ")
                        } else {
                            null
                        }
                    )
                } else {
                    VerificationStateBanner(
                        title = localize(lang, "Review suggested correction", "നിർദേശിച്ച തിരുത്തൽ പരിശോധിക്കുക"),
                        body = report.conciseExplanation,
                        tone = VerificationBannerTone.NEUTRAL,
                        sourceLabel = if (communitySourceActive) {
                            localize(lang, "Community timetable", "കമ്മ്യൂണിറ്റി ടൈംടേബിൾ")
                        } else {
                            null
                        }
                    )
                    applicableSuggestions.forEach { suggestion ->
                        VerificationSuggestionRow(
                            suggestion = suggestion,
                            lang = lang
                        )
                    }
                    if (!confirmApply) {
                        FilledTonalButton(
                            onClick = { confirmApply = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(localize(lang, "Apply suggested correction", "നിർദേശിച്ച തിരുത്തൽ പ്രയോഗിക്കുക"))
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { confirmApply = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(localize(lang, "Cancel", "റദ്ദാക്കുക"))
                            }
                            Button(
                                onClick = {
                                    onApplyCorrections(applicableSuggestions.associate { it.prayer to it.suggestedMinutes })
                                    confirmApply = false
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(localize(lang, "Confirm apply", "ഉറപ്പാക്കി പ്രയോഗിക്കുക"))
                            }
                        }
                    }
                }
                if (showAdvanced) {
                    VerificationResultSummary(
                        report = report,
                        currentCorrectionMinutes = state.settings.prayerCorrectionMinutes,
                        lang = lang
                    )
                }
            }
        }
    }
}

private enum class VerificationBannerTone {
    SUCCESS,
    NEUTRAL,
    ERROR
}

@Composable
private fun VerificationStateBanner(
    title: String,
    body: String,
    tone: VerificationBannerTone,
    sourceLabel: String? = null
) {
    val containerColor = when (tone) {
        VerificationBannerTone.SUCCESS -> MaterialTheme.colorScheme.primaryContainer
        VerificationBannerTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerHighest
        VerificationBannerTone.ERROR -> MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = when (tone) {
        VerificationBannerTone.SUCCESS -> MaterialTheme.colorScheme.onPrimaryContainer
        VerificationBannerTone.NEUTRAL -> MaterialTheme.colorScheme.onSurface
        VerificationBannerTone.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = containerColor,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = title, color = contentColor, style = MaterialTheme.typography.titleSmall)
            Text(text = body, color = contentColor, style = MaterialTheme.typography.bodySmall)
            sourceLabel?.takeIf { it.isNotBlank() }?.let {
                FilterChip(
                    selected = true,
                    onClick = {},
                    enabled = false,
                    label = { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }
    }
}

@Composable
private fun VerificationSuggestionRow(
    suggestion: PrayerCorrectionSuggestion,
    lang: Language
) {
    val minutesLabel = if (lang == Language.EN) "min" else "മിനിറ്റ്"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${Formatters.prayerName(suggestion.prayer, lang)}: ${suggestion.currentMinutes} -> ${suggestion.suggestedMinutes} $minutesLabel",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = suggestion.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiPromptActionPanel(
    settings: AiAssistantSettings,
    lang: Language,
    title: LocalizedText,
    subtitle: LocalizedText,
    presets: List<AiPromptDraft>,
    framed: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (presets.isEmpty()) return
    val context = LocalContext.current
    val repository = remember(context.applicationContext) {
        AiAssistantRepository(context.applicationContext)
    }
    val scope = rememberCoroutineScope()
    var selected by remember(presets) { mutableStateOf(presets.first()) }
    var loading by remember { mutableStateOf(false) }
    var reply by remember { mutableStateOf<AiAssistantReply?>(null) }
    var errorMessage by rememberSaveable { mutableStateOf("") }
    var hasStoredKey by remember { mutableStateOf(repository.hasStoredKey()) }

    LaunchedEffect(settings.provider, settings.enabled) {
        hasStoredKey = repository.hasStoredKey()
    }

    @Composable
    fun Content() {
        Column(
            modifier = if (framed) Modifier.padding(16.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title.resolve(lang),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = subtitle.resolve(lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { draft ->
                    FilterChip(
                        selected = draft.preset == selected.preset,
                        onClick = {
                            selected = draft
                            reply = null
                            errorMessage = ""
                        },
                        label = {
                            Text(
                                text = draft.title.resolve(lang),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            Text(
                text = selected.description.resolve(lang),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = selected.offlineSummary.resolve(lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = localize(
                    lang,
                    en = "Not a fatwa. Follow your local imam or masjid where guidance differs.",
                    ml = "ഇത് ഫത്‌വ അല്ല. മാർഗനിർദേശം വ്യത്യാസപ്പെട്ടാൽ നിങ്ങളുടെ ലോക്കൽ ഇമാം അല്ലെങ്കിൽ മസ്ജിദ് പിന്തുടരുക."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = localize(
                    lang,
                    en = "Nothing is sent until you tap Ask AI. If you ask, the selected provider receives only this summary: ${selected.payloadSummary.en}",
                    ml = "നിങ്ങൾ Ask AI അമർത്തുന്നതുവരെ ഒന്നും അയക്കില്ല. അയച്ചാൽ തിരഞ്ഞെടുത്ത provider-ന് ഈ സംഗ്രഹം മാത്രം ലഭിക്കും: ${selected.payloadSummary.ml}"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        loading = true
                        reply = null
                        errorMessage = ""
                        scope.launch {
                            val result = repository.ask(settings, selected)
                            reply = result.getOrNull()
                            errorMessage = result.exceptionOrNull()?.let(AiErrors::userFacingMessage).orEmpty()
                            hasStoredKey = repository.hasStoredKey()
                            loading = false
                        }
                    },
                    enabled = settings.enabled && hasStoredKey && !loading,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (loading) {
                            localize(lang, "Asking...", "ചോദിക്കുന്നു...")
                        } else {
                            localize(lang, "Ask AI", "Ask AI")
                        }
                    )
                }
                TextButton(
                    onClick = {
                        reply = null
                        errorMessage = ""
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(localize(lang, "Reset", "Reset"))
                }
            }

            if (!settings.enabled || !hasStoredKey) {
                Text(
                    text = if (!settings.enabled) {
                        localize(
                            lang,
                            en = "AI is off, so this card stays local-only.",
                            ml = "AI ഓഫ് ആണ്, അതിനാൽ ഈ കാർഡ് ലോക്കൽ-only ആയി തുടരും."
                        )
                    } else {
                        localize(
                            lang,
                            en = "Add and test an API key in Settings to send this prompt.",
                            ml = "ഈ prompt അയക്കാൻ Settings-ൽ API key ചേർത്ത് test ചെയ്യുക."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (errorMessage.isNotBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            reply?.let { result ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${AiProviderDefaults.label(result.provider)} • ${result.model}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = result.text,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }

    if (framed) {
        ElevatedCard(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Content()
        }
    } else {
        Content()
    }
}

private fun formatReplyStatus(
    lang: Language,
    reply: AiAssistantReply,
    success: Boolean
): String {
    return if (success) {
        localize(
            lang,
            en = "Connected to ${AiProviderDefaults.label(reply.provider)} with ${reply.model}.",
            ml = "${AiProviderDefaults.label(reply.provider)}-ലേക്ക് ${reply.model} ഉപയോഗിച്ച് കണക്റ്റ് ചെയ്തു."
        )
    } else {
        ""
    }
}

@Composable
private fun LocalVerificationSummary(
    snapshot: PrayerTimeVerificationSnapshot,
    lang: Language
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                Text(
                    text = snapshot.gpsLocation.name,
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Text(
                text = localize(
                    lang,
                    "Nearest Kerala area: ${snapshot.nearestKeralaArea}",
                    "ഏറ്റവും അടുത്ത കേരള പ്രദേശം: ${snapshot.nearestKeralaArea}"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = localize(
                    lang,
                    "Timezone: ${snapshot.timeZoneId} • Method: ${snapshot.method.name}",
                    "Timezone: ${snapshot.timeZoneId} • രീതി: ${snapshot.method.name}"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = localize(
                    lang,
                    "Prayer source: local calculation. Community timetable status: ${snapshot.communityTimetable.status.name}.",
                    "Prayer source: local calculation. Community timetable നില: ${snapshot.communityTimetable.status.name}."
                ),
                style = MaterialTheme.typography.bodySmall
            )
            mainPrayerNames.forEach { prayer ->
                val prayerTime = snapshot.displayedPrayerTimes[prayer] ?: return@forEach
                Text(
                    text = "${Formatters.prayerName(prayer, lang)}: ${Formatters.time(prayerTime.time)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun VerificationResultSummary(
    report: PrayerTimeVerificationReport,
    currentCorrectionMinutes: Map<PrayerName, Int>,
    lang: Language
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = report.normalizedPlace,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = localize(
                    lang,
                    "Confidence: ${report.confidencePercent}%",
                    "വിശ്വാസ്യത: ${report.confidencePercent}%"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = localize(
                    lang,
                    "Source status: ${verificationSourceStatusText(report.sourceStatus, lang)}",
                    "Source നില: ${verificationSourceStatusText(report.sourceStatus, lang)}"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = localize(
                    lang,
                    "Likely Kerala area: ${report.likelyKeralaArea}",
                    "സാധ്യതയുള്ള കേരള പ്രദേശം: ${report.likelyKeralaArea}"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = report.conciseExplanation,
                style = MaterialTheme.typography.bodyMedium
            )
            if (report.sourceUrls.isNotEmpty()) {
                Text(
                    text = report.sourceUrls.joinToString(separator = "\n"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            report.differences.forEach { difference ->
                val currentCorrection = currentCorrectionMinutes[difference.prayer] ?: 0
                val suggestion = report.suggestedCorrectionMinutes[difference.prayer]
                val changeLabel = suggestion?.let { " -> $it" }.orEmpty()
                Text(
                    text = buildString {
                        append(Formatters.prayerName(difference.prayer, lang))
                        append(": ")
                        append(
                            difference.minutes?.let { minutes ->
                                if (lang == Language.EN) {
                                    "$minutes min"
                                } else {
                                    "$minutes മിനിറ്റ്"
                                }
                            } ?: localize(lang, "no numeric difference", "സംഖ്യാത്മക വ്യത്യാസമില്ല")
                        )
                        append(" • ")
                        append(
                            localize(
                                lang,
                                "current correction $currentCorrection$changeLabel",
                                "ഇപ്പോഴത്തെ correction $currentCorrection$changeLabel"
                            )
                        )
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = difference.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun verificationSourceStatusText(
    status: PrayerTimeVerificationSourceStatus,
    lang: Language
): String {
    return when (status) {
        PrayerTimeVerificationSourceStatus.LOCAL_ONLY -> localize(lang, "Local only", "ലോക്കൽ മാത്രം")
        PrayerTimeVerificationSourceStatus.AI_INTERPRETATION -> localize(
            lang,
            "AI interpretation, not live verified",
            "AI വ്യാഖ്യാനം, live verified അല്ല"
        )
        PrayerTimeVerificationSourceStatus.UNVERIFIED -> localize(
            lang,
            "Unverified: no cited source URL returned",
            "സ്ഥിരീകരിക്കാത്തത്: cited source URL തിരികെ വന്നില്ല"
        )
        PrayerTimeVerificationSourceStatus.LIVE_VERIFIED -> localize(
            lang,
            "Live verified with cited sources",
            "cited sources ഉപയോഗിച്ച് live verified"
        )
    }
}

private fun localize(lang: Language, en: String, ml: String): String {
    return if (lang == Language.EN) en else ml
}
