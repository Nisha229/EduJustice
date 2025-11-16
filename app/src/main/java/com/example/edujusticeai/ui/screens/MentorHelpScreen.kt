package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold
import com.example.edujusticeai.services.FirebaseService
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.google.firebase.firestore.ListenerRegistration
import com.example.edujusticeai.services.ai.ApiAiService
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Spacer

@Composable
fun MentorHelpScreen(onBack: () -> Unit) {
    BrandScaffold(title = "Mentor Help", onBack = onBack) { padding ->
        MentorContent(padding)
    }
}

@Composable
private fun MentorContent(padding: PaddingValues) {
    val ctx = LocalContext.current
    val api = remember { ApiAiService(ctx) }
    var text by remember { mutableStateOf("") }
    var anonymous by remember { mutableStateOf(true) }
    var aiMode by remember { mutableStateOf(false) }
    var messages by remember { mutableStateOf(listOf<Map<String, Any>>()) }
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    var listener by remember { mutableStateOf<ListenerRegistration?>(null) }

    LaunchedEffect(Unit) {
        // Live updates via snapshots
        listener = FirebaseService.mentorMessagesQuery().addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                messages = snap.documents.mapNotNull { it.data }
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { listener?.remove() }
    }

    Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
        SnackbarHost(snack)
        Text("Mentor Help", style = MaterialTheme.typography.titleMedium)
        Divider(Modifier.padding(vertical = 8.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(messages) { item ->
                Text(item["text"].toString())
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Checkbox(checked = anonymous, onCheckedChange = { anonymous = it })
            Text("Anonymous")
            Spacer(modifier = Modifier.weight(1f))
            Checkbox(checked = aiMode, onCheckedChange = { aiMode = it })
            Text("AI Counsellor")
        }
        OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Type a message...") })
        Button(onClick = {
            val t = text.trim()
            if (t.isNotEmpty()) {
                scope.launch {
                    if (aiMode) {
                        val res = api.mentalHealthChat(listOf(ApiAiService.ChatMsg("user", t)))
                        if (res.isSuccess) {
                            val reply = res.getOrNull()!!.content
                            // Show inline without persisting
                            messages = messages + mapOf("text" to "You: $t") + mapOf("text" to "AI: $reply")
                            text = ""
                        } else {
                            snack.showSnackbar(res.exceptionOrNull()?.localizedMessage ?: "AI failed")
                        }
                    } else {
                        val r = FirebaseService.sendMentorMessage(t, anonymous)
                        if (r.isSuccess) {
                            text = ""
                            snack.showSnackbar("Sent")
                        } else {
                            snack.showSnackbar(r.exceptionOrNull()?.localizedMessage ?: "Failed to send")
                        }
                    }
                }
            }
        }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Send") }
    }
}
