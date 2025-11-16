package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold
import com.example.edujusticeai.services.FirebaseService
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForumScreen(onBack: () -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var threads by remember { mutableStateOf<List<Map<String, Any?>>>(emptyList()) }
    var listener by remember { mutableStateOf<ListenerRegistration?>(null) }

    LaunchedEffect(Unit) {
        listener = db.collection("forum_threads").orderBy("timestamp")
            .addSnapshotListener { snap, ex ->
                if (ex != null) return@addSnapshotListener
                threads = snap?.documents?.map { (it.data ?: emptyMap()) + mapOf("id" to it.id) } ?: emptyList()
            }
    }
    DisposableEffect(Unit) { onDispose { listener?.remove() } }

    BrandScaffold(title = "Community Forum", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Write a post...") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                val uid = FirebaseService.currentUser()?.uid
                if (text.isBlank()) return@Button
                scope.launch {
                    error = null
                    val data = mapOf(
                        "userId" to uid,
                        "text" to text.trim(),
                        "timestamp" to System.currentTimeMillis()
                    )
                    try {
                        db.collection("forum_threads").add(data)
                        text = ""
                    } catch (e: Exception) { error = e.localizedMessage }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Post") }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(16.dp))
            Text("Recent Posts", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(threads) { t ->
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(t["text"]?.toString() ?: "", style = MaterialTheme.typography.bodyLarge)
                            Text((t["timestamp"]?.toString() ?: ""), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
    }
}
