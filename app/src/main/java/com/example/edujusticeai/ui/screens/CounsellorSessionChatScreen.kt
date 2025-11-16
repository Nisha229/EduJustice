package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounsellorSessionChatScreen(sessionId: String, onBack: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf(
        Pair("user", "Hello"),
        Pair("counsellor", "Hi, how are you feeling today?")
    )) }

    BrandScaffold(title = "Session #$sessionId", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(messages) { msg ->
                    val isUser = msg.first == "user"
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(if (isUser) "You" else "Counsellor", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(msg.second)
                        }
                    }
                }
            }
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Message") })
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = {
                    if (input.isNotBlank()) {
                        messages = messages + ("user" to input)
                        input = ""
                    }
                }, modifier = Modifier.weight(1f)) { Text("Send") }
                OutlinedButton(onClick = { /* TODO: Add mental health note */ }, modifier = Modifier.weight(1f)) { Text("Add Note") }
                OutlinedButton(onClick = { /* TODO: Mark completed */ }, modifier = Modifier.weight(1f)) { Text("Complete") }
            }
        }
    }
}
