package com.example.edujusticeai.ui.screens.complaints

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold

@Composable
fun CategoryPickerScreen(onBack: () -> Unit, onPick: (String) -> Unit) {
    BrandScaffold(title = "New Complaint", onBack = onBack) { padding ->
        Content(padding, onPick)
    }
}

@Composable
private fun Content(padding: PaddingValues, onPick: (String) -> Unit) {
    Column(
        modifier = Modifier.padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Select a category", style = MaterialTheme.typography.titleMedium)
        Button(onClick = { onPick("harassment") }, modifier = Modifier.fillMaxWidth()) { Text("Harassment") }
        Button(onClick = { onPick("gender_discrimination") }, modifier = Modifier.fillMaxWidth()) { Text("Gender Discrimination") }
        Button(onClick = { onPick("caste_discrimination") }, modifier = Modifier.fillMaxWidth()) { Text("Caste Discrimination") }
        Button(onClick = { onPick("missing_infrastructure") }, modifier = Modifier.fillMaxWidth()) { Text("Missing Infrastructure") }
        Button(onClick = { onPick("fees_issue") }, modifier = Modifier.fillMaxWidth()) { Text("Fees Issue") }
    }
}
