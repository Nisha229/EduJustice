package com.example.edujusticeai.services.ai

import android.content.Context
import android.net.Uri
import com.example.edujusticeai.BuildConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.source

class ApiOcrService(private val context: Context) {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class OcrResult(val text: String)

    suspend fun ocrFromUri(uri: Uri): Result<String> = runCatching {
        val url = BuildConfig.OCR_API_URL
        val key = BuildConfig.OCR_API_KEY
        require(url.isNotBlank() && key.isNotBlank()) { "{\"error\": \"OCR API not configured\"}" }

        val imgReqBody = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun writeTo(sink: okio.BufferedSink) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    sink.writeAll(input.source())
                } ?: error("Cannot open image uri")
            }
        }
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", "image.jpg", imgReqBody)
            .addFormDataPart("language", "eng")
            .build()

        val req = Request.Builder()
            .url(url)
            .header("apikey", key)
            .post(body)
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string() ?: error("Empty body")
            if (!resp.isSuccessful) error("OCR HTTP ${resp.code}: $raw")
            // OCR.space returns ParsedResults[0].ParsedText
            val root = json.parseToJsonElement(raw).jsonObject
            val results = root["ParsedResults"]
            if (results == null) return@runCatching ""
            val arr = results.toString()
            // naive extract ParsedText field
            val idx = arr.indexOf("ParsedText\":\"")
            if (idx < 0) return@runCatching ""
            val start = idx + "ParsedText\":\"".length
            val end = arr.indexOf("\"", start)
            if (end > start) arr.substring(start, end).replace("\\r\\n", "\n") else ""
        }
    }
}
