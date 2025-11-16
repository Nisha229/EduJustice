package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.services.ai.ApiAiService
import com.example.edujusticeai.services.ai.ApiAiService.ChatMsg
import com.example.edujusticeai.ui.components.BrandScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounsellorScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val api = remember { ApiAiService(ctx) }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var messages by remember { mutableStateOf(listOf(ChatMsg("system","Hello, I am your supportive counsellor. How can I help?"))) }

    BrandScaffold(title = "Counsellor", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(messages) { m ->
                    ElevatedCard { Text(m.role + ": " + m.content, modifier = Modifier.padding(12.dp)) }
                }
            }
            OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Type message...") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Button(enabled = !loading && input.isNotBlank(), onClick = {
                val userMsg = ChatMsg("user", input)
                input = ""
                messages = messages + userMsg
                loading = true; error = null
            }, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Sending..." else "Send") }

            LaunchedEffect(loading) {
                if (loading) {
                    val res = api.mentalHealthChat(messages)
                    loading = false
                    if (res.isSuccess) messages = messages + res.getOrNull()!! else error = res.exceptionOrNull()?.localizedMessage
                }
            }
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
        }
    }
}
