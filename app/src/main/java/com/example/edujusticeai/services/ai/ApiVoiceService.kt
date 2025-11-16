package com.example.edujusticeai.services.ai

import android.content.Context
import android.net.Uri
import com.example.edujusticeai.BuildConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MultipartBody
import okio.BufferedSink
import okio.source

class ApiVoiceService(private val context: Context) {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun transcribeAudioFromUri(uri: Uri): Result<String> = runCatching {
        val base = BuildConfig.VOICE_API_URL
        val key = BuildConfig.VOICE_API_KEY
        val isVosk = BuildConfig.VOICE_MODE.equals("vosk_server", ignoreCase = true)
        require(base.isNotBlank() && (isVosk || key.isNotBlank())) { "{\"error\": \"Authentication error, API token missing/invalid\"}" }

        // Vosk server mode (no auth expected by default)
        if (isVosk) {
            val stream = context.contentResolver.openInputStream(uri) ?: error("Cannot open audio uri")
            val fileBytes = stream.use { it.readBytes() }
            val filePart = RequestBody.create("audio/wav".toMediaType(), fileBytes)
            val body = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("file", "audio.wav", filePart)
                .build()
            val req = Request.Builder().url(base).post(body).build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string() ?: error("Empty body")
                if (!resp.isSuccessful) error("VOSK HTTP ${resp.code}: $raw")
                val obj = json.parseToJsonElement(raw).jsonObject
                return@runCatching obj["text"]?.toString()?.trim('"') ?: ""
            }
        } else if (base.contains("openai.com")) {
            // OpenAI Whisper: multipart/form-data with file + model
            val stream = context.contentResolver.openInputStream(uri) ?: error("Cannot open audio uri")
            val fileBytes = stream.use { it.readBytes() }
            val filePart = RequestBody.create("audio/m4a".toMediaType(), fileBytes)
            val body = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("model", "whisper-1")
                .addFormDataPart("file", "audio.m4a", filePart)
                .build()
            val req = Request.Builder()
                .url(base)
                .header("Authorization", "Bearer $key")
                .post(body)
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string() ?: error("Empty body")
                if (!resp.isSuccessful) error("OpenAI HTTP ${resp.code}: $raw")
                val obj = json.parseToJsonElement(raw).jsonObject
                obj["text"]?.toString()?.trim('"') ?: ""
            }
        } else {
            // Fallback: AssemblyAI flow (upload + transcript + poll)
            // 1) Upload
            val uploadUrl = "https://api.assemblyai.com/v2/upload"
            val reqUpload = Request.Builder()
                .url(uploadUrl)
                .header("Authorization", key)
                .post(object : RequestBody() {
                    override fun contentType() = "application/octet-stream".toMediaType()
                    override fun writeTo(sink: BufferedSink) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            sink.writeAll(input.source())
                        } ?: error("Cannot open audio uri")
                    }
                })
                .build()
            val upResp = client.newCall(reqUpload).execute()
            val upJson = upResp.use { it.body?.string() ?: error("Empty upload response") }
            if (!upResp.isSuccessful) error("Upload HTTP ${upResp.code}: $upJson")
            val upParsed = json.parseToJsonElement(upJson).jsonObject
            val uploadedUrl = upParsed["upload_url"]?.toString()?.trim('"') ?: error("Missing upload_url")

            // 2) Create transcript
            val tJson = "{" + "\"audio_url\":\"$uploadedUrl\",\"auto_sentiment_analysis\":true}"
            val tBody = tJson.toRequestBody("application/json".toMediaType())
            val tCreate = Request.Builder()
                .url(base)
                .header("Authorization", key)
                .header("Content-Type", "application/json")
                .post(tBody)
                .build()
            val tResp = client.newCall(tCreate).execute()
            val tRespBody = tResp.use { it.body?.string() ?: error("Empty transcript response") }
            if (!tResp.isSuccessful) error("Transcript HTTP ${tResp.code}: $tRespBody")
            val tId = json.parseToJsonElement(tRespBody).jsonObject["id"]?.toString()?.trim('"') ?: error("Missing id")

            // 3) Poll
            repeat(20) {
                val getReq = Request.Builder()
                    .url("https://api.assemblyai.com/v2/transcript/$tId")
                    .header("Authorization", key)
                    .get()
                    .build()
                client.newCall(getReq).execute().use { r ->
                    val jj = r.body?.string() ?: ""
                    val obj = json.parseToJsonElement(jj).jsonObject
                    val status = obj["status"]?.toString()?.trim('"')
                    if (status == "completed") {
                        return@runCatching obj["text"]?.toString()?.trim('"') ?: ""
                    } else if (status == "error") {
                        val err = obj["error"]?.toString()?.trim('"')
                        error(err ?: "Transcription error")
                    }
                }
                kotlinx.coroutines.delay(1500)
            }
            error("Transcription timeout")
        }
    }
}
