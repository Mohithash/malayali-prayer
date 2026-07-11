package com.malayaliprayer.app.domain

import android.content.Context
import android.net.ConnectivityManager
import com.malayaliprayer.app.data.AiAssistantSettings
import com.malayaliprayer.app.data.AiProvider
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.DailyPrayerTimes
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.data.PrayerName
import com.malayaliprayer.app.data.PrayerTime
import com.malayaliprayer.app.data.IqamaProfile
import com.malayaliprayer.app.persistence.SecureApiKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.Locale

enum class AiPromptPreset {
    PRAYER_GUIDANCE,
    JANAZAH,
    EID,
    RAMADAN_PLANNING,
    WEEKLY_INSIGHTS
}

data class AiPromptDraft(
    val preset: AiPromptPreset,
    val title: LocalizedText,
    val description: LocalizedText,
    val offlineSummary: LocalizedText,
    val payloadSummary: LocalizedText,
    val promptText: String
)

data class AiAssistantReply(
    val provider: AiProvider,
    val model: String,
    val text: String
)

internal data class AiAssistantExchange(
    val reply: AiAssistantReply,
    val rawResponse: JSONObject,
    val providerSourceUrls: List<String>,
    val liveSearchUsed: Boolean
)

internal class AiHttpException(
    val statusCode: Int,
    val endpointLabel: String
) : IOException("AI provider returned HTTP $statusCode from $endpointLabel.")

internal object AiProviderDefaults {
    fun model(provider: AiProvider): String = when (provider) {
        AiProvider.OPENAI -> "gpt-4.1-mini"
        AiProvider.GEMINI -> "gemini-2.5-flash"
        AiProvider.ANTHROPIC -> "claude-3-5-haiku-latest"
        AiProvider.OPENROUTER -> "openai/gpt-4.1-mini"
        AiProvider.CUSTOM_OPENAI -> "gpt-4.1-mini"
    }

    fun label(provider: AiProvider): String = when (provider) {
        AiProvider.OPENAI -> "OpenAI"
        AiProvider.GEMINI -> "Gemini"
        AiProvider.ANTHROPIC -> "Anthropic Claude"
        AiProvider.OPENROUTER -> "OpenRouter"
        AiProvider.CUSTOM_OPENAI -> "Custom OpenAI-compatible"
    }
}

interface AiJsonHttpClient {
    suspend fun postJson(
        url: String,
        headers: Map<String, String>,
        body: JSONObject,
        endpointLabel: String
    ): JSONObject
}

class ActiveNetworkAiJsonHttpClient(
    context: Context? = null,
    private val openConnection: (URL) -> HttpURLConnection = context?.applicationContext?.let { appContext ->
        { url: URL -> openHttpConnection(appContext, url) }
    } ?: { url: URL ->
        url.openConnection() as HttpURLConnection
    }
) : AiJsonHttpClient {
    override suspend fun postJson(
        url: String,
        headers: Map<String, String>,
        body: JSONObject,
        endpointLabel: String
    ): JSONObject = withContext(Dispatchers.IO) {
        var lastFailure: IOException? = null
        repeat(MAX_ATTEMPTS) { attempt ->
            var connection: HttpURLConnection? = null
            try {
                connection = openConnection(URL(url)).apply {
                    requestMethod = "POST"
                    connectTimeout = CONNECT_TIMEOUT_MILLIS
                    readTimeout = READ_TIMEOUT_MILLIS
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", USER_AGENT)
                    headers.forEach { (name, value) -> setRequestProperty(name, value) }
                }
                connection.outputStream.bufferedWriter().use { writer -> writer.write(body.toString()) }
                val responseCode = connection.responseCode
                val responseText = (if (responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream ?: connection.inputStream
                }).bufferedReader().use { it.readText() }
                if (responseCode !in 200..299) {
                    throw AiHttpException(responseCode, endpointLabel)
                }
                return@withContext JSONObject(responseText)
            } catch (error: IOException) {
                lastFailure = error
                if (!isRetryable(error) || attempt == MAX_ATTEMPTS - 1) {
                    throw error
                }
                Thread.sleep(RETRY_BACKOFF_MILLIS[attempt.coerceIn(0, RETRY_BACKOFF_MILLIS.lastIndex)])
            } catch (error: JSONException) {
                throw IOException("Provider returned unreadable JSON.", error)
            } finally {
                connection?.disconnect()
            }
        }
        throw lastFailure ?: IOException("Provider request failed without a response.")
    }

    private fun isRetryable(error: IOException): Boolean {
        return error is UnknownHostException ||
            error is SocketException ||
            error is ConnectException ||
            error is SocketTimeoutException ||
            (error is AiHttpException && (error.statusCode == 429 || error.statusCode >= 500))
    }

    companion object {
        private const val MAX_ATTEMPTS = 3
        private const val CONNECT_TIMEOUT_MILLIS = 8_000
        private const val READ_TIMEOUT_MILLIS = 12_000
        private const val USER_AGENT = "MalayaliPrayer/1.0"
        private val RETRY_BACKOFF_MILLIS = longArrayOf(350L, 700L)

        private fun openHttpConnection(context: Context, url: URL): HttpURLConnection {
            val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
            val activeNetwork = connectivityManager?.activeNetwork
            val connection = if (activeNetwork != null) {
                activeNetwork.openConnection(url)
            } else {
                url.openConnection()
            }
            return connection as HttpURLConnection
        }
    }
}

