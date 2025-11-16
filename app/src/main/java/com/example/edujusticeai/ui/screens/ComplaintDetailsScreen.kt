package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplaintDetailsScreen(id: String, onBack: () -> Unit) {
    var data by remember { mutableStateOf<Map<String, Any>?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(id) {
        val snap = FirebaseFirestore.getInstance().collection("complaints").document(id).get().await()
        data = snap.data
        loading = false
    }

    BrandScaffold(title = "Complaint #$id", onBack = onBack) { padding ->
        if (loading) {
            Box(Modifier.padding(padding).fillMaxSize()) { CircularProgressIndicator(Modifier.padding(24.dp)) }
        } else {
            Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val status = data?.get("status") as? String ?: "Submitted"
                AssistChip(onClick = {}, label = { Text(status) })
                ElevatedCard { Column(Modifier.padding(16.dp)) {
                    Text("Incident: ${data?.get("category")}")
                    Spacer(Modifier.height(8.dp))
                    Text("Description:\n${data?.get("description")}")
                }}

                Text("Timeline", style = MaterialTheme.typography.titleMedium)
                TimelineItem("Submitted", done = true)
                TimelineItem("Verified", done = status in listOf("In Review", "Resolved"))
                TimelineItem("Assigned", done = status in listOf("In Review", "Resolved"))
                TimelineItem("In Review", done = status == "Resolved")
                TimelineItem("Resolved", done = status == "Resolved")

                Button(onClick = { /* TODO: add more info flow */ }, modifier = Modifier.fillMaxWidth()) { Text("Add More Info") }
            }
        }
    }
}

@Composable
private fun TimelineItem(text: String, done: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        Box(Modifier.size(16.dp).padding(top = 2.dp), content = { Surface(color = color, shape = MaterialTheme.shapes.small) { Box(Modifier.size(16.dp)) } })
        Text(text)
    }
}
