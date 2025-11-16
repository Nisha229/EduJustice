package com.example.edujusticeai.services.ai

import android.content.Context
import com.example.edujusticeai.BuildConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class ApiTextService(private val context: Context) {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class HFInput(val inputs: String)

    suspend fun analyzeEmotion(text: String): Result<Pair<String, List<String>>> = runCatching {
        val url = BuildConfig.TEXT_API_URL
        val key = BuildConfig.TEXT_API_KEY
        require(url.isNotBlank()) { "{\"error\": \"TEXT_API_URL missing\"}" }
        val body = json.encodeToString(HFInput.serializer(), HFInput(text))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(url)
            .header("Content-Type", "application/json")
            .apply { if (key.isNotBlank()) header("Authorization", "Bearer $key") }
            .post(body).build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string() ?: error("Empty body")
            if (!resp.isSuccessful) error("HF HTTP ${resp.code}: $raw")
            // Expected format for text-classification pipeline: [[{label:..., score:...}, ...]]
            val arr = json.parseToJsonElement(raw).jsonArray
            val first = arr.firstOrNull()?.jsonArray ?: error("Unexpected response")
            val labels = first.mapNotNull { it.jsonObject["label"]?.jsonPrimitive?.content }
            val top = labels.firstOrNull() ?: "neutral"
            top to labels
        }
    }
}