class AiAssistantRepository(
    context: Context,
    private val secureStore: SecureApiKeyStore = SecureApiKeyStore(context.applicationContext),
    private val httpClient: AiJsonHttpClient = ActiveNetworkAiJsonHttpClient(context.applicationContext)
) {
    fun hasStoredKey(): Boolean = secureStore.hasSecret()

    fun maskedKey(): String = secureStore.masked()

    fun saveKey(secret: String) {
        secureStore.save(secret)
    }

    fun clearKey() {
        secureStore.clear()
    }

    suspend fun test(settings: AiAssistantSettings, pendingKey: String? = null): Result<AiAssistantReply> {
        return runCatching {
            val key = resolveKey(pendingKey)
            requestExchange(
                settings = settings.copy(enabled = true),
                apiKey = key,
                prompt = "Reply with exactly OK."
            ).reply
        }
    }

    suspend fun ask(settings: AiAssistantSettings, draft: AiPromptDraft): Result<AiAssistantReply> {
        return runCatching {
            check(settings.enabled) { "AI assistant is disabled." }
            requestExchange(
                settings = settings,
                apiKey = resolveKey(),
                prompt = draft.promptText
            ).reply
        }
    }

    suspend fun verifyPrayerTimes(
        settings: AiAssistantSettings,
        prompt: PrayerTimeVerificationPrompt
    ): Result<PrayerTimeVerificationReport> {
        return runCatching {
            check(settings.enabled) { "AI assistant is disabled." }
            val exchange = requestExchange(
                settings = settings,
                apiKey = resolveKey(),
                prompt = prompt.promptText,
                liveSearchRequested = prompt.liveSearchRequested
            )
            PrayerTimeVerificationParser.parse(
                rawText = exchange.reply.text,
                providerSourceUrls = exchange.providerSourceUrls,
                liveSearchRequested = exchange.liveSearchUsed
            )
        }
    }

    private fun resolveKey(pendingKey: String? = null): String {
        val candidate = pendingKey?.trim().orEmpty()
        if (candidate.isNotBlank()) {
            secureStore.save(candidate)
            return candidate
        }
        return secureStore.load()?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("No API key is saved for the selected provider.")
    }

    private suspend fun requestExchange(
        settings: AiAssistantSettings,
        apiKey: String,
        prompt: String,
        liveSearchRequested: Boolean = false
    ): AiAssistantExchange {
        val model = settings.model.ifBlank { AiProviderDefaults.model(settings.provider) }
        val normalizedBase = settings.customBaseUrl.trim().trimEnd('/')
        val endpointLabel = AiProviderDefaults.label(settings.provider)
        val liveSearchEnabled = liveSearchRequested &&
            PrayerTimeVerificationFactory.supportsLiveSearch(settings.provider)
        val (url, headers, body) = when (settings.provider) {
            AiProvider.OPENAI -> Triple(
                "https://api.openai.com/v1/responses",
                mapOf("Authorization" to "Bearer $apiKey"),
                JSONObject()
                    .put("model", model)
                    .put("input", prompt)
                    .apply {
                        if (liveSearchEnabled) {
                            put(
                                "tools",
                                JSONArray().put(
                                    JSONObject().put("type", "web_search")
                                )
                            )
                        }
                    }
            )
            AiProvider.GEMINI -> Triple(
                "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent",
                mapOf("x-goog-api-key" to apiKey),
                JSONObject()
                    .put(
                        "contents",
                        JSONArray().put(
                            JSONObject().put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", prompt))
                            )
                        )
                    )
                    .apply {
                        if (liveSearchEnabled) {
                            put(
                                "tools",
                                JSONArray().put(
                                    JSONObject().put("googleSearch", JSONObject())
                                )
                            )
                        }
                    }
            )
            AiProvider.ANTHROPIC -> Triple(
                "https://api.anthropic.com/v1/messages",
                mapOf(
                    "x-api-key" to apiKey,
                    "anthropic-version" to "2023-06-01"
                ),
                JSONObject()
                    .put("model", model)
                    .put("max_tokens", 320)
                    .put(
                        "messages",
                        JSONArray().put(
                            JSONObject()
                                .put("role", "user")
                                .put("content", prompt)
                        )
                    )
            )
            AiProvider.OPENROUTER -> Triple(
                "https://openrouter.ai/api/v1/chat/completions",
                mapOf("Authorization" to "Bearer $apiKey"),
                chatCompletionsBody(model, prompt)
            )
            AiProvider.CUSTOM_OPENAI -> {
                check(normalizedBase.isNotBlank()) { "Enter a base URL for the custom provider." }
                Triple(
                    "$normalizedBase/chat/completions",
                    mapOf("Authorization" to "Bearer $apiKey"),
                    chatCompletionsBody(model, prompt)
                )
            }
        }

        val response = httpClient.postJson(url, headers, body, endpointLabel)
        val text = AiResponseParser.extractText(settings.provider, response)
        if (text.isBlank()) {
            throw IOException("Provider returned an empty response.")
        }
        val reply = AiAssistantReply(
            provider = settings.provider,
            model = model,
            text = text.trim()
        )
        return AiAssistantExchange(
            reply = reply,
            rawResponse = response,
            providerSourceUrls = AiResponseParser.extractSourceUrls(settings.provider, response),
            liveSearchUsed = liveSearchEnabled
        )
    }

    private fun chatCompletionsBody(model: String, prompt: String): JSONObject {
        return JSONObject()
            .put("model", model)
            .put(
                "messages",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", prompt)
                )
            )
    }
}

