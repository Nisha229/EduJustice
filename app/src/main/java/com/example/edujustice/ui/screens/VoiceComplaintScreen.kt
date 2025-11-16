package com.example.edujustice.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold
import com.example.edujusticeai.services.ai.ApiVoiceService
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.example.edujusticeai.services.ai.ApiAiService
import com.example.edujusticeai.services.FirebaseService

@Composable
fun VoiceComplaintScreen(onBack: () -> Unit) {
    BrandScaffold(title = "Voice Complaint", onBack = onBack) { padding ->
        VoiceContent(padding)
    }
}

@Composable
private fun VoiceContent(padding: PaddingValues) {
    val ctx = LocalContext.current
    val api = remember { ApiVoiceService(ctx) }
    val ai = remember { ApiAiService(ctx) }
    val scope = rememberCoroutineScope()
    var recording by remember { mutableStateOf(false) }
    var detectedEmotion by remember { mutableStateOf<String?>(null) }
    var transcript by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                error = null; detectedEmotion = null; transcript = null
                val res = api.transcribeAudioFromUri(uri)
                if (res.isSuccess) {
                    val text = res.getOrNull()!!.trim()
                    transcript = text
                    // Derive emotion via text emotion analyzer
                    val emo = ai.analyzeTextEmotion(text)
                    detectedEmotion = if (emo.isSuccess) {
                        emo.getOrNull()?.emotions?.firstOrNull() ?: emo.getOrNull()?.riskLevel ?: "Neutral"
                    } else null
                } else {
                    error = res.exceptionOrNull()?.localizedMessage
                }
            }
        }
    }

    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (recording) 1.15f else 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "scaleAnim"
    )

    Column(
        modifier = Modifier
            .padding(padding)
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = {
                recording = true
            },
            modifier = Modifier.size(96.dp).scale(scale),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.Mic, contentDescription = null)
        }
        Spacer(Modifier.height(16.dp))
        Text(if (recording) "Recording..." else "Tap Start, then Stop & Analyze", color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { if (recording) { recording = false; audioPicker.launch("audio/*") } }, enabled = recording) {
                Text("Stop & Analyze")
            }
            Button(onClick = {
                val t = transcript?.trim().orEmpty()
                if (t.isNotEmpty()) {
                    scope.launch {
                        val uid = FirebaseService.currentUser()?.uid
                        val complaint = com.example.edujusticeai.services.Complaint(
                            userId = uid,
                            category = "voice_complaint",
                            description = ("Transcript: " + t + (detectedEmotion?.let { "\nEmotion: $it" } ?: "")),
                            imageURL = null,
                            isAnonymous = false
                        )
                        val r = FirebaseService.submitComplaint(complaint)
                        if (r.isSuccess) {
                            error = null
                        } else {
                            error = r.exceptionOrNull()?.localizedMessage ?: "Submit failed"
                        }
                    }
                }
            }, enabled = transcript?.isNotBlank() == true) { Text("Submit") }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (transcript != null || detectedEmotion != null) {
            ElevatedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    detectedEmotion?.let { emo ->
                        Text("Detected Emotion", style = MaterialTheme.typography.titleMedium)
                        Text(emo, style = MaterialTheme.typography.bodyLarge)
                    }
                    transcript?.let { t ->
                        Text("Transcript", style = MaterialTheme.typography.titleMedium)
                        Text(t, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
