package com.example.edujusticeai.services.ai

import android.content.Context
import android.util.Base64
import com.example.edujusticeai.BuildConfig
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class ApiImageService(private val context: Context) {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class SafeSearchResult(
        val adult: String? = null,
        val spoof: String? = null,
        val medical: String? = null,
        val violence: String? = null,
        val racy: String? = null
    )

    @Serializable
    private data class VisionRequest(val requests: List<VisionReqItem>)
    @Serializable
    private data class VisionReqItem(val image: VisionImage, val features: List<VisionFeature>)
    @Serializable
    private data class VisionImage(val content: String)
    @Serializable
    private data class VisionFeature(val type: String)
    @Serializable
    private data class VisionResp(val responses: List<VisionRespItem> = emptyList())
    @Serializable
    private data class VisionRespItem(val safeSearchAnnotation: SafeSearchResult? = null)

    suspend fun analyzeImageBase64(base64Content: String): Result<SafeSearchResult> = runCatching {
        val url = BuildConfig.IMAGE_API_URL
        require(url.isNotBlank()) { "{\"error\": \"IMAGE_API_URL missing\"}" }
        val isGoogleVision = url.contains("vision.googleapis.com")
        val isHf = url.contains("huggingface.co") || url.contains("router.huggingface.co")

        if (isHf) {
            // HF NSFW model expects raw image bytes as body
            val bytes = Base64.decode(base64Content, Base64.NO_WRAP)
            val body = bytes.toRequestBody("application/octet-stream".toMediaType())
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer ${BuildConfig.IMAGE_API_KEY}")
                .post(body)
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string() ?: error("Empty body")
                if (!resp.isSuccessful) error("HF HTTP ${resp.code}: $raw")
                // Map HF response roughly: if contains nsfw or high score, mark High
                val high = raw.contains("nsfw", ignoreCase = true) || raw.contains("unsafe", ignoreCase = true)
                val med = raw.contains("sensitive", ignoreCase = true)
                return@runCatching when {
                    high -> SafeSearchResult(violence = "VERY_LIKELY", adult = "LIKELY", racy = "LIKELY")
                    med -> SafeSearchResult(violence = "POSSIBLE")
                    else -> SafeSearchResult()
                }
            }
        } else {
            // Google Vision SafeSearch
            val bodyJson = json.encodeToString(
                VisionRequest.serializer(),
                VisionRequest(listOf(VisionReqItem(VisionImage(base64Content), listOf(VisionFeature("SAFE_SEARCH_DETECTION")))))
            )
            val mediaType = "application/json".toMediaType()
            val body = bodyJson.toRequestBody(mediaType)

            val finalUrl = if (isGoogleVision && BuildConfig.IMAGE_API_KEY.isNotBlank()) {
                "$url?key=${BuildConfig.IMAGE_API_KEY}"
            } else url

            val reqBuilder = Request.Builder().url(finalUrl).post(body).header("Content-Type", "application/json")
            if (!isGoogleVision && BuildConfig.IMAGE_API_KEY.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${BuildConfig.IMAGE_API_KEY}")
            }
            val resp = client.newCall(reqBuilder.build()).execute()
            resp.use {
                if (!it.isSuccessful) {
                    val b = it.body?.string()
                    error("Image API HTTP ${it.code}: ${b ?: ""}")
                }
                val raw = it.body?.string() ?: error("Empty body")
                val parsed = json.decodeFromString(VisionResp.serializer(), raw)
                parsed.responses.firstOrNull()?.safeSearchAnnotation ?: SafeSearchResult()
            }
        }
    }

    companion object {
        fun mapToSeverity(ss: SafeSearchResult): Pair<String, String> {
            // Very simple mapping: if violence or adult/racy likely -> High
            val fields = listOf(ss.violence, ss.adult, ss.racy, ss.medical)
            val high = listOf("LIKELY", "VERY_LIKELY")
            val med = listOf("POSSIBLE")
            return when {
                fields.any { it in high } -> "High" to "Sensitive/Unsafe"
                fields.any { it in med } -> "Medium" to "Needs Review"
                else -> "Low" to "Safe"
            }
        }
    }
}