internal object AiResponseParser {
    fun extractText(provider: AiProvider, json: JSONObject): String {
        return when (provider) {
            AiProvider.OPENAI -> parseOpenAiResponses(json)
            AiProvider.GEMINI -> parseGemini(json)
            AiProvider.ANTHROPIC -> parseAnthropic(json)
            AiProvider.OPENROUTER,
            AiProvider.CUSTOM_OPENAI -> parseChatCompletions(json)
        }
    }

    fun parseOpenAiResponses(json: JSONObject): String {
        json.optString("output_text").takeIf { it.isNotBlank() }?.let { return it }
        val output = json.optJSONArray("output").orEmpty()
        return buildString {
            for (index in 0 until output.length()) {
                val item = output.optJSONObject(index) ?: continue
                val content = item.optJSONArray("content").orEmpty()
                for (contentIndex in 0 until content.length()) {
                    val block = content.optJSONObject(contentIndex) ?: continue
                    val text = block.optString("text")
                        .ifBlank { block.optString("output_text") }
                    if (text.isNotBlank()) {
                        if (isNotBlank()) append('\n')
                        append(text)
                    }
                }
            }
        }
    }

    fun parseGemini(json: JSONObject): String {
        val candidates = json.optJSONArray("candidates").orEmpty()
        val first = candidates.optJSONObject(0) ?: return ""
        val parts = first.optJSONObject("content")?.optJSONArray("parts").orEmpty()
        return buildString {
            for (index in 0 until parts.length()) {
                val part = parts.optJSONObject(index) ?: continue
                val text = part.optString("text")
                if (text.isNotBlank()) {
                    if (isNotBlank()) append('\n')
                    append(text)
                }
            }
        }
    }

