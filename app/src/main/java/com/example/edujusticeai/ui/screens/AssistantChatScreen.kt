package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold
import com.example.edujusticeai.services.ai.ApiAiService
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

@Composable
fun AssistantChatScreen(onBack: () -> Unit) {
    BrandScaffold(title = "AI Assistant", onBack = onBack) { padding ->
        AssistantChatContent(padding)
    }
}

@Composable
private fun AssistantChatContent(padding: androidx.compose.foundation.layout.PaddingValues) {
    val ctx = LocalContext.current
    val api = remember { ApiAiService(ctx) }
    val scope = rememberCoroutineScope()

    val messages = remember { mutableStateListOf<ApiAiService.ChatMsg>() }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (messages.isEmpty()) {
            messages += ApiAiService.ChatMsg("assistant", "Hi! I am your AI assistant. How can I help you today?")
        }
    }

    Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Ask anything related to campus safety, mental wellbeing, or procedures.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.padding(4.dp))
        Divider()
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(messages) { msg ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = if (msg.role == "user") Arrangement.End else Arrangement.Start) {
                    ElevatedCard { Text(msg.content, modifier = Modifier.padding(12.dp)) }
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("Type your message...") })
            Spacer(Modifier.padding(4.dp))
            Button(enabled = !loading && input.isNotBlank(), onClick = {
                val text = input.trim(); if (text.isBlank()) return@Button
                input = ""; error = null
                messages += ApiAiService.ChatMsg("user", text)
                loading = true
                scope.launch {
                    val res = api.mentalHealthChat(messages.toList())
                    loading = false
                    if (res.isSuccess) {
                        messages += res.getOrNull()!!
                    } else {
                        val msg = res.exceptionOrNull()?.localizedMessage ?: "AI error"
                        error = msg
                        messages += ApiAiService.ChatMsg(
                            "assistant",
                            "I'm having trouble connecting to the local AI service. Please ensure the server is running at http://10.0.2.2:8080."
                        )
                    }
                }
            }) { Text(if (loading) "..." else "Send") }
        }
    }
}
