package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.services.ai.ApiAiService
import com.example.edujusticeai.ui.components.BrandScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalAssistantScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val api = remember { ApiAiService(ctx) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var law by remember { mutableStateOf<String?>(null) }
    var steps by remember { mutableStateOf<List<String>>(emptyList()) }
    var helplines by remember { mutableStateOf<List<String>>(emptyList()) }
    var explanation by remember { mutableStateOf<String?>(null) }

    BrandScaffold(title = "AI Legal Assistant", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Describe your issue...") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
            Spacer(Modifier.height(12.dp))
            Button(enabled = !loading && query.isNotBlank(), onClick = {
                loading = true; error = null
            }, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Analyzing..." else "Get Advice") }

            LaunchedEffect(loading) {
                if (loading) {
                    val res = api.legalAssistant(query)
                    loading = false
                    if (res.isSuccess) {
                        val r = res.getOrNull()!!
                        law = r.law
                        steps = r.steps
                        helplines = r.helplines
                        explanation = r.explanation
                    } else error = res.exceptionOrNull()?.localizedMessage
                }
            }

            Spacer(Modifier.height(16.dp))
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            if (law != null || steps.isNotEmpty() || helplines.isNotEmpty() || explanation != null) {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        law?.let { Text("Law: $it", style = MaterialTheme.typography.titleMedium) }
                        if (steps.isNotEmpty()) {
                            Text("Steps:")
                            steps.forEachIndexed { i, s -> Text("${i+1}. $s") }
                        }
                        if (helplines.isNotEmpty()) Text("Helplines: ${helplines.joinToString()}"
                        )
                        explanation?.let { Text(it) }
                    }
                }
            }
        }
    }
}