    fun parseAnthropic(json: JSONObject): String {
        val content = json.optJSONArray("content").orEmpty()
        return buildString {
            for (index in 0 until content.length()) {
                val block = content.optJSONObject(index) ?: continue
                if (block.optString("type") == "text") {
                    val text = block.optString("text")
                    if (text.isNotBlank()) {
                        if (isNotBlank()) append('\n')
                        append(text)
                    }
                }
            }
        }
    }

    fun parseChatCompletions(json: JSONObject): String {
        val choices = json.optJSONArray("choices").orEmpty()
        val message = choices.optJSONObject(0)?.optJSONObject("message") ?: return ""
        val content = message.opt("content")
        return when (content) {
            is String -> content
            is JSONArray -> buildString {
                for (index in 0 until content.length()) {
                    val part = content.optJSONObject(index) ?: continue
                    val text = part.optString("text")
                    if (text.isNotBlank()) {
                        if (isNotBlank()) append('\n')
                        append(text)
                    }
                }
            }
            else -> ""
        }
    }

    fun extractSourceUrls(provider: AiProvider, json: JSONObject): List<String> {
        return when (provider) {
            AiProvider.OPENAI -> extractOpenAiSourceUrls(json)
            AiProvider.GEMINI -> extractUrlsDeep(json)
            AiProvider.ANTHROPIC,
            AiProvider.OPENROUTER,
            AiProvider.CUSTOM_OPENAI -> emptyList()
        }.distinct()
    }

    private fun extractOpenAiSourceUrls(json: JSONObject): List<String> {
        val output = json.optJSONArray("output").orEmpty()
        return buildList {
            for (index in 0 until output.length()) {
                val item = output.optJSONObject(index) ?: continue
                if (item.optString("type") != "web_search_call") continue
                val action = item.optJSONObject("action") ?: continue
                val sources = action.optJSONArray("sources").orEmpty()
                for (sourceIndex in 0 until sources.length()) {
                    val source = sources.optJSONObject(sourceIndex) ?: continue
                    val url = source.optString("url").trim()
                    if (url.startsWith("http://") || url.startsWith("https://")) {
                        add(url)
                    }
                }
            }
        }
    }

    private fun extractUrlsDeep(value: Any?): List<String> {
        return when (value) {
            is JSONObject -> buildList {
                val keys = value.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val child = value.opt(key)
                    if ((key.equals("url", ignoreCase = true) || key.equals("uri", ignoreCase = true)) &&
                        child is String &&
                        (child.startsWith("http://") || child.startsWith("https://"))
                    ) {
                        add(child)
                    }
                    addAll(extractUrlsDeep(child))
                }
            }
            is JSONArray -> buildList {
                for (index in 0 until value.length()) {
                    addAll(extractUrlsDeep(value.opt(index)))
                }
            }
            else -> emptyList()
        }
    }
}

object AiErrors {
    fun userFacingMessage(error: Throwable): String {
        return when (error) {
            is IllegalStateException -> error.message ?: "AI assistant is not ready."
            is AiHttpException -> when (error.statusCode) {
                401, 403 -> "The provider rejected the API key."
                404 -> "The provider endpoint or model could not be found."
                408 -> "The provider timed out."
                429 -> "The provider rate-limited the request."
                in 500..599 -> "The provider is having a server problem right now."
                else -> "The provider returned HTTP ${error.statusCode}."
            }
            is SocketTimeoutException -> "The provider did not answer in time."
            is UnknownHostException,
            is ConnectException -> "A network connection was not available."
            is IOException -> "The AI request failed. Please check the provider settings and try again."
            else -> "The AI request could not be completed."
        }
    }
}

