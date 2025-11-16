package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminComplaintManagementScreen(complaintId: String, onBack: () -> Unit) {
    var assignee by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Pending") }
    var notes by remember { mutableStateOf("") }

    BrandScaffold(title = "Manage #$complaintId", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Complaint Details")
                    Text("[Details placeholder: incident, description, media]")
                }
            }
            Text("Assign to Counsellor")
            OutlinedTextField(value = assignee, onValueChange = { assignee = it }, label = { Text("Assignee name") }, modifier = Modifier.fillMaxWidth())
            Text("Status")
            ExposedDropdownMenuBox(expanded = false, onExpandedChange = {}) {
                OutlinedTextField(value = status, onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth(), label = { Text("Status") })
            }
            Text("Admin Notes")
            OutlinedTextField(value = notes, onValueChange = { notes = it }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            Button(onClick = { /* TODO: save changes */ }, modifier = Modifier.fillMaxWidth()) { Text("Save") }
            Button(onClick = { /* TODO: close complaint */ }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Close Complaint") }
        }
    }
}
