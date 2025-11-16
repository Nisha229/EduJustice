package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.services.FirebaseService
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.tasks.await
import com.example.edujusticeai.ui.components.BrandScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyComplaintsScreen(onBack: () -> Unit, onOpenDetails: (String) -> Unit) {
    var items by remember { mutableStateOf<List<DocumentSnapshot>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val uid = FirebaseService.currentUser()?.uid
        val query = FirebaseService.complaintsQueryForUser(uid)
        val snap = query.get().await()
        items = snap.documents
        loading = false
    }

    BrandScaffold(title = "My Complaints", onBack = onBack) { padding ->
        if (loading) {
            Box(Modifier.padding(padding).fillMaxSize()) { CircularProgressIndicator(Modifier.padding(24.dp)) }
        } else {
            LazyColumn(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items) { doc ->
                    val data = doc.data
                    ElevatedCard(modifier = Modifier.clickable { onOpenDetails(doc.id) }) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val category = data?.get("category") as? String ?: "Unknown"
                            val status = (data?.get("status") as? String ?: "Pending").trim()
                            val ts = data?.get("timestamp")?.toString() ?: ""

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(category, style = MaterialTheme.typography.titleMedium)
                                StatusChip(status)
                            }
                            val desc = data?.get("description")?.toString() ?: ""
                            if (desc.isNotBlank()) Text(desc, maxLines = 3)
                            if (ts.isNotBlank()) Text(ts, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(status: String) {
    val color = when (status.lowercase()) {
        "pending" -> Color(0xFFFFC107) // amber
        "in review" -> Color(0xFF2196F3) // blue
        "resolved" -> Color(0xFF4CAF50) // green
        "urgent" -> Color(0xFFF44336) // red
        else -> MaterialTheme.colorScheme.secondary
    }
    AssistChip(onClick = {}, label = { Text(status) }, colors = AssistChipDefaults.assistChipColors(containerColor = color.copy(alpha = 0.15f), labelColor = color))
}