object AiPromptFactory {
    private fun answerLanguage(lang: Language): String = when (lang) {
        Language.EN -> "English"
        Language.ML -> "Malayalam"
    }

    fun prayerGuidance(
        prayer: PrayerTime,
        method: CalculationMethod,
        lang: Language
    ): AiPromptDraft {
        val prayerName = Formatters.prayerName(prayer.name, lang)
        return AiPromptDraft(
            preset = AiPromptPreset.PRAYER_GUIDANCE,
            title = LocalizedText(
                en = "Prayer guidance",
                ml = "നമസ്കാര മാർഗനിർദേശം"
            ),
            description = LocalizedText(
                en = "A short provider-backed explanation for this prayer block.",
                ml = "ഈ നമസ്കാര സമയത്തിനുള്ള ചെറിയ provider-based വിശദീകരണം."
            ),
            offlineSummary = LocalizedText(
                en = "The local prayer-details cards stay available offline for Sunnah, dhikr, Janazah, and Eid reminders.",
                ml = "സുന്നത്ത്, ദിക്ർ, ജനാസ, ഈദ് ഓർമ്മപ്പെടുത്തലുകൾക്കുള്ള ലോക്കൽ prayer-details കാർഡുകൾ ഓഫ്‌ലൈൻ ആയാലും ലഭ്യമാണ്."
            ),
            payloadSummary = LocalizedText(
                en = "Will send the prayer name and selected method only. No coordinates or prayer history are included.",
                ml = "നമസ്കാര പേരും തിരഞ്ഞെടുത്ത രീതിയും മാത്രം അയക്കും. കോ-ഓർഡിനേറ്റുകളും prayer history-യും ഉൾപ്പെടില്ല."
            ),
            promptText = buildString {
                append("You are helping inside a Malayali Muslim prayer app. ")
                append("Answer in ${answerLanguage(lang)}. Keep it concise, practical, and gentle. ")
                append("This is not a fatwa; say one sentence that local imam or masjid practice should be followed where views differ. ")
                append("The user opened guidance for ")
                append(prayerName)
                append(" using the ")
                append(method.name.lowercase(Locale.ENGLISH))
                append(" method. ")
                append("Give: 1) one short overview, 2) key Sunnah or nafl reminders, 3) one short dhikr or dua reminder. ")
                append("Avoid mentioning coordinates, user history, or extra unrelated rulings.")
            }
        )
    }

    fun janazah(lang: Language): AiPromptDraft {
        return AiPromptDraft(
            preset = AiPromptPreset.JANAZAH,
            title = LocalizedText(
                en = "Janazah overview",
                ml = "ജനാസ അവലോകനം"
            ),
            description = LocalizedText(
                en = "A short explanation of Janazah prayer basics.",
                ml = "ജനാസ നമസ്കാരത്തിന്റെ അടിസ്ഥാന കാര്യങ്ങളുടെ ചെറിയ വിശദീകരണം."
            ),
            offlineSummary = LocalizedText(
                en = "The local Janazah card already covers the broad steps and reminds you to follow your local imam.",
                ml = "ലോക്കൽ ജനാസ കാർഡ് പ്രധാന ഘട്ടങ്ങളും നിങ്ങളുടെ ലോക്കൽ ഇമാമിനെ പിന്തുടരണമെന്ന് ഉള്ള ഓർമ്മപ്പെടുത്തലും ഇതിനകം ഉൾക്കൊള്ളുന്നു."
            ),
            payloadSummary = LocalizedText(
                en = "Will send only the Janazah preset text. No personal history or location data is included.",
                ml = "ജനാസ preset text മാത്രം അയക്കും. വ്യക്തിഗത history-യും location data-യും ഉൾപ്പെടില്ല."
            ),
            promptText = buildString {
                append("Answer in ${answerLanguage(lang)}. ")
                append("Give a concise Janazah prayer overview for a general audience in Kerala. ")
                append("Include the broad flow, what usually varies by school, and one sentence advising the user to follow their local imam or masjid team. ")
                append("This is not a fatwa. Keep it under 6 short bullet points.")
            }
        )
    }

