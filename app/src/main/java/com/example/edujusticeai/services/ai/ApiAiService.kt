package com.example.edujusticeai.services.ai

import android.content.Context
import android.net.Uri
import com.example.edujusticeai.BuildConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class ApiAiService(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val geminiKey: String get() = BuildConfig.GEMINI_API_KEY

    // ---- Models ----
    @Serializable data class TextEmotionResult(
        val riskLevel: String,
        val emotions: List<String>,
        val explanation: String
    )

    @Serializable data class ModerationResult(
        val safe: Boolean,
        val categories: List<String> = emptyList(),
        val reason: String = ""
    )

    @Serializable data class LegalAssistResult(
        val law: String,
        val steps: List<String>,
        val helplines: List<String> = emptyList(),
        val explanation: String
    )

    @Serializable data class ChatMsg(
        val role: String,
        val content: String
    )

    // ---- Public Facade ----
    suspend fun analyzeTextEmotion(text: String): Result<TextEmotionResult> = runCatching {
        require(geminiKey.isNotEmpty()) { "{\"error\": \"Authentication error, API token missing/invalid\"}" }
        val prompt = """
            You are an emotion and risk analyzer for student wellbeing. Return STRICT JSON only with keys riskLevel (Low/Medium/High), emotions (array), explanation.
            Text: "$text"
        """.trimIndent()
        val body = Gemini.requestBody(prompt)
        val request = Request.Builder()
            .url(Gemini.url("gemini-1.5-flash"))
            .header("Content-Type", "application/json")
            .header("x-goog-api-key", geminiKey)
            .post(body)
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                if (resp.code == 401 || resp.code == 403) error("{\"error\": \"Authentication error, API token missing/invalid\"}")
                val body = resp.body?.string()
                error("Gemini HTTP ${resp.code}: ${body ?: ""}")
            }
            val raw = resp.body?.string() ?: error("Empty body")
            val content = Gemini.extractText(raw)
            // Parse JSON from model output
            json.decodeFromString(TextEmotionResult.serializer(), content)
        }
    }

    suspend fun moderationAPI(text: String): Result<ModerationResult> = runCatching {
        require(geminiKey.isNotEmpty()) { "Missing GEMINI_API_KEY in local.properties" }
        val prompt = """
            Act as a safety filter. Return JSON: {"safe": true|false, "categories": [..], "reason": "..."} for the following text: "$text".
        """.trimIndent()
        val body = Gemini.requestBody(prompt)
        val request = Request.Builder()
            .url(Gemini.url("gemini-1.5-flash"))
            .header("Content-Type", "application/json")
            .header("x-goog-api-key", geminiKey)
            .post(body)
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val body = resp.body?.string()
                error("Gemini HTTP ${resp.code}: ${body ?: ""}")
            }
            val raw = resp.body?.string() ?: error("Empty body")
            val content = Gemini.extractText(raw)
            json.decodeFromString(ModerationResult.serializer(), content)
        }
    }

    // Stubs for later (voice/image/geo). Implement similarly using Gemini.
    suspend fun analyzeVoiceEmotion(uri: Uri) = Result.failure<Unit>(NotImplementedError())
    suspend fun analyzeImageEvidence(uri: Uri) = Result.failure<Unit>(NotImplementedError())
    suspend fun legalAssistant(prompt: String): Result<LegalAssistResult> = runCatching {
        require(geminiKey.isNotEmpty()) { "Missing GEMINI_API_KEY in local.properties" }
        val sys = """
            You are an Indian education legal assistant. Analyze the user's issue and output STRICT JSON with keys: 
            {"law": string, "steps": [string], "helplines": [string], "explanation": string}.
        """.trimIndent()
        val body = Gemini.requestBody(sys + "\nUser: " + prompt)
        val req = Request.Builder()
            .url(Gemini.url("gemini-1.5-flash"))
            .header("Content-Type", "application/json")
            .header("x-goog-api-key", geminiKey)
            .post(body)
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                if (resp.code == 401 || resp.code == 403) error("{\"error\": \"Authentication error, API token missing/invalid\"}")
                val body = resp.body?.string()
                error("Gemini HTTP ${resp.code}: ${body ?: ""}")
            }
            val content = Gemini.extractText(resp.body?.string() ?: error("Empty"))
            json.decodeFromString(LegalAssistResult.serializer(), content)
        }
    }

    suspend fun mentalHealthChat(messages: List<ChatMsg>): Result<ChatMsg> = runCatching {
        try {
            val localAi = com.example.edujusticeai.BuildConfig.LOCALAI_BASE_URL
            if (localAi.isNotBlank()) {
                // OpenAI-compatible chat completions
                val payload = "{" +
                        "\"model\":\"gpt-3.5-turbo\",\"messages\":[" +
                        messages.joinToString("", transform = { "{" + "\"role\":\"${it.role}\",\"content\":\"${it.content.replace("\"","\\\"")}\"}" }) +
                        "]}"
                val reqBuilder = Request.Builder()
                    .url(localAi.trimEnd('/') + "/v1/chat/completions")
                    .header("Content-Type", "application/json")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                val localKey = com.example.edujusticeai.BuildConfig.LOCALAI_API_KEY
                if (localKey.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer $localKey")
                }
                val req = reqBuilder.build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string() ?: error("Empty body")
                    if (!resp.isSuccessful) error("LocalAI HTTP ${resp.code}: $raw")
                    val obj = json.parseToJsonElement(raw).jsonObject
                    val choices = obj["choices"]?.jsonArray
                    val content = choices?.firstOrNull()?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
                        ?: obj["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
                        ?: ""
                    return@runCatching ChatMsg("assistant", content)
                }
            } else {
                require(geminiKey.isNotEmpty()) { "{\"error\": \"Authentication error, API token missing/invalid\"}" }
                val history = buildString {
                    append("You are a friendly mental health counsellor for students. Be empathetic and concise.\n")
                    messages.forEach { append(it.role).append(": ").append(it.content).append('\n') }
                }
                val body = Gemini.requestBody(history)
                val req = Request.Builder()
                    .url(Gemini.url("gemini-1.5-flash"))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", geminiKey)
                    .post(body)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        if (resp.code == 401 || resp.code == 403) error("{\"error\": \"Authentication error, API token missing/invalid\"}")
                        val body = resp.body?.string()
                        error("Gemini HTTP ${resp.code}: ${body ?: ""}")
                    }
                    val text = Gemini.extractText(resp.body?.string() ?: error("Empty"))
                    return@runCatching ChatMsg("assistant", text)
                }
            }
        } catch (e: Exception) {
            val lastUser = messages.lastOrNull { it.role == "user" }?.content ?: "your message"
            val friendly = "I’m here for you. I couldn’t reach the AI service right now, but based on what you shared: \n" +
                "• It’s valid to feel this way. \n" +
                "• Try a short break, deep breathing, or talk to someone you trust. \n" +
                "• If this is urgent or about safety, please contact a trusted adult or local helpline. \n\n" +
                "You said: \"${lastUser.take(200)}\" — would you like practical steps or to just vent?"
            return@runCatching ChatMsg("assistant", friendly)
        }
        // Shouldn't reach here, but return generic fallback
        ChatMsg("assistant", "How can I help you today?")
    }
    suspend fun geoRiskAnalysis(payloadJson: String) = Result.failure<Unit>(NotImplementedError())
}

private object Gemini {
    fun url(model: String) = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
    fun requestBody(prompt: String): RequestBody {
        val json = """
            {"contents":[{"parts":[{"text": ${prompt.trim().escapeForJson()} }]}]}
        """.trimIndent()
        return json.toRequestBody("application/json; charset=utf-8".toMediaType())
    }
    fun extractText(raw: String): String {
        // Very light extraction of first text part
        val marker = "\"text\":"
        val idx = raw.indexOf(marker)
        if (idx < 0) error("No text content returned: $raw")
        val start = raw.indexOf('"', idx + marker.length) + 1
        val end = raw.indexOf('"', start)
        return raw.substring(start, end)
    }
}

private fun String.escapeForJson(): String = buildString {
    append('"')
    this@escapeForJson.forEach { c ->
        when (c) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(c)
        }
    }
    append('"')
}
