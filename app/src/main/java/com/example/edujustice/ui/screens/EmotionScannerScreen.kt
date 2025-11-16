package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold
import com.example.edujusticeai.services.ai.ApiAiService
import androidx.compose.ui.platform.LocalContext
import com.example.edujusticeai.BuildConfig
import com.example.edujusticeai.services.ai.ApiTextService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmotionScannerScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val api = remember { ApiAiService(ctx) }
    val textApi = remember { ApiTextService(ctx) }
    var text by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var risk by remember { mutableStateOf<String?>(null) }
    var emotions by remember { mutableStateOf<List<String>>(emptyList()) }
    var explanation by remember { mutableStateOf<String?>(null) }

    BrandScaffold(title = "AI Emotion Scanner", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Type anything...") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
            Spacer(Modifier.height(12.dp))
            Button(
                enabled = !loading && text.isNotBlank(),
                onClick = {
                    loading = true; error = null
                    // Launch a coroutine in composition
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text(if (loading) "Scanning..." else "Analyze") }
            LaunchedEffect(loading) {
                if (loading) {
                    val useFree = BuildConfig.TEXT_API_URL.isNotBlank()
                    if (useFree) {
                        val res = textApi.analyzeEmotion(text)
                        loading = false
                        if (res.isSuccess) {
                            val (top, labels) = res.getOrNull()!!
                            risk = "-"
                            emotions = labels
                            explanation = "Detected top emotion: $top"
                        } else {
                            // Offline fallback to ensure the demo keeps working even without network
                            val (top, labels) = localEmotion(text)
                            risk = "-"
                            emotions = labels
                            explanation = "Detected top emotion: $top (offline)"
                            error = null
                        }
                    } else {
                        val res = api.analyzeTextEmotion(text)
                        loading = false
                        if (res.isSuccess) {
                            val r = res.getOrNull()!!
                            risk = r.riskLevel
                            emotions = r.emotions
                            explanation = r.explanation
                        } else {
                            // Offline fallback
                            val (top, labels) = localEmotion(text)
                            risk = "-"
                            emotions = labels
                            explanation = "Detected top emotion: $top (offline)"
                            error = null
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            if (risk != null || emotions.isNotEmpty() || explanation != null) {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        risk?.let { Text("Risk Level: $it") }
                        if (emotions.isNotEmpty()) Text("Emotions: ${emotions.joinToString()}")
                        explanation?.let { Text(it) }
                    }
                }
            }
        }
    }
}

// Very small local heuristic as a no-network fallback
private fun localEmotion(text: String): Pair<String, List<String>> {
    val t = text.lowercase()
    val scores = mutableMapOf(
        "joy" to 0, "sadness" to 0, "anger" to 0, "fear" to 0, "surprise" to 0, "disgust" to 0, "neutral" to 0
    )
    fun hit(keys: List<String>, label: String, w: Int = 1) {
        keys.forEach { k -> if (t.contains(k)) scores[label] = (scores[label] ?: 0) + w }
    }
    hit(listOf("happy","joy","glad","great","good","love"), "joy", 2)
    hit(listOf("sad","down","depressed","cry","unhappy","lonely"), "sadness", 2)
    hit(listOf("angry","mad","furious","rage","annoyed","irritated"), "anger", 2)
    hit(listOf("scared","afraid","fear","anxious","anxiety","worry","worried"), "fear", 2)
    hit(listOf("shock","surprised","unexpected","wow"), "surprise")
    hit(listOf("disgust","gross","nasty"), "disgust")
    if (scores.values.all { it == 0 }) scores["neutral"] = 1
    val sorted = scores.entries.sortedByDescending { it.value }.map { it.key }
    val top = sorted.firstOrNull() ?: "neutral"
    return top to sorted
}