    fun eid(lang: Language): AiPromptDraft {
        return AiPromptDraft(
            preset = AiPromptPreset.EID,
            title = LocalizedText(
                en = "Eid prayer overview",
                ml = "ഈദ് നമസ്കാര അവലോകനം"
            ),
            description = LocalizedText(
                en = "A short explanation of Eid prayer basics.",
                ml = "ഈദ് നമസ്കാരത്തിന്റെ അടിസ്ഥാന കാര്യങ്ങളുടെ ചെറിയ വിശദീകരണം."
            ),
            offlineSummary = LocalizedText(
                en = "The local Eid card stays available offline and highlights where takbir counts can vary.",
                ml = "ലോക്കൽ ഈദ് കാർഡ് ഓഫ്‌ലൈൻ ആയാലും ലഭ്യമാണ്; തക്ബീർ എണ്ണം മാറാവുന്നിടങ്ങൾ അത് വ്യക്തമാക്കുന്നു."
            ),
            payloadSummary = LocalizedText(
                en = "Will send only the Eid preset text. No personal history or location data is included.",
                ml = "ഈദ് preset text മാത്രം അയക്കും. വ്യക്തിഗത history-യും location data-യും ഉൾപ്പെടില്ല."
            ),
            promptText = buildString {
                append("Answer in ${answerLanguage(lang)}. ")
                append("Give a concise Eid prayer overview for a general audience in Kerala. ")
                append("Mention the broad prayer flow, extra takbirs, khutbah after prayer, and one sentence advising the user to follow their local imam where school practices differ. ")
                append("This is not a fatwa. Keep it under 6 short bullet points.")
            }
        )
    }

    fun ramadanPlanning(
        now: ZonedDateTime,
        daily: DailyPrayerTimes,
        profile: IqamaProfile,
        lang: Language
    ): AiPromptDraft {
        val fajr = daily[PrayerName.FAJR]?.time
        val maghrib = daily[PrayerName.MAGHRIB]?.time
        val isha = daily[PrayerName.ISHA]?.time
        val taraweeh = isha?.plusMinutes(profile.taraweehOffsetMinutes.toLong())
        val summaryEn = buildString {
            append("Today: ")
            append("Suhoor until ${fajr?.let(Formatters::time) ?: "-"}, ")
            append("Iftar at ${maghrib?.let(Formatters::time) ?: "-"}, ")
            append("Taraweeh around ${taraweeh?.let(Formatters::time) ?: "-"}.\n")
            append("Keep hydration, Qur'an time, family, and community support simple and steady.")
        }
        val summaryMl = buildString {
            append("ഇന്ന്: ")
            append("സുഹൂർ ${fajr?.let(Formatters::time) ?: "-"} വരെ, ")
            append("ഇഫ്താർ ${maghrib?.let(Formatters::time) ?: "-"} ന്, ")
            append("തറാവീഹ് ഏകദേശം ${taraweeh?.let(Formatters::time) ?: "-"}.\n")
            append("വെള്ളം, ഖുർആൻ സമയം, കുടുംബം, സമൂഹ പിന്തുണ എന്നിവ ലളിതവും സ്ഥിരവുമാക്കി വെക്കുക.")
        }
        return AiPromptDraft(
            preset = AiPromptPreset.RAMADAN_PLANNING,
            title = LocalizedText(
                en = "Ramadan planning",
                ml = "റമദാൻ പ്ലാനിംഗ്"
            ),
            description = LocalizedText(
                en = "A short provider-backed plan for today's Ramadan rhythm.",
                ml = "ഇന്നത്തെ റമദാൻ റിതത്തിനുള്ള ചെറിയ provider-backed പ്ലാൻ."
            ),
            offlineSummary = LocalizedText(en = summaryEn, ml = summaryMl),
            payloadSummary = LocalizedText(
                en = "Will send today's Suhoor/Fajr, Iftar/Maghrib, and Taraweeh timing summary only. No coordinates or prayer history are included.",
                ml = "ഇന്നത്തെ സുഹൂർ/ഫജർ, ഇഫ്താർ/മഗ്റിബ്, തറാവീഹ് ടൈമിംഗ് സംഗ്രഹം മാത്രം അയക്കും. കോ-ഓർഡിനേറ്റുകളും prayer history-യും ഉൾപ്പെടില്ല."
            ),
            promptText = buildString {
                append("Answer in ${answerLanguage(lang)}. ")
                append("This is not a fatwa. Give a concise Ramadan plan for today using these times: ")
                append("Suhoor until ${fajr?.let(Formatters::time) ?: "-"}, ")
                append("Iftar at ${maghrib?.let(Formatters::time) ?: "-"}, ")
                append("Taraweeh around ${taraweeh?.let(Formatters::time) ?: "-"}. ")
                append("Keep it to 5 short bullets covering hydration, Qur'an, family, community, and worship pacing. ")
                append("Do not ask for location.")
            }
        )
    }

    fun weeklyInsights(
        today: LocalDate,
        insights: PrayerInsights,
        lang: Language
    ): AiPromptDraft {
        val topMissed = insights.missedBreakdown.firstOrNull()?.takeIf { it.second > 0 }
        val topMissedLabelEn = topMissed?.let { Formatters.prayerName(it.first, Language.EN) } ?: "None"
        val topMissedLabelMl = topMissed?.let { Formatters.prayerName(it.first, Language.ML) } ?: "ഇല്ല"
        return AiPromptDraft(
            preset = AiPromptPreset.WEEKLY_INSIGHTS,
            title = LocalizedText(
                en = "Weekly insights",
                ml = "ആഴ്ചയിലെ ഇൻസൈറ്റ്സ്"
            ),
            description = LocalizedText(
                en = "A short provider-backed reflection on local completion trends.",
                ml = "ലോക്കൽ completion trend-കളെക്കുറിച്ചുള്ള ചെറിയ provider-backed പ്രതിഫലനം."
            ),
            offlineSummary = LocalizedText(
                en = "Local summary for $today: 7-day ${insights.weekly.completedCount}/${insights.weekly.possibleCount}, 30-day ${insights.monthly.completedCount}/${insights.monthly.possibleCount}. Top missed: $topMissedLabelEn. ${insights.suggestion.en}",
                ml = "$today നുള്ള ലോക്കൽ സംഗ്രഹം: 7-ദിവസം ${insights.weekly.completedCount}/${insights.weekly.possibleCount}, 30-ദിവസം ${insights.monthly.completedCount}/${insights.monthly.possibleCount}. കൂടുതൽ നഷ്ടമായത്: $topMissedLabelMl. ${insights.suggestion.ml}"
            ),
            payloadSummary = LocalizedText(
                en = "Will send only 7/30-day totals, missed-prayer trend, and one top missed prayer. No raw prayer history or coordinates are included.",
                ml = "7/30-ദിവസത്തെ മൊത്തം സംഖ്യകൾ, നഷ്ടമായ നമസ്കാര പ്രവണതി, ഏറ്റവും കൂടുതൽ നഷ്ടമായ ഒരു നമസ്കാരം എന്നിവ മാത്രം അയക്കും. raw prayer history-യും കോ-ഓർഡിനേറ്റുകളും ഉൾപ്പെടില്ല."
            ),
            promptText = buildString {
                append("Answer in ${answerLanguage(lang)}. ")
                append("This is not a fatwa. The app's local prayer insights for $today are: ")
                append("7-day completion ${insights.weekly.completedCount}/${insights.weekly.possibleCount}; ")
                append("30-day completion ${insights.monthly.completedCount}/${insights.monthly.possibleCount}; ")
                append("missed trend ${insights.missedTrend.name.lowercase(Locale.ENGLISH)}; ")
                append("top missed prayer ${topMissedLabelEn}. ")
                append("Give 3 short bullets: encouragement, one gentle pattern you notice, and one practical suggestion. ")
                append("Do not ask for location or repeat raw history.")
            }
        )
    }
}

private fun JSONArray?.orEmpty(): JSONArray = this ?: JSONArray()
